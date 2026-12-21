@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.meteo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.data.CurrentWeather
import com.meteo.app.data.HourlyWeather
import com.meteo.app.data.Snapshot
import com.meteo.app.data.WeatherUiState
import com.meteo.app.data.aqiLabel
import com.meteo.app.data.clock
import com.meteo.app.data.compass
import com.meteo.app.data.condition
import com.meteo.app.data.dayDate
import com.meteo.app.data.forecastAlerts
import com.meteo.app.data.degrees
import com.meteo.app.data.dowLong
import com.meteo.app.data.dowShort
import com.meteo.app.data.hourOf
import com.meteo.app.data.moonPhase
import com.meteo.app.data.nowIndex
import com.meteo.app.data.nowcastText
import com.meteo.app.data.number
import com.meteo.app.data.pollenLevel
import com.meteo.app.data.summaryText
import com.meteo.app.data.uvLabel
import com.meteo.app.data.waveText
import com.meteo.app.data.windShort
import com.meteo.app.data.windText
import com.meteo.app.ui.theme.MeteoColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Date

private val TABS = listOf("📅" to "16 GG", "🏠" to "Oggi", "🕐" to "Ore", "🛰️" to "Radar", "🍃" to "Ambiente")
private const val PAGE_DAYS = 0
private const val PAGE_TODAY = 1
private const val PAGE_HOURS = 2
private const val PAGE_RADAR = 3

@Composable
fun HomeScreen(vm: WeatherViewModel) {
    val state by vm.state.collectAsState()
    val place by vm.defaultPlace.collectAsState()
    val hs by vm.hourStep.collectAsState()
    val bgMode by vm.background.collectAsState()
    val pager = rememberPagerState(pageCount = { TABS.size })
    val scope = rememberCoroutineScope()
    var day by rememberSaveable { mutableStateOf(0) }

    val cur = (state as? WeatherUiState.Success)?.snap?.data?.current
    val colors = if (bgMode == 1 || cur == null) {
        Pair(Color(0xFF0B63B8), Color(0xFF07366A))
    } else {
        pageColors(cur.weatherCode, cur.isDay == 1)
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.first, colors.second)))) {
        if (bgMode == 0) CloudyBackdrop()
        Column(Modifier.fillMaxSize()) {
            HomeHeader(
                place = place?.name ?: "Meteo",
                cur = cur,
                onSettings = { vm.openSettings() },
                onReload = { vm.reload() }
            )
            when (val s = state) {
                is WeatherUiState.Success -> {
                    Ticker(s.snap)
                    // Si cambia scheda scorrendo col dito. Sulla mappa lo scorrimento è bloccato
                    // (il dito serve a muovere la mappa): si cambia scheda dalla barra in basso.
                    HorizontalPager(
                        state = pager,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        userScrollEnabled = pager.currentPage != PAGE_RADAR
                    ) { page ->
                        if (page == PAGE_RADAR) {
                            RadarTab(s.snap)
                        } else {
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)
                            ) {
                                when (page) {
                                    PAGE_DAYS -> DaysTab(s.snap) { picked ->
                                        day = picked
                                        scope.launch { pager.animateScrollToPage(PAGE_HOURS) }
                                    }
                                    PAGE_TODAY -> TodayTab(s.snap, hs) { vm.setHourStep(it) }
                                    PAGE_HOURS -> HourlyTab(s.snap, day, hs, { vm.setHourStep(it) }) { day = it }
                                    else -> EnvTab(s.snap)
                                }
                                Footer(s.snap)
                            }
                        }
                    }
                    BottomBar(TABS, pager.currentPage) { target ->
                        scope.launch { pager.animateScrollToPage(target) }
                    }
                }
                is WeatherUiState.Loading -> CenterBox {
                    Spacer(Modifier.height(80.dp))
                    CircularProgressIndicator(color = Color.White)
                }
                is WeatherUiState.Error -> CenterBox {
                    Spacer(Modifier.height(80.dp))
                    TextAlignCenter(s.message, Color(0xFFEAF2FC))
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { vm.reload() }) { Text("Riprova") }
                }
                is WeatherUiState.Idle -> CenterBox {
                    Spacer(Modifier.height(80.dp))
                    TextAlignCenter("Scegli la località predefinita nelle Impostazioni.", Color(0xFFEAF2FC))
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { vm.openSettings() }) { Text("Apri Impostazioni") }
                }
            }
        }
    }
}

