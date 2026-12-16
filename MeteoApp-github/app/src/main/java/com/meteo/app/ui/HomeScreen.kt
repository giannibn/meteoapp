package com.meteo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.data.Snapshot
import com.meteo.app.data.WeatherUiState
import com.meteo.app.data.aqiLabel
import com.meteo.app.data.clock
import com.meteo.app.data.compass
import com.meteo.app.data.condition
import com.meteo.app.data.dayDate
import com.meteo.app.data.dayTop
import com.meteo.app.data.degrees
import com.meteo.app.data.dowLong
import com.meteo.app.data.dowShort
import com.meteo.app.data.hourOf
import com.meteo.app.data.moonPhase
import com.meteo.app.data.nowIndex
import com.meteo.app.data.number
import com.meteo.app.data.summaryText
import com.meteo.app.data.uvLabel
import com.meteo.app.data.windShort
import com.meteo.app.data.windText
import com.meteo.app.ui.theme.MeteoColors
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Date

@Composable
fun HomeScreen(vm: WeatherViewModel) {
    val state by vm.state.collectAsState()
    val place by vm.defaultPlace.collectAsState()
    val hs by vm.hourStep.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    var day by rememberSaveable { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().background(MeteoColors.Bg)) {
        AppBar(
            title = place?.name ?: "Meteo",
            subtitle = place?.sub ?: "",
            trailing = "⚙️",
            onTrailing = { vm.openSettings() },
            secondary = "🔄",
            onSecondary = { vm.reload() }
        )
        when (val s = state) {
            is WeatherUiState.Success -> {
                TabBar(listOf("Oggi", "Ora per ora", "16 giorni"), tab) { tab = it }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 5.dp)
                ) {
                    when (tab) {
                        0 -> TodayTab(s.snap, hs) { vm.setHourStep(it) }
                        1 -> HourlyTab(s.snap, day, hs, { vm.setHourStep(it) }) { day = it }
                        else -> DaysTab(s.snap) { day = it; tab = 1 }
                    }
                    Footer(s.snap)
                }
            }
            is WeatherUiState.Loading -> CenterBox {
                Spacer(Modifier.height(80.dp))
                CircularProgressIndicator(color = MeteoColors.Blue)
            }
            is WeatherUiState.Error -> CenterBox {
                Spacer(Modifier.height(80.dp))
                TextAlignCenter(s.message)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.reload() }) { Text("Riprova") }
            }
            is WeatherUiState.Idle -> CenterBox {
                Spacer(Modifier.height(80.dp))
                TextAlignCenter("Scegli la località predefinita nelle Impostazioni.")
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.openSettings() }) { Text("Apri Impostazioni") }
            }
        }
    }
}

// ── Scheda OGGI ──────────────────────────────────────────────────────────────

private data class Slot(val name: String, val range: String, val center: Int, val from: Int, val to: Int)

private val SLOTS = listOf(
    Slot("Notte", "00-06", 3, 0, 5),
    Slot("Mattina", "06-12", 9, 6, 11),
    Slot("Pomeriggio", "12-18", 15, 12, 17),
    Slot("Sera", "18-24", 21, 18, 23)
)

