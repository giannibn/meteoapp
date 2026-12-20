package com.meteo.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * Icone meteo disegnate in codice (nessuna immagine esterna).
 * Lo stesso disegno è usato dall'app e dai widget.
 */
object WeatherArt {

    private val cache = HashMap<String, Bitmap>()

    private const val SUN = 0xFFFFC233.toInt()
    private const val SUN_GLOW = 0x40FFC233
    private const val MOON = 0xFFFFE9A8.toInt()
    private const val CLOUD_W = 0xFFFFFFFF.toInt()
    private const val CLOUD_GREY_W = 0xFFC3CEDC.toInt()
    private const val CLOUD_L = 0xFFB4C4D9.toInt()
    private const val CLOUD_GREY_L = 0xFF8497B3.toInt()
    private var CLOUD = CLOUD_W
    private var CLOUD_GREY = CLOUD_GREY_W

    private const val CLOUD_DARK = 0xFF7D8BA3.toInt()
    private const val DROP = 0xFF5BB5FF.toInt()
    private const val BOLT = 0xFFFFD43B.toInt()

    private fun paint(color: Int, stroke: Float = 0f): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        if (stroke > 0f) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = stroke
            p.strokeCap = Paint.Cap.ROUND
        } else {
            p.style = Paint.Style.FILL
        }
        return p
    }

    /** Icona quadrata di [px] pixel per il codice meteo WMO indicato. */
    @Synchronized
    fun bitmap(code: Int, isDay: Boolean, px: Int, light: Boolean = false): Bitmap {
        val size = px.coerceIn(16, 512)
        val key = "${kind(code)}_${if (isDay) 1 else 0}_${if (light) 1 else 0}_$size"
        val hit = cache[key]
        if (hit != null) return hit
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        CLOUD = if (light) CLOUD_L else CLOUD_W
        CLOUD_GREY = if (light) CLOUD_GREY_L else CLOUD_GREY_W
        draw(Canvas(bmp), kind(code), isDay, size.toFloat())
        cache[key] = bmp
        return bmp
    }

    private fun kind(code: Int): Int = when (code) {
        0, 1 -> 0                      // sereno
        2 -> 1                         // parzialmente nuvoloso
        3 -> 2                         // coperto
        45, 48 -> 3                    // nebbia
        in 51..67, in 80..82 -> 4      // pioggia
        in 71..77, 85, 86 -> 5         // neve
        in 95..99 -> 6                 // temporale
        else -> 2
    }

    private fun draw(c: Canvas, kind: Int, day: Boolean, s: Float) {
        when (kind) {
            0 -> if (day) sun(c, s * 0.5f, s * 0.5f, s) else moon(c, s * 0.5f, s * 0.5f, s)
            1 -> {
                if (day) sun(c, s * 0.36f, s * 0.36f, s * 0.8f) else moon(c, s * 0.36f, s * 0.36f, s * 0.8f)
                cloud(c, s * 0.55f, s * 0.62f, s, CLOUD)
            }
            2 -> {
                cloud(c, s * 0.40f, s * 0.42f, s * 0.8f, CLOUD_GREY)
                cloud(c, s * 0.55f, s * 0.62f, s, CLOUD)
            }
            3 -> {
                cloud(c, s * 0.5f, s * 0.38f, s, CLOUD_GREY)
                val p = paint(0xFFE3EAF3.toInt(), s * 0.05f)
                c.drawLine(s * 0.22f, s * 0.68f, s * 0.78f, s * 0.68f, p)
                c.drawLine(s * 0.30f, s * 0.80f, s * 0.70f, s * 0.80f, p)
            }
            4 -> {
                cloud(c, s * 0.5f, s * 0.38f, s, CLOUD_GREY)
                val p = paint(DROP, s * 0.05f)
                for (k in 0..2) {
                    val x = s * (0.36f + 0.14f * k)
                    c.drawLine(x, s * 0.66f, x - s * 0.04f, s * 0.84f, p)
                }
            }
            5 -> {
                cloud(c, s * 0.5f, s * 0.38f, s, CLOUD_GREY)
                val p = paint(CLOUD)
                for (k in 0..2) {
                    c.drawCircle(s * (0.34f + 0.16f * k), s * 0.72f, s * 0.04f, p)
                }
                c.drawCircle(s * 0.42f, s * 0.86f, s * 0.04f, p)
                c.drawCircle(s * 0.58f, s * 0.86f, s * 0.04f, p)
            }
            else -> {
                cloud(c, s * 0.5f, s * 0.36f, s, CLOUD_DARK)
                val b = Path()
                b.moveTo(s * 0.54f, s * 0.54f)
                b.lineTo(s * 0.40f, s * 0.76f)
                b.lineTo(s * 0.51f, s * 0.76f)
                b.lineTo(s * 0.45f, s * 0.94f)
                b.lineTo(s * 0.65f, s * 0.68f)
                b.lineTo(s * 0.54f, s * 0.68f)
                b.lineTo(s * 0.61f, s * 0.54f)
                b.close()
                c.drawPath(b, paint(BOLT))
            }
        }
    }

    private fun sun(c: Canvas, cx: Float, cy: Float, u: Float) {
        c.drawCircle(cx, cy, u * 0.36f, paint(SUN_GLOW))
        val rays = paint(SUN, u * 0.045f)
        for (k in 0 until 8) {
            val a = k * Math.PI / 4.0
            val dx = cos(a).toFloat()
            val dy = sin(a).toFloat()
            c.drawLine(cx + dx * u * 0.29f, cy + dy * u * 0.29f, cx + dx * u * 0.40f, cy + dy * u * 0.40f, rays)
        }
        c.drawCircle(cx, cy, u * 0.20f, paint(SUN))
    }

    private fun moon(c: Canvas, cx: Float, cy: Float, u: Float) {
        val full = Path()
        full.addOval(RectF(cx - u * 0.22f, cy - u * 0.22f, cx + u * 0.22f, cy + u * 0.22f), Path.Direction.CW)
        val cut = Path()
        cut.addOval(RectF(cx - u * 0.07f, cy - u * 0.29f, cx + u * 0.37f, cy + u * 0.15f), Path.Direction.CW)
        full.op(cut, Path.Op.DIFFERENCE)
        c.drawPath(full, paint(MOON))
        val star = paint(0xFFFFFFFF.toInt())
        c.drawCircle(cx + u * 0.22f, cy - u * 0.16f, u * 0.025f, star)
        c.drawCircle(cx + u * 0.12f, cy + u * 0.20f, u * 0.02f, star)
    }

    private fun cloud(c: Canvas, cx: Float, cy: Float, u: Float, color: Int) {
        val p = paint(color)
        c.drawCircle(cx - u * 0.16f, cy + u * 0.02f, u * 0.16f, p)
        c.drawCircle(cx + u * 0.02f, cy - u * 0.06f, u * 0.22f, p)
        c.drawCircle(cx + u * 0.20f, cy + u * 0.03f, u * 0.15f, p)
        c.drawRoundRect(
            RectF(cx - u * 0.32f, cy + u * 0.02f, cx + u * 0.35f, cy + u * 0.19f),
            u * 0.085f, u * 0.085f, p
        )
    }
}
