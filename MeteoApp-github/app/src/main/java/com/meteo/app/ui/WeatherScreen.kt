package com.meteo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.data.GeoResult
import com.meteo.app.data.Place
import com.meteo.app.data.WeatherResponse
import com.meteo.app.data.WeatherUiState
import com.meteo.app.data.compass
import com.meteo.app.data.condition
import com.meteo.app.data.dayDate
import com.meteo.app.data.dayTop
import com.meteo.app.data.hourOf
import com.meteo.app.ui.theme.MeteoColors
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK = listOf(
    Place("Roma", "Lazio, Italia", 41.9028, 12.4964),
    Place("Milano", "Lombardia, Italia", 45.4642, 9.19),
    Place("Napoli", "Campania, Italia", 40.8518, 14.2681),
    Place("Torino", "Piemonte, Italia", 45.0703, 7.6869),
    Place("Firenze", "Toscana, Italia", 43.7696, 11.2558),
    Place("Bologna", "Emilia-Romagna, Italia", 44.4949, 11.3426),
    Place("Palermo", "Sicilia, Italia", 38.1157, 13.3615)
)

private val SLOTS = listOf("Notte", "Mattina", "Pomeriggio", "Sera")

@Composable
fun WeatherScreen(vm: WeatherViewModel) {
    val state by vm.uiState.collectAsState()
    val suggestions by vm.suggestions.collectAsState()
    val searching by vm.searching.collectAsState()
    var query by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current

    fun pick(p: Place) {
        query = ""
        focus.clearFocus()
        vm.loadPlace(p)
    }

    Column(Modifier.fillMaxSize().background(MeteoColors.Background)) {
        Header(
            query = query,
            searching = searching,
            onQuery = { query = it; vm.onQueryChanged(it) },
            onClear = { query = ""; vm.onQueryChanged("") },
            onSubmit = { suggestions.firstOrNull()?.let { pick(it.toPlace()) } },
            onQuick = { pick(it) }
        )
        if (suggestions.isNotEmpty()) {
            SuggestionList(suggestions) { pick(it.toPlace()) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val s = state) {
                is WeatherUiState.Idle ->
                    Message("Che tempo fa?", "Cerca una città o scegline una tra quelle in alto.", null) {}
                is WeatherUiState.Loading ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MeteoColors.Blue)
                    }
                is WeatherUiState.Error ->
                    Message("Meteo non disponibile", s.message, "Riprova") { vm.retry() }
                is WeatherUiState.Success -> Forecast(s)
            }
        }
    }
}

// ── Intestazione con ricerca e città rapide ──────────────────────────────────

@Composable
private fun Header(
    query: String,
    searching: Boolean,
    onQuery: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onQuick: (Place) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().background(MeteoColors.Blue).padding(top = 10.dp, bottom = 12.dp)
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Meteo", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(10.dp))
            Text("Previsioni", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
        }
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = { Text("Cerca una città") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Clear, contentDescription = "Cancella")
                    }
                } else if (searching) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = MeteoColors.Ink,
                unfocusedTextColor = MeteoColors.Ink,
                cursorColor = MeteoColors.Blue
            )
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QUICK) { p ->
                Text(
                    p.name,
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable { onQuick(p) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun SuggestionList(results: List<GeoResult>, onPick: (GeoResult) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column {
            results.forEachIndexed { i, r ->
                Text(
                    r.label(),
                    color = MeteoColors.Ink,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(r) }
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                )
                if (i < results.lastIndex) HorizontalDivider(color = MeteoColors.Line)
            }
        }
    }
}

@Composable
private fun Message(title: String, text: String, button: String?, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MeteoColors.Ink)
        Spacer(Modifier.height(8.dp))
        Text(text, color = MeteoColors.InkSoft, textAlign = TextAlign.Center)
        if (button != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = MeteoColors.Blue)
            ) { Text(button) }
        }
    }
}

// ── Previsioni ───────────────────────────────────────────────────────────────

@Composable
private fun Forecast(s: WeatherUiState.Success) {
    val w = s.data
    var day by remember(s) { mutableIntStateOf(0) }
    var slot by remember(s) { mutableIntStateOf(hourOf(w.current.time) / 6) }

    val date = w.daily.time[day]
    val hours = w.hourly.time.indices.filter { w.hourly.time[it].startsWith(date) }
    val slotHours = hours.filter { hourOf(w.hourly.time[it]) / 6 == slot }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                "Meteo ${s.place.name}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MeteoColors.Ink
            )
            Text(
                listOf(s.place.sub, "aggiornato alle ${w.current.time.substring(11, 16)}")
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                fontSize = 13.sp,
                color = MeteoColors.InkSoft
            )
        }

        CurrentCard(w)

        Spacer(Modifier.height(18.dp))
        SectionTitle("Previsioni")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(w.daily.time) { i, d ->
                DayTab(
                    top = dayTop(d, i),
                    date = dayDate(d),
                    emoji = condition(w.daily.weatherCode[i]).emoji,
                    max = w.daily.tempMax[i].roundToInt(),
                    min = w.daily.tempMin[i].roundToInt(),
                    selected = i == day,
                    onClick = { day = i }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SlotTabs(selected = slot, onSelect = { slot = it })
        if (slotHours.isNotEmpty()) SlotSummary(w, slotHours)

        Spacer(Modifier.height(14.dp))
        HourTable(w, hours, slot)

        Spacer(Modifier.height(14.dp))
        DayDetails(w, day)

        Spacer(Modifier.height(16.dp))
        Text(
            "Dati meteo: Open-Meteo.com (CC BY 4.0) · App open source",
            fontSize = 12.sp,
            color = MeteoColors.InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = MeteoColors.Blue,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun CurrentCard(w: WeatherResponse) {
    val c = w.current
    val cond = condition(c.weatherCode, c.isDay == 1)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MeteoColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(cond.emoji, fontSize = 56.sp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "${c.temperature.roundToInt()}°",
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Light,
                        color = MeteoColors.Ink
                    )
                    Text(cond.label, fontSize = 16.sp, color = MeteoColors.InkSoft)
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MeteoColors.Line)
            Spacer(Modifier.height(12.dp))
            Row {
                Fact("Percepita", "${c.feelsLike.roundToInt()}°", Modifier.weight(1f))
                Fact("Vento", "${c.windSpeed.roundToInt()} km/h ${compass(c.windDirection)}", Modifier.weight(1.3f))
                Fact("Umidità", "${c.humidity}%", Modifier.weight(1f))
                Fact("Pressione", c.pressure?.let { "${it.roundToInt()} hPa" } ?: "–", Modifier.weight(1.1f))
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = MeteoColors.InkSoft)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MeteoColors.Ink)
    }
}