@Composable
fun TodayTab(snap: Snapshot, hs: Int, onStep: (Int) -> Unit) {
    val w = snap.data
    val c = w.current
    val d = w.daily
    val h = w.hourly
    val nowIdx = w.nowIndex()
    val cond = condition(c.weatherCode, c.isDay == 1)

    // Intestazione meteo attuale: lo sfondo cambia con il tempo e con giorno/notte
    val colors = heroColors(c.weatherCode, c.isDay == 1)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(colors.first, colors.second)))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(cond.emoji, fontSize = 64.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(degrees(c.temperature), color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Bold)
                Text(cond.label, color = Color.White, fontSize = 16.sp)
                Text("Percepita ${degrees(c.feelsLike)}", color = Color(0xFFE3EEFB), fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("MAX", color = Color(0xFFE3EEFB), fontSize = 11.sp)
                Text(degrees(d.max(0)), color = Color(0xFFFFD08A), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("MIN", color = Color(0xFFE3EEFB), fontSize = 11.sp)
                Text(degrees(d.min(0)), color = Color(0xFFBFE3FF), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x40FFFFFF)))
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("💧 ${c.humidity}%", color = Color.White, fontSize = 13.sp)
            Text("🌧 ${d.prob(0) ?: 0}%", color = Color.White, fontSize = 13.sp)
            Text("💨 ${number(c.windSpeed)} km/h", color = Color.White, fontSize = 13.sp)
            Text("☁️ ${c.cloudCover ?: 0}%", color = Color.White, fontSize = 13.sp)
        }
    }

    Panel("Previsioni di oggi") {
        Text(
            summaryText(snap.place, w, 0),
            Modifier.padding(12.dp),
            color = MeteoColors.Ink,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }

    Panel("Prossime 24 ore") {
        StepChips(hs, onStep)
        val idxs = (1..24).filter { it % hs == 0 }.map { nowIdx + it }.filter { it < h.time.size }
        Box(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            HourlyChart(
                hours = idxs.map { String.format("%02d:00", hourOf(h.time[it])) },
                emojis = idxs.map { condition(h.code(it), h.day(it)).emoji },
                temps = idxs.map { h.temp(it) },
                probs = idxs.map { h.prob(it) },
                colW = if (hs == 3) 84 else 56
            )
        }
    }

    Panel("Oggi per fasce orarie") {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            for (s in SLOTS) {
                val ci = s.center
                val prob = (s.from..s.to).mapNotNull { h.prob(it) }.maxOrNull()
                val sc = condition(h.code(ci), h.day(ci))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(s.range, color = MeteoColors.Muted, fontSize = 11.sp)
                    Text(sc.emoji, fontSize = 28.sp)
                    Text(degrees(h.temp(ci)), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (prob != null) "$prob%" else "",
                        color = MeteoColors.Rain,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    Panel("Condizioni attuali") {
        StatRow("Umidità", "${c.humidity}%")
        StatRow("Pressione", c.pressure?.let { "${number(it)} hPa" } ?: "--", shaded = true)
        StatRow("Vento", "${compass(c.windDirection)} ${windText(c.windSpeed)}")
        StatRow("Raffiche", windText(c.gusts), shaded = true)
        StatRow("Nuvolosità", c.cloudCover?.let { "$it%" } ?: "--")
        StatRow("Precipitazioni", c.precipitation?.let { "${number(it, 1)} mm" } ?: "--", shaded = true)
        StatRow("Indice UV massimo", "${number(d.uv(0), 1)} · ${uvLabel(d.uv(0))}")
        StatRow(
            "Zero termico",
            h.zero(nowIdx)?.let { "${number(it)} m" } ?: "--",
            shaded = true
        )
    }

    Panel("Sole e luna") {
        val rise = d.rise(0)
        val set = d.set(0)
        val moon = moonPhase(LocalDate.parse(d.time[0]))
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("🌅 ${clock(rise)}", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${clock(set)} 🌇", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MeteoColors.Line)) {
                Box(
                    Modifier
                        .fillMaxWidth(sunFraction(c.time, rise, set))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(MeteoColors.Accent, MeteoColors.Max)))
                )
            }
        }
        StatRow("Alba", clock(rise))
        StatRow("Tramonto", clock(set), shaded = true)
        StatRow("Ore di luce", daylight(rise, set))
        StatRow("Ore di sole previste", d.sunHours(0)?.let { "${number(it, 1)} h" } ?: "--", shaded = true)
        StatRow("Luna", "${moon.emoji} ${moon.name} · ${moon.illumination}%")
    }

    val air = snap.air
    if (air != null && air.aqi != null) {
        Panel("Qualità dell'aria") {
            StatRow("Indice europeo (EAQI)", "${number(air.aqi)} · ${aqiLabel(air.aqi)}")
            StatRow("PM10", air.pm10?.let { "${number(it, 1)} µg/m³" } ?: "--", shaded = true)
            StatRow("PM2,5", air.pm25?.let { "${number(it, 1)} µg/m³" } ?: "--")
            StatRow("Ozono", air.ozone?.let { "${number(it)} µg/m³" } ?: "--", shaded = true)
            StatRow("Biossido di azoto", air.no2?.let { "${number(it, 1)} µg/m³" } ?: "--")
        }
    }

    val uri = LocalUriHandler.current
    Panel("Mappe") {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    try {
                        uri.openUri("https://www.rainviewer.com/map.html?loc=${snap.place.lat},${snap.place.lon},7")
                    } catch (e: Exception) { }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Radar pioggia") }
            Button(
                onClick = {
                    try {
                        uri.openUri("https://www.windy.com/${snap.place.lat}/${snap.place.lon}?${snap.place.lat},${snap.place.lon},7")
                    } catch (e: Exception) { }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Mappa vento") }
        }
    }
}

private fun sunFraction(now: String, rise: String?, set: String?): Float = try {
    val total = Duration.between(LocalDateTime.parse(rise), LocalDateTime.parse(set)).toMinutes().toFloat()
    val done = Duration.between(LocalDateTime.parse(rise), LocalDateTime.parse(now)).toMinutes().toFloat()
    (done / total).coerceIn(0f, 1f)
} catch (e: Exception) {
    0f
}

private fun daylight(rise: String?, set: String?): String = try {
    val m = Duration.between(LocalDateTime.parse(rise), LocalDateTime.parse(set)).toMinutes()
    "${m / 60} h ${String.format("%02d", m % 60)} min"
} catch (e: Exception) {
    "--"
}

// ── Scheda ORA PER ORA ───────────────────────────────────────────────────────

@Composable
fun HourlyTab(snap: Snapshot, day: Int, hs: Int, onStep: (Int) -> Unit, onDay: (Int) -> Unit) {
    val w = snap.data
    val d = w.daily
    val h = w.hourly
    val dayIdx = day.coerceIn(0, d.time.size - 1)
    val nowIdx = w.nowIndex()

    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp)) {
        for (i in d.time.indices) {
            Chip("${dayTop(d.time[i], i)} ${d.time[i].substring(8, 10).trimStart('0')}", i == dayIdx) { onDay(i) }
        }
    }

    Panel("${dowLong(d.time[dayIdx])} ${dayDate(d.time[dayIdx])}") {
        Text(
            summaryText(snap.place, w, dayIdx),
            Modifier.padding(12.dp),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }

    Panel("Andamento della giornata") {
        StepChips(hs, onStep)
        val idxs = (0 until 24 step hs).map { dayIdx * 24 + it }.filter { it < h.time.size }
        Box(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            HourlyChart(
                hours = idxs.map { String.format("%02d:00", hourOf(h.time[it])) },
                emojis = idxs.map { condition(h.code(it), h.day(it)).emoji },
                temps = idxs.map { h.temp(it) },
                probs = idxs.map { h.prob(it) },
                colW = if (hs == 3) 84 else 56
            )
        }
    }

    Panel("Riepilogo del giorno") {
        StatRow("Temperatura massima", degrees(d.max(dayIdx)))
        StatRow("Temperatura minima", degrees(d.min(dayIdx)), shaded = true)
        StatRow("Precipitazioni", "${number(d.mm(dayIdx), 1)} mm · ${d.prob(dayIdx) ?: 0}%")
        StatRow("Neve", "${number(d.snow(dayIdx), 1)} cm", shaded = true)
        StatRow("Vento massimo", "${d.dir(dayIdx)?.let { compass(it) } ?: ""} ${windText(d.wind(dayIdx))}")
        StatRow("Raffiche massime", windText(d.gust(dayIdx)), shaded = true)
        StatRow("Indice UV massimo", "${number(d.uv(dayIdx), 1)} · ${uvLabel(d.uv(dayIdx))}")
        StatRow("Alba / Tramonto", "${clock(d.rise(dayIdx))} / ${clock(d.set(dayIdx))}", shaded = true)
    }

    Panel("Ora per ora") {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFFF4F8FD)).padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Cell("Ora", 0.8f, MeteoColors.Muted, 11, true)
            Cell("Meteo", 0.8f, MeteoColors.Muted, 11, true)
            Cell("Temp.", 1f, MeteoColors.Muted, 11, true)
            Cell("Pioggia", 1.4f, MeteoColors.Muted, 11, true)
            Cell("Vento km/h · m/s", 1.9f, MeteoColors.Muted, 11, true)
        }
        for (hr in 0 until 24 step hs) {
            val i = dayIdx * 24 + hr
            if (i >= h.time.size) break
            val isNow = i == nowIdx
            val hc = condition(h.code(i), h.day(i))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isNow -> MeteoColors.AccentSoft
                            hr % 2 == 1 -> Color(0xFFF9FBFE)
                            else -> Color.White
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Cell(String.format("%02d", hr), 0.8f, MeteoColors.Ink, 13, true)
                Cell(hc.emoji, 0.8f, size = 20)
                Cell(degrees(h.temp(i)), 1f, MeteoColors.Ink, 14, true)
                val prob = h.prob(i)
                val mm = h.mm(i)
                Cell(
                    (if (prob != null) "$prob%" else "") + (if (mm != null && mm > 0.0) "  ${number(mm, 1)} mm" else ""),
                    1.4f,
                    MeteoColors.Rain,
                    12
                )
                Row(
                    Modifier.weight(1.9f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WindArrow(h.dir(i), 13)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${h.dir(i)?.let { compass(it) } ?: ""} ${windShort(h.wind(i))}",
                        fontSize = 12.sp,
                        color = MeteoColors.Ink
                    )
                }
            }
        }
    }
}

