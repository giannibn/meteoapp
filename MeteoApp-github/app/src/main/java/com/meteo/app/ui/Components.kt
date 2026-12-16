package com.meteo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.data.IT
import com.meteo.app.data.degrees
import com.meteo.app.ui.theme.MeteoColors

/** Barra superiore blu con titolo e, se serve, un pulsante a sinistra o a destra. */
@Composable
fun AppBar(
    title: String,
    subtitle: String = "",
    leading: String? = null,
    onLeading: () -> Unit = {},
    trailing: String? = null,
    onTrailing: () -> Unit = {},
    secondary: String? = null,
    onSecondary: () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MeteoColors.Blue)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Text(
                leading,
                Modifier.clickable { onLeading() }.padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 26.sp
            )
        } else {
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color(0xFFBBD3F2), fontSize = 12.sp, maxLines = 1)
            }
        }
        if (secondary != null) {
            Text(
                secondary,
                Modifier.clickable { onSecondary() }.padding(horizontal = 10.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 20.sp
            )
        }
        if (trailing != null) {
            Text(
                trailing,
                Modifier.clickable { onTrailing() }.padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 22.sp
            )
        }
    }
}

/** Schede orizzontali con sottolineatura arancione sulla scheda attiva. */
@Composable
fun TabBar(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(MeteoColors.BlueDark)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Column(
                Modifier.weight(1f).clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    label,
                    color = if (on) Color.White else Color(0xFFA9C4E8),
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(vertical = 11.dp)
                )
                Box(
                    Modifier.fillMaxWidth().height(3.dp)
                        .background(if (on) MeteoColors.Accent else Color.Transparent)
                )
            }
        }
    }
}

/** Sezione bianca con intestazione blu e filo arancione, come nelle pagine di ilMeteo.it. */
@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MeteoColors.Card)
    ) {
        Box(Modifier.fillMaxWidth().background(MeteoColors.Blue).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                title.uppercase(IT),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(MeteoColors.Accent))
        content()
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .padding(end = 6.dp)
            .clip(shape)
            .background(if (selected) MeteoColors.Blue else Color.White)
            .border(1.dp, if (selected) MeteoColors.Blue else MeteoColors.Line, shape)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (selected) Color.White else MeteoColors.Ink, fontSize = 13.sp)
    }
}

/** Cella di testo con larghezza proporzionale, per le tabelle. */
@Composable
fun RowScope.Cell(
    text: String,
    weight: Float,
    color: Color = MeteoColors.Ink,
    size: Int = 13,
    bold: Boolean = false,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text,
        modifier = Modifier.weight(weight),
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align
    )
}

/** Riga etichetta / valore. */
@Composable
fun StatRow(label: String, value: String, shaded: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (shaded) Color(0xFFF4F8FD) else Color.White)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = MeteoColors.Muted, fontSize = 14.sp)
        Text(value, color = MeteoColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CenterBox(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
fun TextAlignCenter(text: String, color: Color = MeteoColors.Muted) {
    Text(text, color = color, fontSize = 14.sp, textAlign = TextAlign.Center)
}


/** Colori dello sfondo meteo in base alla condizione e al giorno/notte. */
fun heroColors(code: Int, isDay: Boolean): Pair<Color, Color> = when {
    !isDay -> Pair(Color(0xFF0B1F3A), Color(0xFF244A82))
    code == 0 || code == 1 -> Pair(Color(0xFF0B5CBF), Color(0xFF4DA3F0))
    code == 2 -> Pair(Color(0xFF2F6FB5), Color(0xFF7FB2E5))
    code == 3 -> Pair(Color(0xFF52718F), Color(0xFF93AEC8))
    code == 45 || code == 48 -> Pair(Color(0xFF6F7F8F), Color(0xFFA9B6C2))
    code in 95..99 -> Pair(Color(0xFF2B2F4A), Color(0xFF5A5E86))
    code in 71..77 || code == 85 || code == 86 -> Pair(Color(0xFF6D87A6), Color(0xFFB7C9DD))
    else -> Pair(Color(0xFF38536E), Color(0xFF6483A3))
}

/** Freccia che indica verso dove soffia il vento (la direzione è quella di provenienza). */
@Composable
fun WindArrow(deg: Double?, size: Int = 14) {
    if (deg == null) return
    Text(
        "↑",
        Modifier.rotate((deg + 180).toFloat()),
        color = MeteoColors.Blue,
        fontSize = size.sp,
        fontWeight = FontWeight.Bold
    )
}

/** Barra dell'escursione termica, in scala sull'intero periodo. */
@Composable
fun RangeBar(min: Double?, max: Double?, gMin: Double, gMax: Double, modifier: Modifier = Modifier) {
    val span = (gMax - gMin).coerceAtLeast(1.0)
    val a = (((min ?: gMin) - gMin) / span).toFloat().coerceIn(0f, 1f)
    val b = (((max ?: gMax) - gMin) / span).toFloat().coerceIn(0f, 1f)
    val w = (b - a).coerceAtLeast(0.08f)
    val start = a.coerceAtMost(1f - w)
    val end = (1f - start - w).coerceAtLeast(0f)
    Row(modifier.height(6.dp).clip(RoundedCornerShape(3.dp)).background(MeteoColors.Line)) {
        if (start > 0f) Spacer(Modifier.weight(start))
        Box(
            Modifier
                .weight(w)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(MeteoColors.Min, MeteoColors.Max)))
        )
        if (end > 0f) Spacer(Modifier.weight(end))
    }
}