/** Testata: icona e temperatura, località con ricerca, condizione. */
@Composable
private fun HomeHeader(place: String, cur: CurrentWeather?, onSettings: () -> Unit, onReload: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Text(
                "⚙️",
                Modifier.align(Alignment.CenterStart).clickable { onSettings() }.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 22.sp
            )
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                if (cur != null) {
                    WeatherIcon(cur.weatherCode, cur.isDay == 1, 46.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(number(cur.temperature, 1) + "°", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Text(
                "🔄",
                Modifier.align(Alignment.CenterEnd).clickable { onReload() }.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 20.sp
            )
        }
        Row(Modifier.clickable { onSettings() }, verticalAlignment = Alignment.CenterVertically) {
            Text(place, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Text("  🔍", fontSize = 16.sp)
        }
        if (cur != null) {
            Text(condition(cur.weatherCode, cur.isDay == 1).label, fontSize = 13.sp, color = Color(0xFFDCEBFB))
        }
    }
}

/** Striscia con la notizia più utile del momento: avviso, pioggia in arrivo o riepilogo. */
@Composable
private fun Ticker(snap: Snapshot) {
    val w = snap.data
    val alert = forecastAlerts(w, 24).firstOrNull()
    val nc = nowcastText(w.minutely)
    val label = if (alert != null) "AVVISO" else "METEO"
    val text = when {
        alert != null -> "${alert.title}: ${alert.text}"
        nc.isNotEmpty() -> nc
        else -> summaryText(snap.place, w, 0).substringBefore(". ") + "."
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MeteoColors.Card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            Modifier.padding(5.dp).clip(RoundedCornerShape(10.dp))
                .background(if (alert != null) MeteoColors.Warn else MeteoColors.Bright)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(text, Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 12.sp, maxLines = 2, color = Color.White)
    }
}

// ── Riga oraria in verticale (usata da Oggi e da Ore) ───────────────────────

@Composable
private fun HourRow(h: HourlyWeather, i: Int, highlight: Boolean, tMin: Double, tMax: Double) {
    val span = (tMax - tMin).coerceAtLeast(1.0)
    val t = h.temp(i)
    val frac = if (t == null) 0f else ((t - tMin) / span).toFloat()
    val prob = h.prob(i)
    val mm = h.mm(i)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (highlight) MeteoColors.AccentSoft else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            String.format("%02d:00", hourOf(h.time[i])),
            Modifier.width(46.dp),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        WeatherIcon(h.code(i), h.day(i), 32.dp)
        Text(
            degrees(t),
            Modifier.width(40.dp),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            textAlign = TextAlign.End
        )
        LevelBar(frac.coerceAtLeast(0.08f), MeteoColors.Max, Modifier.weight(1f).padding(horizontal = 8.dp), 6)
        Column(Modifier.width(50.dp), horizontalAlignment = Alignment.End) {
            Text(if (prob != null) "$prob%" else "", color = MeteoColors.Rain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (mm != null && mm > 0.0) "${number(mm, 1)} mm" else "",
                color = MeteoColors.Muted,
                fontSize = 10.sp
            )
        }
        Column(Modifier.width(72.dp), horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WindArrow(h.dir(i), 12)
                Spacer(Modifier.width(3.dp))
                Text(h.dir(i)?.let { compass(it) } ?: "", fontSize = 11.sp, color = MeteoColors.Ink)
            }
            Text(windShort(h.wind(i)), fontSize = 11.sp, color = MeteoColors.Muted)
        }
    }
}