// ── Scheda 16 GIORNI ─────────────────────────────────────────────────────────

@Composable
fun DaysTab(snap: Snapshot, onPick: (Int) -> Unit) {
    val d = snap.data.daily
    val gMin = d.tempMin.filterNotNull().minOrNull() ?: 0.0
    val gMax = d.tempMax.filterNotNull().maxOrNull() ?: 0.0
    Panel("Prossimi ${d.time.size} giorni") {
        for (i in d.time.indices) {
            val dc = condition(d.code(i))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (i % 2 == 1) Color(0xFFF9FBFE) else Color.White)
                    .clickable { onPick(i) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.width(60.dp)) {
                    Text(
                        if (i == 0) "Oggi" else if (i == 1) "Domani" else dowShort(d.time[i]),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(dayDate(d.time[i]), color = MeteoColors.Muted, fontSize = 11.sp)
                }
                Text(dc.emoji, Modifier.width(40.dp), fontSize = 26.sp)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            degrees(d.min(i)),
                            Modifier.width(34.dp),
                            color = MeteoColors.Min,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.End
                        )
                        Box(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            RangeBar(d.min(i), d.max(i), gMin, gMax, Modifier.fillMaxWidth())
                        }
                        Text(
                            degrees(d.max(i)),
                            Modifier.width(34.dp),
                            color = MeteoColors.Max,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(dc.label, color = MeteoColors.Muted, fontSize = 11.sp, maxLines = 1)
                }
                Column(Modifier.width(64.dp), horizontalAlignment = Alignment.End) {
                    Text("💧 ${d.prob(i) ?: 0}%", color = MeteoColors.Rain, fontSize = 12.sp)
                    Text(windShort(d.wind(i)), color = MeteoColors.Muted, fontSize = 11.sp)
                }
            }
        }
    }
    Text(
        "Tocca un giorno per il dettaglio ora per ora. Vento in km/h · m/s. Le previsioni oltre i 7 giorni sono meno affidabili.",
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        color = MeteoColors.Muted,
        fontSize = 12.sp
    )
}

@Composable
private fun Footer(snap: Snapshot) {
    val time = SimpleDateFormat("HH:mm", java.util.Locale("it", "IT")).format(Date(snap.timestamp))
    Text(
        "Aggiornato alle $time\nDati meteo: Open-Meteo.com (CC BY 4.0) · Qualità dell'aria: CAMS / Copernicus\nMappe: RainViewer e Windy · App open source",
        Modifier.fillMaxWidth().padding(16.dp),
        color = MeteoColors.Muted,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        lineHeight = 16.sp
    )
}
