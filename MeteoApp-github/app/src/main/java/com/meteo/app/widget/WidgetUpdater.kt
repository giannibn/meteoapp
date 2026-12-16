package com.meteo.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.meteo.app.MainActivity
import com.meteo.app.R
import com.meteo.app.data.Prefs
import com.meteo.app.data.Snapshot
import com.meteo.app.data.WeatherRepo
import com.meteo.app.data.condition
import com.meteo.app.data.degrees
import com.meteo.app.data.dowShort
import com.meteo.app.data.hourOf
import com.meteo.app.data.nowIndex
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

// Widget per la schermata Home. Mostrano sempre la località predefinita scelta nelle Impostazioni.

open class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refresh(context, goAsync())
    }
}

class NowWidget : BaseWidget()
class TodayWidget : BaseWidget()
class WeekWidget : BaseWidget()
class FullWidget : BaseWidget()

object WidgetUpdater {

    private val providers: List<Class<out BaseWidget>> = listOf(
        NowWidget::class.java,
        TodayWidget::class.java,
        WeekWidget::class.java,
        FullWidget::class.java
    )

    /** Disegna subito i dati già salvati, poi scarica quelli nuovi e ridisegna. */
    fun refresh(ctx: Context, pending: BroadcastReceiver.PendingResult? = null) {
        val app = ctx.applicationContext
        renderAll(app, Prefs.snapshot(app))
        thread {
            try {
                val place = Prefs.place(app)
                if (place != null) {
                    val snap = runBlocking { WeatherRepo.fetch(app, place) }
                    renderAll(app, snap)
                }
            } catch (e: Exception) {
                // senza rete restano visibili gli ultimi dati salvati
            } finally {
                pending?.finish()
            }
        }
    }

    fun renderAll(ctx: Context, snap: Snapshot?) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        for (cls in providers) {
            try {
                val ids = mgr.getAppWidgetIds(ComponentName(app, cls))
                if (ids.isEmpty()) continue
                val views = try {
                    build(app, cls, snap)
                } catch (e: Exception) {
                    build(app, cls, null)
                }
                mgr.updateAppWidget(ids, views)
            } catch (e: Exception) {
                // un widget con problemi non blocca gli altri
            }
        }
    }

    private fun id(ctx: Context, name: String): Int =
        ctx.resources.getIdentifier(name, "id", ctx.packageName)

    private fun RemoteViews.put(ctx: Context, name: String, value: String) {
        val i = id(ctx, name)
        if (i != 0) setTextViewText(i, value)
    }

    /** Sfondo del widget in base al tempo, come nell'app. */
    private fun backgroundFor(code: Int, isDay: Boolean): Int = when {
        !isDay -> R.drawable.widget_bg_night
        code in 0..2 -> R.drawable.widget_bg
        code in 95..99 -> R.drawable.widget_bg_storm
        code in 51..67 || code in 80..82 -> R.drawable.widget_bg_rain
        else -> R.drawable.widget_bg_cloud
    }

    private fun build(ctx: Context, cls: Class<*>, snap: Snapshot?): RemoteViews {
        val kind = when (cls) {
            NowWidget::class.java -> 0
            TodayWidget::class.java -> 1
            WeekWidget::class.java -> 2
            else -> 3
        }
        val layout = when (kind) {
            0 -> R.layout.widget_now
            1 -> R.layout.widget_today
            2 -> R.layout.widget_week
            else -> R.layout.widget_full
        }
        val v = RemoteViews(ctx.packageName, layout)

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        v.setOnClickPendingIntent(R.id.w_root, open)

        if (snap == null) {
            v.put(ctx, "w_city", "Scegli la località")
            v.put(ctx, "w_cond", "Apri l'app › Impostazioni")
            return v
        }

        val w = snap.data
        val c = w.current
        val d = w.daily
        val h = w.hourly
        val cond = condition(c.weatherCode, c.isDay == 1)

        v.setInt(R.id.w_root, "setBackgroundResource", backgroundFor(c.weatherCode, c.isDay == 1))
        v.put(ctx, "w_city", snap.place.name)
        v.put(ctx, "w_icon", cond.emoji)
        v.put(ctx, "w_temp", degrees(c.temperature))
        v.put(ctx, "w_cond", cond.label)
        v.put(ctx, "w_minmax", "Min ${degrees(d.min(0))}  ·  Max ${degrees(d.max(0))}")

        // Prossime 6 ore (widget Oggi e Completo)
        if (kind == 1 || kind == 3) {
            val start = w.nowIndex() + 1
            for (k in 0 until 6) {
                val i = start + k
                if (i >= h.time.size) break
                val hc = condition(h.code(i), h.day(i))
                v.put(ctx, "h${k}_time", "${hourOf(h.time[i])}h")
                v.put(ctx, "h${k}_icon", hc.emoji)
                v.put(ctx, "h${k}_temp", degrees(h.temp(i)))
            }
        }

        // Settimana: 7 colonne
        if (kind == 2) {
            for (k in 0 until 7) {
                if (k >= d.time.size) break
                v.put(ctx, "d${k}_name", if (k == 0) "Oggi" else dowShort(d.time[k]))
                v.put(ctx, "d${k}_icon", condition(d.code(k)).emoji)
                v.put(ctx, "d${k}_max", degrees(d.max(k)))
                v.put(ctx, "d${k}_min", degrees(d.min(k)))
            }
        }

        // Completo: 5 righe giornaliere
        if (kind == 3) {
            for (k in 0 until 5) {
                if (k >= d.time.size) break
                val dc = condition(d.code(k))
                v.put(ctx, "r${k}_name", if (k == 0) "Oggi" else if (k == 1) "Domani" else dowShort(d.time[k]))
                v.put(ctx, "r${k}_icon", dc.emoji)
                v.put(ctx, "r${k}_cond", dc.label)
                v.put(ctx, "r${k}_min", degrees(d.min(k)))
                v.put(ctx, "r${k}_max", degrees(d.max(k)))
                v.put(ctx, "r${k}_rain", d.prob(k)?.let { "$it%" } ?: "")
            }
        }
        return v
    }
}
