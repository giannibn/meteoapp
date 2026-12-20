package com.meteo.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.meteo.app.data.Snapshot
import com.meteo.app.data.clock
import com.meteo.app.data.hourOf
import com.meteo.app.data.nowIndex

/** Grafici disegnati in un'immagine, per i widget (le viste dei widget non possono disegnare da sole). */
object WidgetCharts {

    private fun fill(color: Int): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        p.style = Paint.Style.FILL
        return p
    }

    private fun stroke(color: Int, w: Float): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        p.style = Paint.Style.STROKE
        p.strokeWidth = w
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        return p
    }

    private fun text(color: Int, sizePx: Float, bold: Boolean = false): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        p.textSize = sizePx
        p.textAlign = Paint.Align.CENTER
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return p
    }

    /** Curva delle temperature delle prossime 24 ore, con le barre della probabilità di pioggia. */
    fun temp24(snap: Snapshot, wPx: Int, hPx: Int, dens: Float): Bitmap {
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val h = snap.data.hourly
        val now = snap.data.nowIndex()
        val idx = (0..24).map { now + it }.filter { it < h.time.size }
        val temps = idx.map { h.temp(it) }
        val valid = temps.filterNotNull()
        if (valid.size < 2) return bmp

        val tMin = valid.minOrNull() ?: 0.0
        val tMax = valid.maxOrNull() ?: 0.0
        val span = (tMax - tMin).coerceAtLeast(1.0)
        val padX = 14f * dens
        val top = 20f * dens
        val bottom = 32f * dens
        val chartH = hPx - top - bottom
        val n = idx.size

        fun px(i: Int): Float = padX + (wPx - 2 * padX) * i / (n - 1).coerceAtLeast(1).toFloat()
        fun py(t: Double): Float = top + (1f - ((t - tMin) / span).toFloat()) * chartH

        // barre della pioggia, in basso
        val rainPaint = fill(0x66A5D8FF)
        val baseY = hPx - 16f * dens
        for (k in 0 until n) {
            val p = (h.prob(idx[k]) ?: 0) / 100f
            if (p > 0.05f) {
                val x = px(k)
                c.drawRoundRect(
                    RectF(x - 3f * dens, baseY - 13f * dens * p, x + 3f * dens, baseY),
                    2f * dens, 2f * dens, rainPaint
                )
            }
        }

        // area e linea
        val line = Path()
        val area = Path()
        var started = false
        var lastX = 0f
        var firstX = 0f
        for (k in 0 until n) {
            val t = temps[k] ?: continue
            val x = px(k)
            val y = py(t)
            if (!started) {
                line.moveTo(x, y)
                area.moveTo(x, hPx.toFloat())
                area.lineTo(x, y)
                firstX = x
                started = true
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
            lastX = x
        }
        area.lineTo(lastX, hPx.toFloat())
        area.lineTo(firstX, hPx.toFloat())
        area.close()
        val areaPaint = fill(0xFFFFFFFF.toInt())
        areaPaint.shader = LinearGradient(0f, top, 0f, hPx.toFloat(), 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawPath(area, areaPaint)
        c.drawPath(line, stroke(0xFFFFFFFF.toInt(), 2.5f * dens))

        // valori ogni 4 ore e punto finale
        val valPaint = text(0xFFFFFFFF.toInt(), 11f * dens, true)
        val dot = fill(0xFFFFFFFF.toInt())
        val dotIn = fill(0xFFFFB347.toInt())
        for (k in 0 until n step 4) {
            val t = temps[k] ?: continue
            val x = px(k)
            val y = py(t)
            c.drawCircle(x, y, 4f * dens, dot)
            c.drawCircle(x, y, 2.5f * dens, dotIn)
            val tx = x.coerceIn(14f * dens, wPx - 14f * dens)
            c.drawText("${Math.round(t)}°", tx, y - 8f * dens, valPaint)
        }

        // etichette delle ore
        val lab = text(0xFFD6E6FA.toInt(), 10f * dens)
        for (k in 0 until n step 4) {
            val tx = px(k).coerceIn(14f * dens, wPx - 14f * dens)
            c.drawText("${hourOf(h.time[idx[k]])}h", tx, hPx - 3f * dens, lab)
        }
        return bmp
    }

    /** Pioggia dei prossimi minuti (dato a 15 minuti) oppure, se manca, delle prossime 12 ore. */
    fun rain(snap: Snapshot, wPx: Int, hPx: Int, dens: Float): Bitmap {
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val m = snap.data.minutely
        val mp = m?.precipitation
        val mt = m?.time

        val vals = ArrayList<Double>()
        val labels = ArrayList<String>()
        if (mp != null && mt != null && mp.isNotEmpty()) {
            for (k in mp.indices) {
                vals.add(mp[k] ?: 0.0)
                labels.add(clock(mt.getOrNull(k)))
            }
        } else {
            val h = snap.data.hourly
            val now = snap.data.nowIndex()
            for (k in 1..12) {
                val i = now + k
                if (i >= h.time.size) break
                vals.add(h.mm(i) ?: 0.0)
                labels.add("${hourOf(h.time[i])}h")
            }
        }
        if (vals.isEmpty()) return bmp

        val peak = (vals.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
        val padX = 10f * dens
        val labelH = 16f * dens
        val chartH = hPx - labelH - 4f * dens
        val slot = (wPx - 2 * padX) / vals.size
        val bar = slot * 0.62f
        val wet = fill(0xFF74C0FC.toInt())
        val dry = fill(0x33FFFFFF)
        val lab = text(0xFFD6E6FA.toInt(), 10f * dens)
        for (k in vals.indices) {
            val v = vals[k]
            val cx = padX + slot * (k + 0.5f)
            val bh = (4f * dens + (chartH - 4f * dens) * (v / peak).toFloat()).coerceAtMost(chartH)
            c.drawRoundRect(
                RectF(cx - bar / 2, chartH - bh, cx + bar / 2, chartH),
                3f * dens, 3f * dens, if (v >= 0.1) wet else dry
            )
            if (k % 2 == 0) c.drawText(labels[k], cx, hPx - 3f * dens, lab)
        }
        return bmp
    }
}