@Composable
private fun HourHeader() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
        Text("Ora", Modifier.width(78.dp), color = MeteoColors.Muted, fontSize = 11.sp)
        Text("Temperatura", Modifier.weight(1f), color = MeteoColors.Muted, fontSize = 11.sp)
        Text("Pioggia", Modifier.width(50.dp), color = MeteoColors.Muted, fontSize = 11.sp, textAlign = TextAlign.End)
        Text("km/h · m/s", Modifier.width(72.dp), color = MeteoColors.Muted, fontSize = 11.sp, textAlign = TextAlign.End)
    }
}

// ── Scheda 16 GG ─────────────────────────────────────────────────────────────

@Composable
fun DaysTab(snap: Snapshot, onPick: (Int) -> Unit) {
    val d = snap.data.daily
    val gMin = d.tempMin.filterNotNull().minOrNull() ?: 0.0
    val gMax = d.tempMax.filterNotNull().maxOrNull() ?: 0.0
    val hot = d.tempMax.indices.maxByOrNull { d.max(it) ?: -99.0 } ?: 0
    val cold = d.tempMin.indices.minByOrNull { d.min(it) ?: 99.0 } ?: 0
    val rain = d.precipSum?.sumOf { it ?: 0.0 } ?: 0.0
    val wet = d.precipSum?.count { (it ?: 0.0) >= 1.0 } ?: 0

    Panel("Previsioni a ${d.time.size} giorni") {
        for (i in d.time.indices) {
            val dc = condition(d.code(i))
            val prob = d.prob(i) ?: 0
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(i) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.width(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$prob%", fontSize = 10.sp, color = MeteoColors.Rain, maxLines = 1, softWrap = false)
                    LevelBar(prob / 100f, MeteoColors.Accent, Modifier.width(24.dp), 3)
                }
                WeatherIcon(d.code(i), true, 34.dp)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (i == 0) "Oggi" else "${dowLong(d.time[i])} ${d.time[i].substring(8, 10).trimStart('0')}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(dc.label, color = MeteoColors.Muted, fontSize = 11.sp, maxLines = 1)
                }
                Text(degrees(d.min(i)), color = MeteoColors.Min, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(5.dp))
                Text(degrees(d.max(i)), color = MeteoColors.Max, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(5.dp))
                Column(Modifier.width(66.dp), horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WindArrow(d.dir(i), 12)
                        Spacer(Modifier.width(3.dp))
                        Text("${number(d.wind(i))}/${number(d.gust(i))}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "${d.dir(i)?.let { compass(it) } ?: ""} · ${number((d.wind(i) ?: 0.0) / 3.6, 1)} m/s",
                        color = MeteoColors.Muted,
                        fontSize = 10.sp
                    )
                }
            }
            if (i < d.time.size - 1) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(MeteoColors.Line))
            }
        }
        Text(
            "Vento in km/h: medio/raffica, poi direzione e m/s. Tocca un giorno per le ore.",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            color = MeteoColors.Muted,
            fontSize = 11.sp
        )
    }

    Panel("Meteogramma · temperature (°C)") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
            for (i in d.time.indices) {
                val mx = d.max(i)
                val mn = d.min(i)
                val span = (gMax - gMin).coerceAtLeast(1.0)
                val top = if (mx == null) 0f else ((gMax - mx) / span).toFloat().coerceIn(0f, 0.95f)
                val bot = if (mn == null) 0f else ((mn - gMin) / span).toFloat().coerceIn(0f, 0.95f)
                val mid = (1f - top - bot).coerceAtLeast(0.05f)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(number(mx), fontSize = 9.sp, color = Color.White, maxLines = 1)
                    Column(Modifier.height(90.dp).width(8.dp)) {
                        if (top > 0f) Spacer(Modifier.weight(top))
                        Box(
                            Modifier
                                .weight(mid)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFFB347), Color(0xFFFF6B35))))
                        )
                        if (bot > 0f) Spacer(Modifier.weight(bot))
                    }
                    Text(number(mn), fontSize = 9.sp, color = MeteoColors.Muted, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        d.time[i].substring(8, 10).trimStart('0'),
                        Modifier.clip(RoundedCornerShape(8.dp)).background(if (i == 0) MeteoColors.Bright else Color(0x33FFFFFF))
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                        fontSize = 8.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }

    Panel("In sintesi") {
        TileGrid(
            listOf(
                Triple("Giorno più caldo", degrees(d.max(hot)), "${dowShort(d.time[hot])} ${dayDate(d.time[hot])}"),
                Triple("Giorno più freddo", degrees(d.min(cold)), "${dowShort(d.time[cold])} ${dayDate(d.time[cold])}"),
                Triple("Pioggia totale", "${number(rain, 0)} mm", "$wet giorni con pioggia"),
                Triple("Vento massimo", "${number(d.windMax?.filterNotNull()?.maxOrNull())} km/h", "${number((d.windMax?.filterNotNull()?.maxOrNull() ?: 0.0) / 3.6, 1)} m/s")
            )
        )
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
    val colors = heroColors(c.weatherCode, c.isDay == 1)
    val heroShape = RoundedCornerShape(26.dp)

    // Intestazione: lo sfondo cambia con il tempo e con giorno/notte
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(6.dp, heroShape)
            .clip(heroShape)
            .border(1.dp, Color(0x66FFFFFF), heroShape)
            .background(Brush.verticalGradient(listOf(colors.first, colors.second)))
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(degrees(c.temperature), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Medium)
                    Text(cond.label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Percepita ${degrees(c.feelsLike)}", color = Color(0xFFDCEBFB), fontSize = 13.sp)
                }
                FloatingIcon(c.weatherCode, c.isDay == 1, 116.dp)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPill("▲ ${degrees(d.max(0))}", Color(0xFFFFD08A))
                HeroPill("▼ ${degrees(d.min(0))}", Color(0xFFBFE3FF))
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x40FFFFFF)))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HeroFact("💧", "${c.humidity}%", "umidità")
                HeroFact("🌧", "${d.prob(0) ?: 0}%", "pioggia")
                HeroFact("💨", "${number(c.windSpeed)}", "km/h")
                HeroFact("☁️", "${c.cloudCover ?: 0}%", "nuvole")
            }
        }
    }

    // Avvisi ricavati dalle previsioni e collegamento alle allerte ufficiali
    val warns = forecastAlerts(w, 24)
    if (warns.isNotEmpty()) {
        Panel("Avvisi nelle prossime 24 ore") {
            for (a in warns) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 5.dp).width(10.dp).height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(if (a.level >= 3) MeteoColors.Bad else if (a.level == 2) MeteoColors.Warn else MeteoColors.Min)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(a.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(a.text, color = MeteoColors.Muted, fontSize = 13.sp)
                    }
                }
            }
            Text(
                "Avvisi calcolati dalle previsioni, non allerte ufficiali.",
                Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                color = MeteoColors.Muted,
                fontSize = 11.sp
            )
        }
    }
    val uriH = LocalUriHandler.current
    Panel("Allerte ufficiali") {
        Text(
            "Le allerte di Protezione Civile hanno valore ufficiale. L'app non le legge ancora: consulta la mappa del bollettino di criticità.",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Button(
            onClick = {
                try {
                    uriH.openUri("https://mappe.protezionecivile.gov.it/it/mappe-rischi/bollettino-di-criticita/")
                } catch (e: Exception) {
                }
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
        ) { Text("Apri il bollettino ufficiale") }
    }

    // Pioggia nei prossimi minuti (dato a 15 minuti)
    val mc = w.minutely
    val mcP = mc?.precipitation
    if (mc != null && mcP != null && mcP.isNotEmpty()) {
        Panel("Pioggia nei prossimi minuti") {
            Text(
                nowcastText(mc),
                Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                color = MeteoColors.Ink,
                fontSize = 14.sp
            )
            val peak = (mcP.maxOf { it ?: 0.0 }).coerceAtLeast(1.0)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (k in mcP.indices) {
                    val v = mcP[k] ?: 0.0
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(44.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height((6 + 38 * (v / peak)).dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (v >= 0.1) MeteoColors.Rain else MeteoColors.Line)
                            )
                        }
                        Text(
                            if (k % 2 == 0) (mc.time?.getOrNull(k)?.let { clock(it) } ?: "") else "",
                            color = MeteoColors.Muted,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    Panel("Previsioni di oggi") {
        Text(
            summaryText(snap.place, w, 0),
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            color = MeteoColors.Ink,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }

    Panel("Oggi per fasce orarie") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
            for (s in SLOTS) {
                val ci = s.center
                val prob = (s.from..s.to).mapNotNull { h.prob(it) }.maxOrNull()
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(s.range, color = MeteoColors.Muted, fontSize = 10.sp)
                    WeatherIcon(h.code(ci), h.day(ci), 40.dp)
                    Text(degrees(h.temp(ci)), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (prob != null) "$prob%" else "", color = MeteoColors.Rain, fontSize = 12.sp)
                }
            }
        }
    }

    Panel("Prossime ore") {
        StepChips(hs, onStep)
        val idxs = (1..24).filter { it % hs == 0 }.map { nowIdx + it }
            .filter { it < h.time.size }.take(if (hs == 3) 8 else 12)
        val temps = idxs.mapNotNull { h.temp(it) }
        val tMin = temps.minOrNull() ?: 0.0
        val tMax = temps.maxOrNull() ?: 0.0
        HourHeader()
        for (i in idxs) HourRow(h, i, false, tMin, tMax)
        Text(
            "Tutto il dettaglio nella scheda Ore.",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            color = MeteoColors.Muted,
            fontSize = 11.sp
        )
    }

    Panel("Condizioni attuali") {
        val kmh = c.windSpeed
        val gust = c.gusts
        TileGrid(
            listOf(
                Triple("Umidità", "${c.humidity}%", "punto di rugiada ${degrees(c.dewPoint)}"),
                Triple("Pressione", c.pressure?.let { "${number(it)} hPa" } ?: "--", ""),
                Triple("Vento ${compass(c.windDirection)}", "${number(kmh)} km/h", "${number(kmh / 3.6, 1)} m/s"),
                Triple("Raffiche", "${number(gust)} km/h", "${number(if (gust == null) null else gust / 3.6, 1)} m/s"),
                Triple("Nuvolosità", c.cloudCover?.let { "$it%" } ?: "--", ""),
                Triple("Visibilità", c.visibility?.let { "${number(it / 1000.0, 1)} km" } ?: "--", ""),
                Triple("Precipitazioni", c.precipitation?.let { "${number(it, 1)} mm" } ?: "--", "ora"),
                Triple("Indice UV", number(d.uv(0), 1), uvLabel(d.uv(0))),
                Triple("Zero termico", h.zero(nowIdx)?.let { "${number(it)} m" } ?: "--", "")
            )
        )
    }

    Panel("Sole e luna") {
        val rise = d.rise(0)
        val set = d.set(0)
        val moon = moonPhase(LocalDate.parse(d.time[0]))
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("🌅 ${clock(rise)}", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${clock(set)} 🌇", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MeteoColors.Line)) {
                Box(
                    Modifier
                        .fillMaxWidth(sunFraction(c.time, rise, set))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(Brush.horizontalGradient(listOf(MeteoColors.Accent, MeteoColors.Max)))
                )
            }
        }
        StatRow("Ore di luce", daylight(rise, set))
        StatRow("Ore di sole previste", d.sunHours(0)?.let { "${number(it, 1)} h" } ?: "--")
        StatRow("Luna", "${moon.emoji} ${moon.name} · ${moon.illumination}%")
    }
}

@Composable
private fun HeroPill(text: String, color: Color) {
    Text(
        text,
        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 5.dp),
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun HeroFact(icon: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$icon $value", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = Color(0xFFDCEBFB), fontSize = 11.sp)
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

// ── Scheda ORE ───────────────────────────────────────────────────────────────

@Composable
fun HourlyTab(snap: Snapshot, day: Int, hs: Int, onStep: (Int) -> Unit, onDay: (Int) -> Unit) {
    val w = snap.data
    val d = w.daily
    val h = w.hourly
    val dayIdx = day.coerceIn(0, d.time.size - 1)
    val nowIdx = w.nowIndex()
    val shape = RoundedCornerShape(18.dp)

    // Selettore del giorno con frecce (niente scorrimento orizzontale)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .background(MeteoColors.Card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "‹",
            Modifier.clickable { if (dayIdx > 0) onDay(dayIdx - 1) }.padding(horizontal = 22.dp, vertical = 6.dp),
            color = if (dayIdx > 0) MeteoColors.Bright else MeteoColors.Line,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${dowLong(d.time[dayIdx])} ${dayDate(d.time[dayIdx])}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("giorno ${dayIdx + 1} di ${d.time.size}", color = MeteoColors.Muted, fontSize = 11.sp)
        }
        Text(
            "›",
            Modifier.clickable { if (dayIdx < d.time.size - 1) onDay(dayIdx + 1) }.padding(horizontal = 22.dp, vertical = 6.dp),
            color = if (dayIdx < d.time.size - 1) MeteoColors.Bright else MeteoColors.Line,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Panel("Riepilogo") {
        Text(
            summaryText(snap.place, w, dayIdx),
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }

    val dayIdxs = (0 until 24).map { dayIdx * 24 + it }.filter { it < h.time.size }
    Panel("Temperature della giornata") {
        TempCurve(
            temps = dayIdxs.map { h.temp(it) },
            labels = listOf("00", "06", "12", "18", "23")
        )
    }

    Panel("Dati del giorno") {
        TileGrid(
            listOf(
                Triple("Massima", degrees(d.max(dayIdx)), ""),
                Triple("Minima", degrees(d.min(dayIdx)), ""),
                Triple("Precipitazioni", "${number(d.mm(dayIdx), 1)} mm", "probabilità ${d.prob(dayIdx) ?: 0}%"),
                Triple("Neve", "${number(d.snow(dayIdx), 1)} cm", ""),
                Triple("Vento massimo", "${number(d.wind(dayIdx))} km/h", "${number((d.wind(dayIdx) ?: 0.0) / 3.6, 1)} m/s ${d.dir(dayIdx)?.let { compass(it) } ?: ""}"),
                Triple("Raffiche", "${number(d.gust(dayIdx))} km/h", "${number((d.gust(dayIdx) ?: 0.0) / 3.6, 1)} m/s"),
                Triple("Indice UV", number(d.uv(dayIdx), 1), uvLabel(d.uv(dayIdx))),
                Triple("Alba · tramonto", clock(d.rise(dayIdx)), clock(d.set(dayIdx)))
            )
        )
    }

    Panel("Ora per ora") {
        StepChips(hs, onStep)
        val temps = dayIdxs.mapNotNull { h.temp(it) }
        val tMin = temps.minOrNull() ?: 0.0
        val tMax = temps.maxOrNull() ?: 0.0
        HourHeader()
        for (hr in 0 until 24 step hs) {
            val i = dayIdx * 24 + hr
            if (i >= h.time.size) break
            HourRow(h, i, i == nowIdx, tMin, tMax)
        }
    }
}

// ── Scheda RADAR ─────────────────────────────────────────────────────────────

/** Livelli della scheda Radar: "live" è il radar con animazione (mappa propria), gli altri sono mappe Windy. */
private val OVERLAYS = listOf(
    "live" to "Radar live",
    "radar" to "Radar + fulmini",
    "rain" to "Pioggia",
    "wind" to "Vento",
    "gust" to "Raffiche",
    "temp" to "Temperatura",
    "clouds" to "Nuvole",
    "snowcover" to "Neve al suolo",
    "waves" to "Onde",
    "sst" to "Temp. mare",
    "currents" to "Correnti"
)

private val MODELS = listOf("ecmwf" to "ECMWF", "icon" to "ICON", "gfs" to "GFS")
private val LEVELS = listOf("surface" to "Suolo", "850h" to "1500 m", "700h" to "3000 m", "500h" to "5500 m")

private fun windyUrl(lat: Double, lon: Double, overlay: String, model: String, level: String, isobars: Boolean): String =
    "https://embed.windy.com/embed2.html?lat=$lat&lon=$lon&detailLat=$lat&detailLon=$lon" +
        "&zoom=7&level=$level&overlay=$overlay&product=$model&menu=true&message=true&marker=true&calendar=now" +
        "&pressure=${if (isobars) "true" else ""}&type=map&location=coordinates&detail=&metricWind=km%2Fh&metricTemp=%C2%B0C&radarRange=-1"

@Composable
fun RadarTab(snap: Snapshot) {
    var overlay by rememberSaveable { mutableStateOf("live") }
    var model by rememberSaveable { mutableStateOf("ecmwf") }
    var level by rememberSaveable { mutableStateOf("surface") }
    var isobars by rememberSaveable { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val lat = snap.place.lat
    val lon = snap.place.lon
    val live = overlay == "live"
    val levelOk = overlay == "wind" || overlay == "temp"
    val modelOk = !live && overlay != "radar" && overlay != "waves" && overlay != "sst" && overlay != "currents"

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) {
            for (o in OVERLAYS) Chip(o.second, overlay == o.first) { overlay = o.first }
        }
        if (!live) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                Chip("Isobare", isobars) { isobars = !isobars }
                if (modelOk) for (m in MODELS) Chip(m.second, model == m.first) { model = m.first }
                if (levelOk) for (l in LEVELS) Chip(l.second, level == l.first) { level = l.first }
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF1B2838))
        ) {
            if (live) {
                RadarMap(lat, lon, Modifier.fillMaxSize())
            } else {
                MapView(
                    windyUrl(lat, lon, overlay, if (modelOk) model else "ecmwf", if (levelOk) level else "surface", isobars),
                    Modifier.fillMaxSize()
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val ov = if (live) "radar" else overlay
                    try {
                        uri.openUri("https://www.windy.com/$lat/$lon?$ov,$lat,$lon,7")
                    } catch (e: Exception) {
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Windy a schermo intero", fontSize = 12.sp, maxLines = 1) }
            Button(
                onClick = {
                    try {
                        uri.openUri("https://www.rainviewer.com/map.html?loc=$lat,$lon,7")
                    } catch (e: Exception) {
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("RainViewer", fontSize = 12.sp, maxLines = 1) }
        }
        Text(
            if (live) "Radar delle ultime ore (RainViewer): trascina la mappa, usa + e − per lo zoom. Per cambiare scheda tocca la barra in basso."
            else "Mappe Windy (se restano grigie usa «Radar live»). Il dito muove la mappa; con la barra in basso cambi scheda.",
            Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            color = Color(0xFFEAF2FC),
            fontSize = 11.sp
        )
    }
}

// ── Scheda AMBIENTE ──────────────────────────────────────────────────────────

private fun aqiColor(aqi: Double?): Color = when {
    aqi == null -> MeteoColors.Muted
    aqi <= 40 -> MeteoColors.Good
    aqi <= 60 -> MeteoColors.Warn
    else -> MeteoColors.Bad
}

@Composable
fun EnvTab(snap: Snapshot) {
    val air = snap.air
    val d = snap.data.daily

    Panel("Qualità dell'aria") {
        if (air == null || air.aqi == null) {
            Text("Dato non disponibile per questa località.", Modifier.padding(14.dp), color = MeteoColors.Muted, fontSize = 13.sp)
        } else {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(number(air.aqi), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = aqiColor(air.aqi))
                    Spacer(Modifier.width(10.dp))
                    Text(aqiLabel(air.aqi), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                }
                LevelBar((air.aqi / 100.0).toFloat(), aqiColor(air.aqi), Modifier.fillMaxWidth(), 10)
                Text(
                    "Indice europeo EAQI: 0 ottima, 100 e oltre pessima",
                    color = MeteoColors.Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            TileGrid(
                listOf(
                    Triple("PM10", air.pm10?.let { "${number(it, 1)} µg/m³" } ?: "--", ""),
                    Triple("PM2,5", air.pm25?.let { "${number(it, 1)} µg/m³" } ?: "--", ""),
                    Triple("Ozono", air.ozone?.let { "${number(it)} µg/m³" } ?: "--", ""),
                    Triple("Biossido di azoto", air.no2?.let { "${number(it, 1)} µg/m³" } ?: "--", "")
                )
            )
        }
    }

    val pollens: List<Pair<String, Double?>> = if (air == null) emptyList() else listOf(
        "Graminacee" to air.grass,
        "Betulla" to air.birch,
        "Ontano" to air.alder,
        "Olivo" to air.olive,
        "Artemisia" to air.mugwort,
        "Ambrosia" to air.ragweed
    ).filter { it.second != null }
    if (pollens.isNotEmpty()) {
        Panel("Pollini") {
            for ((name, value) in pollens) {
                val lv = pollenLevel(value)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, Modifier.width(92.dp), fontSize = 14.sp)
                    LevelBar(
                        lv.second,
                        when {
                            lv.second <= 0.25f -> MeteoColors.Good
                            lv.second <= 0.5f -> MeteoColors.Warn
                            else -> MeteoColors.Bad
                        },
                        Modifier.weight(1f)
                    )
                    Text(
                        "${lv.first} · ${number(value, 0)}",
                        Modifier.width(110.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End
                    )
                }
            }
            Text(
                "Grani per metro cubo, stima del modello europeo CAMS (solo Europa). Livelli indicativi.",
                Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                color = MeteoColors.Muted,
                fontSize = 11.sp
            )
        }
    }

    Panel("Raggi UV di oggi") {
        val uv = d.uv(0)
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(number(uv, 1), fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Text(uvLabel(uv), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            }
            LevelBar(((uv ?: 0.0) / 11.0).toFloat(), if ((uv ?: 0.0) < 3) MeteoColors.Good else if ((uv ?: 0.0) < 8) MeteoColors.Warn else MeteoColors.Bad, Modifier.fillMaxWidth(), 10)
            Text(
                if ((uv ?: 0.0) < 3) "Nessuna protezione particolare." else "Usa protezione solare nelle ore centrali.",
                color = MeteoColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }

    val sea = snap.marine
    if (sea != null) {
        Panel("Mare") {
            TileGrid(
                listOf(
                    Triple("Altezza onde", waveText(sea), sea.waveDir?.let { "da ${compass(it)}" } ?: ""),
                    Triple("Periodo onde", sea.wavePeriod?.let { "${number(it, 1)} s" } ?: "--", ""),
                    Triple("Temperatura del mare", degrees(sea.seaTemp), "")
                )
            )
        }
    }
}

@Composable
private fun Footer(snap: Snapshot) {
    val time = SimpleDateFormat("HH:mm", java.util.Locale("it", "IT")).format(Date(snap.timestamp))
    Text(
        "Aggiornato alle $time\nDati meteo: Open-Meteo.com (CC BY 4.0) · Aria e pollini: CAMS / Copernicus\nMappe: Windy e RainViewer · App open source",
        Modifier.fillMaxWidth().padding(16.dp),
        color = Color(0xFFEAF2FC),
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        lineHeight = 16.sp
    )
}