@Composable
private fun DayTab(
    top: String,
    date: String,
    emoji: String,
    max: Int,
    min: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MeteoColors.Blue else Color.White
    val fg = if (selected) Color.White else MeteoColors.Ink
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) MeteoColors.Blue else MeteoColors.Line, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(top, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(date, color = fg.copy(alpha = 0.8f), fontSize = 12.sp)
        Text(emoji, fontSize = 26.sp)
        Text("$max° / $min°", color = fg, fontSize = 13.sp)
    }
}

@Composable
private fun SlotTabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color.White)) {
        SLOTS.forEachIndexed { i, name ->
            val on = i == selected
            Column(
                Modifier.weight(1f).clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    name,
                    color = if (on) MeteoColors.Blue else MeteoColors.InkSoft,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Box(
                    Modifier.fillMaxWidth().height(3.dp)
                        .background(if (on) MeteoColors.Blue else Color.Transparent)
                )
            }
        }
    }
    HorizontalDivider(color = MeteoColors.Line)
}

@Composable
private fun SlotSummary(w: WeatherResponse, slotHours: List<Int>) {
    val h = w.hourly
    val rep = slotHours[minOf(3, slotHours.lastIndex)]
    val cond = condition(h.weatherCode[rep], h.isDay[rep] == 1)
    val prob = slotHours.maxOf { h.precipProb[it] ?: 0 }
    val wind = slotHours.maxOf { h.windSpeed[it] }.roundToInt()
    Row(
        Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(cond.emoji, fontSize = 40.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(cond.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MeteoColors.Ink)
            Text(
                "Pioggia fino al $prob% · vento fino a $wind km/h",
                fontSize = 13.sp,
                color = MeteoColors.InkSoft
            )
        }
        Text(
            "${h.temperature[rep].roundToInt()}°",
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            color = MeteoColors.Ink
        )
    }
}

@Composable
private fun HourTable(w: WeatherResponse, hours: List<Int>, slot: Int) {
    val h = w.hourly
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MeteoColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFFF6F8FB))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Cell("Ora", 0.9f, color = MeteoColors.InkSoft, size = 12)
                Cell("Meteo", 0.9f, color = MeteoColors.InkSoft, size = 12)
                Cell("Temp.", 0.9f, color = MeteoColors.InkSoft, size = 12)
                Cell("Pioggia", 1f, color = MeteoColors.InkSoft, size = 12)
                Cell("Vento", 1.2f, color = MeteoColors.InkSoft, size = 12)
            }
            hours.forEach { i ->
                val hr = hourOf(h.time[i])
                val c = condition(h.weatherCode[i], h.isDay[i] == 1)
                val p = h.precipProb[i] ?: 0
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (hr / 6 == slot) MeteoColors.BlueSoft else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cell("%02d:00".format(hr), 0.9f, bold = true)
                    Cell(c.emoji, 0.9f, size = 20)
                    Cell("${h.temperature[i].roundToInt()}°", 0.9f, bold = true)
                    Cell(
                        if (p >= 10) "$p%" else "–",
                        1f,
                        color = if (p >= 40) MeteoColors.Rain else MeteoColors.InkSoft
                    )
                    Cell("${h.windSpeed[i].roundToInt()} km/h", 1.2f)
                }
            }
        }
    }
}

@Composable
private fun RowScope.Cell(
    text: String,
    weight: Float,
    bold: Boolean = false,
    color: Color = MeteoColors.Ink,
    size: Int = 14
) {
    Text(
        text,
        modifier = Modifier.weight(weight),
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
    )
}

@Composable
private fun DayDetails(w: WeatherResponse, day: Int) {
    val d = w.daily
    val rain = String.format(Locale.ITALY, "%.1f", d.precipSum[day] ?: 0.0)
    val uv = d.uvMax[day]?.roundToInt()?.toString() ?: "–"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MeteoColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(16.dp)) {
            Fact("Pioggia", "$rain mm", Modifier.weight(1f))
            Fact("UV max", uv, Modifier.weight(1f))
            Fact("Alba", d.sunrise[day].substring(11, 16), Modifier.weight(1f))
            Fact("Tramonto", d.sunset[day].substring(11, 16), Modifier.weight(1f))
        }
    }
}
