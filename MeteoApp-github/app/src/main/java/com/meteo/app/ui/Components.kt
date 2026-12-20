package com.meteo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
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
            .background(Brush.horizontalGradient(listOf(MeteoColors.Blue, MeteoColors.BlueLight)))
            .padding(horizontal = 6.dp, vertical = 10.dp),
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
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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

/** Schede: la scheda attiva ha una barra arancione; si cambia anche scorrendo col dito. */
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
                    color = if (on) Color.White else Color(0xFF9FBCE3),
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Box(
                    Modifier.width(28.dp).height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (on) MeteoColors.Accent else Color.Transparent)
                )
            }
        }
    }
}

/** Scheda con angoli arrotondati, ombra leggera e titolo colorato. */
@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .background(MeteoColors.Card)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(4.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(MeteoColors.Accent))
            Spacer(Modifier.width(8.dp))
            Text(
                title.uppercase(IT),
                color = Color(0xFF9DD0FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
        content()
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .padding(end = 6.dp)
            .clip(shape)
            .background(if (selected) MeteoColors.Bright else Color(0x26FFFFFF))
            .border(1.dp, if (selected) MeteoColors.Bright else MeteoColors.Line, shape)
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

/** Riga etichetta / valore con filo sottile. */
@Composable
fun StatRow(label: String, value: String, shaded: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = MeteoColors.Muted, fontSize = 14.sp)
        Text(value, color = MeteoColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(MeteoColors.Line))
}

/** Riquadro con un dato: etichetta piccola, valore grande, nota facoltativa. */
@Composable
fun StatTile(label: String, value: String, note: String = "", modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x26FFFFFF))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, color = MeteoColors.Muted, fontSize = 12.sp, maxLines = 1)
        Text(value, color = MeteoColors.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (note.isNotEmpty()) Text(note, color = MeteoColors.Muted, fontSize = 11.sp, maxLines = 1)
    }
}

/** Righe di riquadri, due per riga. */
@Composable
fun TileGrid(items: List<Triple<String, String, String>>) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (pair in items.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in pair) StatTile(t.first, t.second, t.third, Modifier.weight(1f))
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Barra di livello da 0 a 1 con colore. */
@Composable
fun LevelBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Int = 8) {
    val f = fraction.coerceIn(0f, 1f)
    Box(modifier.height(height.dp).clip(RoundedCornerShape(height.dp)).background(MeteoColors.Line)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(height.dp)).background(color))
    }
}

/** Icona meteo disegnata in codice. */
@Composable
fun WeatherIcon(code: Int, isDay: Boolean, iconSize: Dp = 40.dp, modifier: Modifier = Modifier, light: Boolean = false) {
    val px = with(LocalDensity.current) { iconSize.roundToPx() }
    val bmp = remember(code, isDay, px, light) { WeatherArt.bitmap(code, isDay, px, light).asImageBitmap() }
    Image(bitmap = bmp, contentDescription = null, modifier = modifier.size(iconSize))
}

/** Icona che fluttua lentamente (intestazione). */
@Composable
fun FloatingIcon(code: Int, isDay: Boolean, iconSize: Dp) {
    val t = rememberInfiniteTransition(label = "float")
    val dy by t.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy"
    )
    Box(Modifier.offset(y = dy.dp)) { WeatherIcon(code, isDay, iconSize, light = false) }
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

/** Sfondo della pagina: sfumatura chiara che segue il tempo e il giorno/notte. */
fun pageColors(code: Int, isDay: Boolean): Pair<Color, Color> = when {
    !isDay -> Pair(Color(0xFF0F2547), Color(0xFF34568F))
    code == 0 || code == 1 -> Pair(Color(0xFF1E78D6), Color(0xFF8EC5F7))
    code == 2 -> Pair(Color(0xFF3B7FC0), Color(0xFF9BC3E8))
    code == 45 || code == 48 -> Pair(Color(0xFF7B8996), Color(0xFFB5BFC8))
    code in 51..67 || code in 80..82 -> Pair(Color(0xFF445F7D), Color(0xFF8196AE))
    code in 95..99 -> Pair(Color(0xFF30345A), Color(0xFF6A6F9A))
    code in 71..77 || code == 85 || code == 86 -> Pair(Color(0xFF7F9BB8), Color(0xFFC4D3E2))
    else -> Pair(Color(0xFF5F7C99), Color(0xFFA3B8CC))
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

/** Scelta del passo delle previsioni orarie: ogni ora o ogni 3 ore. */
@Composable
fun StepChips(step: Int, onStep: (Int) -> Unit) {
    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Chip("Ogni ora", step == 1) { onStep(1) }
        Chip("Ogni 3 ore", step == 3) { onStep(3) }
    }
}

