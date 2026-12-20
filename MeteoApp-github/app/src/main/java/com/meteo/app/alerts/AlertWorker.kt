package com.meteo.app.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.meteo.app.MainActivity
import com.meteo.app.data.Prefs
import com.meteo.app.data.WeatherRepo
import com.meteo.app.data.forecastAlerts
import com.meteo.app.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/** Controllo periodico (circa ogni ora): avvisa se nelle prossime 6 ore sono previsti fenomeni importanti. */
class AlertWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext
        if (!Prefs.alertsOn(app)) return Result.success()
        val place = Prefs.place(app) ?: return Result.success()
        return try {
            val snap = WeatherRepo.fetch(app, place)
            WidgetUpdater.renderAll(app, snap)
            val list = forecastAlerts(snap.data, 6)
            if (list.isNotEmpty()) {
                val key = snap.data.current.time.substring(0, 10) + "|" +
                    snap.data.current.time.substring(11, 13).toInt() / 6 + "|" +
                    list.joinToString(",") { it.title }
                if (key != Prefs.lastAlert(app)) {
                    notify(app, place.name, list.joinToString("\n") { it.text }, list.joinToString(" · ") { it.title })
                    Prefs.setLastAlert(app, key)
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun notify(ctx: Context, city: String, body: String, titles: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Avvisi meteo", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("$city: $titles")
            .setContentText(body.lines().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(1001, n)
    }

    companion object {
        private const val CHANNEL = "meteo_alert"
        private const val WORK = "meteo_alert_check"

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<AlertWorker>(60, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
        }
    }
}
