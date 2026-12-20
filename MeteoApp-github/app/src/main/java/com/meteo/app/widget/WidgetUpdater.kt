package com.meteo.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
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
import com.meteo.app.data.compass
import com.meteo.app.data.nowIndex
import com.meteo.app.data.nowcastText
import com.meteo.app.data.number
import com.meteo.app.ui.WeatherArt
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

// Widget per la schermata Home. Mostrano sempre la località predefinita scelta nelle Impostazioni
// e adattano il contenuto alla dimensione che scegli ridimensionandoli.

open class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refresh(context, goAsync())
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        // Ridimensionamento: ridisegna con i dati già salvati, senza rete.
        WidgetUpdater.renderAll(context, Prefs.snapshot(context))
    }
}

class NowWidget : BaseWidget()
class TodayWidget : BaseWidget()
class WeekWidget : BaseWidget()
class FullWidget : BaseWidget()
class DetailWidget : BaseWidget()
class ChartWidget : BaseWidget()
class RainWidget : BaseWidget()

object WidgetUpdater {

    private val providers: List<Class<out BaseWidget>> = listOf(
        NowWidget::class.java,
        DetailWidget::class.java,
        TodayWidget::class.java,
        WeekWidget::class.java,
        ChartWidget::class.java,
        RainWidget::class.java,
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
                for (id in ids) {
                    try {
                        val opts = mgr.getAppWidgetOptions(id)
                        val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                        val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                        val wDp = if (w > 0) w else 250
                        val hDp = if (h > 0) h else 140
                        val views = try {
                            build(app, cls, snap, wDp, hDp)
                        } catch (e: Exception) {
                            build(app, cls, null, wDp, hDp)
                        }
                        mgr.updateAppWidget(id, views)
                    } catch (e: Exception) {
                        // un widget con problemi non blocca gli altri
                    }
                }
            } catch (e: Exception) {
                // idem
            }
        }
    }

    private fun id(ctx: Context, name: String): Int =
        ctx.resources.getIdentifier(name, "id", ctx.packageName)

    private fun RemoteViews.put(ctx: Context, name: String, value: String) {
        val i = id(ctx, name)
        if (i != 0) setTextViewText(i, value)
    }

    /** Mette l'icona meteo disegnata in codice dentro un'immagine del widget. */
    private fun RemoteViews.icon(ctx: Context, name: String, code: Int, isDay: Boolean, dp: Int) {
        val i = id(ctx, name)
        if (i == 0) return
        val px = (dp * ctx.resources.displayMetrics.density).toInt()
        setImageViewBitmap(i, WeatherArt.bitmap(code, isDay, px))
    }

    private fun RemoteViews.show(ctx: Context, name: String, visible: Boolean) {
        val i = id(ctx, name)
        if (i != 0) setViewVisibility(i, if (visible) View.VISIBLE else View.GONE)
    }

    /** Sfondo del widget in base al tempo, come nell'app. */
    private fun backgroundFor(code: Int, isDay: Boolean): Int = when {
        !isDay -> R.drawable.widget_bg_night
        code in 0..2 -> R.drawable.widget_bg
        code in 95..99 -> R.drawable.widget_bg_storm
        code in 51..67 || code in 80..82 -> R.drawable.widget_bg_rain
        code in 71..77 || code == 85 || code == 86 -> R.drawable.widget_bg_snow
        else -> R.drawable.widget_bg_cloud
    }

    private fun fit(sizeDp: Int, perDp: Int, min: Int, max: Int): Int =
        ((sizeDp - 24) / perDp).coerceIn(min, max)

    private fun build(ctx: Context, cls: Class<*>, snap: Snapshot?, wDp: Int, hDp: Int): RemoteViews {
        val kind = when (cls) {
            NowWidget::class.java -> 0
            TodayWidget::class.java -> 1
            WeekWidget::class.java -> 2
            FullWidget::class.java -> 3
            DetailWidget::class.java -> 4
            RainWidget::class.java -> 5
            else -> 6 // ChartWidget
        }
        val layout = when (kind) {
            0 -> R.layout.widget_now
            1 -> R.layout.widget_today
            2 -> R.layout.widget_week
            3 -> R.layout.widget_full
            4 -> R.layout.widget_detail
            5 -> R.layout.widget_rain
            else -> R.layout.widget_chart
        }
        val v = RemoteViews(ctx.packageName, layout)

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        v.setOnClickPendingIntent(R.id.w_root, open)

        // Quanti elementi mostrare, in base alla dimensione scelta
        val hourCount = fit(wDp, 50, 2, 6)
        val dayCount = fit(wDp, 44, 3, 7)
        val showHours = when (kind) {
            1 -> hDp >= 100
            3 -> hDp >= 190
            else -> false
        }
        val dayRows = if (kind == 3) {
            ((hDp - 24 - 56 - (if (showHours) 79 else 0)) / 34).coerceIn(0, 5)
        } else {
            0
        }
        val showDays = kind == 2 && hDp >= 100
        val showMinMax = kind != 0 && hDp >= 100

        if (kind == 1 || kind == 2 || kind == 3) {
            v.show(ctx, "w_minmax", showMinMax)
            if (kind == 1) {
                v.show(ctx, "w_hours", showHours)
                v.show(ctx, "dv1", showHours)
            }
            if (kind == 2) {
                v.show(ctx, "w_days", showDays)
                v.show(ctx, "dv1", showDays)
            }
            if (kind == 3) {
                v.show(ctx, "w_hours", showHours)
                v.show(ctx, "dv1", showHours)
                v.show(ctx, "dv2", dayRows > 0)
                for (k in 0 until 5) v.show(ctx, "rc$k", k < dayRows)
            }
            if (kind == 1 || kind == 3) {
                for (k in 0 until 6) v.show(ctx, "hc$k", k < hourCount)
            }
            if (kind == 2) {
                for (k in 0 until 7) v.show(ctx, "dc$k", k < dayCount)
            }
        }
        if (kind == 4) {
            v.show(ctx, "w_stats", hDp >= 130)
            v.show(ctx, "w_minmax", hDp >= 150)
        }
        if (kind == 5 || kind == 6) {
            v.show(ctx, "w_minmax", false)
            v.show(ctx, "w_chart", hDp >= 80)
        }

        if (snap == null) {
            v.put(ctx, "w_city", "Scegli la località")
            v.put(ctx, "w_cond", "Apri l'app › Impostazioni")
            return v
        }

        val w = snap.data
        val c = w.current
        val d = w.daily
        val h = w.hourly
        val isDay = c.isDay == 1
        val cond = condition(c.weatherCode, isDay)

        v.setInt(R.id.w_root, "setBackgroundResource", backgroundFor(c.weatherCode, isDay))
        v.put(ctx, "w_city", snap.place.name)
        v.icon(ctx, "w_icon", c.weatherCode, isDay, 46)
        v.put(ctx, "w_temp", degrees(c.temperature))
        v.put(ctx, "w_cond", cond.label)
        v.put(ctx, "w_minmax", "Min ${degrees(d.min(0))}  ·  Max ${degrees(d.max(0))}")

        // Previsioni orarie ogni 1 o ogni 3 ore (scelta nelle Impostazioni)
        if (showHours && (kind == 1 || kind == 3)) {
            val step = Prefs.hourStep(ctx)
            val now = w.nowIndex()
            for (k in 0 until hourCount) {
                val i = now + step * (k + 1)
                if (i >= h.time.size) break
                v.put(ctx, "h${k}_time", "${hourOf(h.time[i])}h")
                v.icon(ctx, "h${k}_icon", h.code(i), h.day(i), 28)
                v.put(ctx, "h${k}_temp", degrees(h.temp(i)))
            }
        }

        // Settimana: giorni visibili in base alla larghezza
        if (kind == 2) {
            for (k in 0 until 7) {
                if (k >= d.time.size) break
                v.put(ctx, "d${k}_name", if (k == 0) "Oggi" else dowShort(d.time[k]))
                v.icon(ctx, "d${k}_icon", d.code(k), true, 26)
                v.put(ctx, "d${k}_max", degrees(d.max(k)))
                v.put(ctx, "d${k}_min", degrees(d.min(k)))
            }
        }

        // Completo: righe giornaliere in base all'altezza
        if (kind == 3) {
            for (k in 0 until 5) {
                if (k >= d.time.size) break
                val dc = condition(d.code(k))
                v.put(ctx, "r${k}_name", if (k == 0) "Oggi" else if (k == 1) "Domani" else dowShort(d.time[k]))
                v.icon(ctx, "r${k}_icon", d.code(k), true, 26)
                v.put(ctx, "r${k}_cond", dc.label)
                v.put(ctx, "r${k}_min", degrees(d.min(k)))
                v.put(ctx, "r${k}_max", degrees(d.max(k)))
                v.put(ctx, "r${k}_rain", d.prob(k)?.let { "$it%" } ?: "")
            }
        }

        // Dettagli: quattro dati in riquadri
        if (kind == 4) {
            v.put(ctx, "st0_v", "${c.humidity}%")
            v.put(ctx, "st0_l", "Umidità")
            v.put(ctx, "st1_v", "${number(c.windSpeed)} km/h")
            v.put(ctx, "st1_l", "Vento ${compass(c.windDirection)} · ${number(c.windSpeed / 3.6, 1)} m/s")
            v.put(ctx, "st2_v", "${d.prob(0) ?: 0}%")
            v.put(ctx, "st2_l", "Pioggia oggi")
            v.put(ctx, "st3_v", number(d.uv(0), 1))
            v.put(ctx, "st3_l", "Indice UV")
        }

        // Grafici disegnati in un'immagine
        if (kind == 5 || kind == 6) {
            val dens = ctx.resources.displayMetrics.density
            val wPx = ((wDp - 24) * dens).toInt().coerceIn(200, 900)
            val chartDp = (hDp - 24 - (if (kind == 5) 78 else 52)).coerceAtLeast(50)
            val hPx = (chartDp * dens).toInt().coerceIn(100, 600)
            val i = id(ctx, "w_chart")
            if (kind == 5) {
                val note = nowcastText(w.minutely)
                v.put(ctx, "w_note", if (note.isEmpty()) "Pioggia prevista nelle prossime ore" else note)
                if (i != 0) v.setImageViewBitmap(i, WidgetCharts.rain(snap, wPx, hPx, dens))
            } else {
                if (i != 0) v.setImageViewBitmap(i, WidgetCharts.temp24(snap, wPx, hPx, dens))
            }
        }
        return v
    }
}