/** Curva delle temperature a tutta larghezza (nessuno scorrimento laterale). */
@Composable
fun TempCurve(temps: List<Double?>, labels: List<String>, modifier: Modifier = Modifier) {
    val valid = temps.filterNotNull()
    if (temps.size < 2 || valid.isEmpty()) return
    val tMin = valid.minOrNull() ?: 0.0
    val tMax = valid.maxOrNull() ?: 0.0
    val span = (tMax - tMin).coerceAtLeast(1.0)
    Column(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text("▲ ${degrees(tMax)}", color = MeteoColors.Max, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("▼ ${degrees(tMin)}", color = MeteoColors.Min, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val padV = 12.dp.toPx()
            val padH = 6.dp.toPx()
            val h = size.height - 2 * padV
            val n = temps.size
            val pts = ArrayList<Offset>()
            for (i in 0 until n) {
                val t = temps[i]
                if (t != null) {
                    val x = padH + (size.width - 2 * padH) * i / (n - 1).toFloat()
                    val y = padV + (1f - ((t - tMin) / span).toFloat()) * h
                    pts.add(Offset(x, y))
                }
            }
            if (pts.size >= 2) {
                val line = Path()
                line.moveTo(pts[0].x, pts[0].y)
                for (k in 1 until pts.size) line.lineTo(pts[k].x, pts[k].y)
                val fill = Path()
                fill.moveTo(pts[0].x, size.height)
                for (p in pts) fill.lineTo(p.x, p.y)
                fill.lineTo(pts[pts.size - 1].x, size.height)
                fill.close()
                drawPath(fill, brush = Brush.verticalGradient(listOf(Color(0x66F08C00), Color(0x00F08C00))))
                drawPath(line, color = MeteoColors.Max, style = Stroke(width = 3.dp.toPx()))
                val last = pts[pts.size - 1]
                drawCircle(Color.White, 6.dp.toPx(), last)
                drawCircle(MeteoColors.Max, 4.dp.toPx(), last)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (l in labels) Text(l, color = MeteoColors.Muted, fontSize = 11.sp)
        }
    }
}


/** Barra di navigazione in basso, come nelle app meteo moderne. */
@Composable
fun BottomBar(items: List<Pair<String, String>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xF2061B38)).padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        items.forEachIndexed { i, item ->
            val on = i == selected
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.first, fontSize = 20.sp)
                Text(
                    item.second,
                    color = if (on) Color.White else Color(0xFF9FBCE3),
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/** Nuvole chiare che scorrono lentamente sullo sfondo (modalità «Animato»). */
@Composable
fun CloudyBackdrop() {
    val t = rememberInfiniteTransition(label = "sky")
    val x by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(90000, easing = LinearEasing), RepeatMode.Restart),
        label = "x"
    )
    Canvas(Modifier.fillMaxSize()) {
        val u = 26.dp.toPx()
        val clouds = listOf(Triple(0.10f, 0.20f, 1.0f), Triple(0.55f, 0.45f, 1.5f), Triple(0.30f, 0.72f, 1.2f))
        for (c in clouds) {
            val cx = ((c.first + x) % 1f) * (size.width + 8 * u) - 4 * u
            val cy = c.second * size.height
            val r = u * c.third
            val col = Color(0x18FFFFFF)
            drawCircle(col, r, Offset(cx, cy))
            drawCircle(col, r * 1.3f, Offset(cx + r * 1.1f, cy - r * 0.35f))
            drawCircle(col, r, Offset(cx + r * 2.2f, cy))
            drawCircle(col, r * 0.8f, Offset(cx + r * 3.0f, cy + r * 0.1f))
        }
    }
}