/**
 * Grafico orario: ora, icona, curva delle temperature con valori, barre della probabilità di pioggia.
 * Da mettere dentro un contenitore con scorrimento orizzontale.
 */
@Composable
fun HourlyChart(
    hours: List<String>,
    emojis: List<String>,
    temps: List<Double?>,
    probs: List<Int?>,
    colW: Int = 56
) {
    val n = temps.size
    val valid = temps.filterNotNull()
    if (n == 0 || valid.isEmpty()) return
    val tMin = valid.minOrNull() ?: 0.0
    val tMax = valid.maxOrNull() ?: 0.0
    val span = (tMax - tMin).coerceAtLeast(1.0)
    val chartH = 64
    val top = 26

    Column(Modifier.width((colW * n).dp)) {
        Row {
            for (i in 0 until n) {
                Column(Modifier.width(colW.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(hours[i], color = MeteoColors.Muted, fontSize = 12.sp)
                    Text(emojis[i], fontSize = 24.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height((chartH + top + 8).dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val cw = colW.dp.toPx()
                val topPx = top.dp.toPx()
                val hPx = chartH.dp.toPx()
                val pts = ArrayList<Offset>()
                for (i in 0 until n) {
                    val t = temps[i]
                    if (t != null) {
                        val y = topPx + (1f - ((t - tMin) / span).toFloat()) * hPx
                        pts.add(Offset(cw * i + cw / 2f, y))
                    }
                }
                if (pts.size >= 2) {
                    val line = Path()
                    line.moveTo(pts[0].x, pts[0].y)
                    for (k in 1 until pts.size) line.lineTo(pts[k].x, pts[k].y)
                    val fill = Path()
                    fill.moveTo(pts[0].x, pts[0].y)
                    for (k in 1 until pts.size) fill.lineTo(pts[k].x, pts[k].y)
                    fill.lineTo(pts[pts.size - 1].x, size.height)
                    fill.lineTo(pts[0].x, size.height)
                    fill.close()
                    drawPath(fill, brush = Brush.verticalGradient(listOf(Color(0x55E8590C), Color(0x00E8590C))))
                    drawPath(line, color = MeteoColors.Max, style = Stroke(width = 3.dp.toPx()))
                }
                for (pt in pts) {
                    drawCircle(Color.White, 5.dp.toPx(), pt)
                    drawCircle(MeteoColors.Max, 3.5.dp.toPx(), pt)
                }
            }
            for (i in 0 until n) {
                val t = temps[i]
                if (t != null) {
                    val y = top + (1f - ((t - tMin) / span).toFloat()) * chartH
                    Text(
                        degrees(t),
                        Modifier.offset(x = (colW * i).dp, y = (y - 24f).dp).width(colW.dp),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
        Row {
            for (i in 0 until n) {
                val p = probs.getOrNull(i) ?: 0
                Column(Modifier.width(colW.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(30.dp).width(colW.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .width(20.dp)
                                .height((30f * p / 100f).dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(MeteoColors.Rain)
                        )
                    }
                    Text("$p%", color = MeteoColors.Rain, fontSize = 11.sp)
                }
            }
        }
    }
}


/** Scelta del passo delle previsioni orarie: ogni ora o ogni 3 ore. */
@Composable
fun StepChips(step: Int, onStep: (Int) -> Unit) {
    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Chip("Ogni ora", step == 1) { onStep(1) }
        Chip("Ogni 3 ore", step == 3) { onStep(3) }
    }
}
