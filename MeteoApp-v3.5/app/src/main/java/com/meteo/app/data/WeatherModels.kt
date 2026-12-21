package com.meteo.app.data

import com.google.gson.annotations.SerializedName
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ── Luogo ────────────────────────────────────────────────────────────────────

data class Place(val name: String, val sub: String, val lat: Double, val lon: Double)

// ── Open-Meteo Geocoding (ricerca città) ─────────────────────────────────────

data class GeoResponse(val results: List<GeoResult>?)

data class GeoResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String?,
    val admin1: String?
) {
    fun toPlace() = Place(name, listOfNotNull(admin1, country).joinToString(", "), latitude, longitude)
    fun label(): String = listOfNotNull(name, admin1, country).joinToString(", ")
}

// ── Open-Meteo Forecast ──────────────────────────────────────────────────────

data class WeatherResponse(
    val current: CurrentWeather,
    val hourly: HourlyWeather,
    val daily: DailyWeather,
    @SerializedName("minutely_15") val minutely: Minutely15?
)

/** Precipitazioni a passi di 15 minuti (breve termine). */
data class Minutely15(
    val time: List<String>?,
    val precipitation: List<Double?>?
)

data class CurrentWeather(
    val time: String,
    @SerializedName("temperature_2m") val temperature: Double,
    @SerializedName("relative_humidity_2m") val humidity: Int,
    @SerializedName("apparent_temperature") val feelsLike: Double,
    @SerializedName("is_day") val isDay: Int,
    @SerializedName("weather_code") val weatherCode: Int,
    @SerializedName("wind_speed_10m") val windSpeed: Double,
    @SerializedName("wind_direction_10m") val windDirection: Double,
    @SerializedName("pressure_msl") val pressure: Double?,
    @SerializedName("wind_gusts_10m") val gusts: Double?,
    @SerializedName("cloud_cover") val cloudCover: Int?,
    val precipitation: Double?,
    @SerializedName("dew_point_2m") val dewPoint: Double?,
    val visibility: Double?
)

data class HourlyWeather(
    val time: List<String>,
    @SerializedName("temperature_2m") val temperature: List<Double?>,
    @SerializedName("weather_code") val weatherCode: List<Int?>,
    @SerializedName("precipitation_probability") val precipProb: List<Int?>?,
    val precipitation: List<Double?>?,
    @SerializedName("wind_speed_10m") val windSpeed: List<Double?>,
    @SerializedName("wind_direction_10m") val windDir: List<Double?>?,
    @SerializedName("is_day") val isDay: List<Int?>,
    @SerializedName("freezing_level_height") val freezingLevel: List<Double?>?
) {
    fun temp(i: Int): Double? = temperature.getOrNull(i)
    fun code(i: Int): Int = weatherCode.getOrNull(i) ?: 0
    fun prob(i: Int): Int? = precipProb?.getOrNull(i)
    fun mm(i: Int): Double? = precipitation?.getOrNull(i)
    fun wind(i: Int): Double? = windSpeed.getOrNull(i)
    fun dir(i: Int): Double? = windDir?.getOrNull(i)
    fun day(i: Int): Boolean = (isDay.getOrNull(i) ?: 1) == 1
    fun zero(i: Int): Double? = freezingLevel?.getOrNull(i)
}

data class DailyWeather(
    val time: List<String>,
    @SerializedName("weather_code") val weatherCode: List<Int?>,
    @SerializedName("temperature_2m_max") val tempMax: List<Double?>,
    @SerializedName("temperature_2m_min") val tempMin: List<Double?>,
    @SerializedName("precipitation_sum") val precipSum: List<Double?>?,
    @SerializedName("precipitation_probability_max") val precipProbMax: List<Int?>?,
    @SerializedName("snowfall_sum") val snowSum: List<Double?>?,
    @SerializedName("uv_index_max") val uvMax: List<Double?>?,
    val sunrise: List<String?>?,
    val sunset: List<String?>?,
    @SerializedName("wind_speed_10m_max") val windMax: List<Double?>?,
    @SerializedName("wind_gusts_10m_max") val gustMax: List<Double?>?,
    @SerializedName("wind_direction_10m_dominant") val windDirDom: List<Double?>?,
    @SerializedName("sunshine_duration") val sunshine: List<Double?>?
) {
    fun code(i: Int): Int = weatherCode.getOrNull(i) ?: 0
    fun max(i: Int): Double? = tempMax.getOrNull(i)
    fun min(i: Int): Double? = tempMin.getOrNull(i)
    fun mm(i: Int): Double? = precipSum?.getOrNull(i)
    fun prob(i: Int): Int? = precipProbMax?.getOrNull(i)
    fun snow(i: Int): Double? = snowSum?.getOrNull(i)
    fun uv(i: Int): Double? = uvMax?.getOrNull(i)
    fun rise(i: Int): String? = sunrise?.getOrNull(i)
    fun set(i: Int): String? = sunset?.getOrNull(i)
    fun wind(i: Int): Double? = windMax?.getOrNull(i)
    fun gust(i: Int): Double? = gustMax?.getOrNull(i)
    fun dir(i: Int): Double? = windDirDom?.getOrNull(i)
    fun sunHours(i: Int): Double? = sunshine?.getOrNull(i)?.let { it / 3600.0 }
}

/** Indice dell'ora corrente dentro hourly.time. */
fun WeatherResponse.nowIndex(): Int =
    hourly.time.indexOf(current.time.substring(0, 13) + ":00").coerceAtLeast(0)

// ── Qualità dell'aria (Open-Meteo Air Quality, dati CAMS/Copernicus) ─────────

data class AirResponse(val current: AirCurrent?)

data class AirCurrent(
    @SerializedName("european_aqi") val aqi: Double?,
    val pm10: Double?,
    @SerializedName("pm2_5") val pm25: Double?,
    val ozone: Double?,
    @SerializedName("nitrogen_dioxide") val no2: Double?,
    @SerializedName("alder_pollen") val alder: Double?,
    @SerializedName("birch_pollen") val birch: Double?,
    @SerializedName("grass_pollen") val grass: Double?,
    @SerializedName("mugwort_pollen") val mugwort: Double?,
    @SerializedName("olive_pollen") val olive: Double?,
    @SerializedName("ragweed_pollen") val ragweed: Double?
)

// ── Mare (Open-Meteo Marine, solo località costiere) ─────────────────────────

data class MarineResponse(val current: MarineCurrent?)

data class MarineCurrent(
    @SerializedName("wave_height") val waveHeight: Double?,
    @SerializedName("wave_direction") val waveDir: Double?,
    @SerializedName("wave_period") val wavePeriod: Double?,
    @SerializedName("sea_surface_temperature") val seaTemp: Double?
)

/** Dati salvati in locale: usati dall'app (offline) e dai widget. */
data class Snapshot(
    val place: Place,
    val data: WeatherResponse,
    val air: AirCurrent?,
    val marine: MarineCurrent?,
    val timestamp: Long
)

// ── Stato della schermata ────────────────────────────────────────────────────

sealed class WeatherUiState {
    object Idle : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(val snap: Snapshot) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

// ── Codici meteo WMO → descrizione italiana ──────────────────────────────────

data class Condition(val emoji: String, val label: String)

fun condition(code: Int, isDay: Boolean = true): Condition = when (code) {
    0 -> Condition(if (isDay) "☀️" else "🌙", "Sereno")
    1 -> Condition(if (isDay) "🌤️" else "🌙", "Prevalentemente sereno")
    2 -> Condition(if (isDay) "⛅" else "☁️", "Parzialmente nuvoloso")
    3 -> Condition("☁️", "Coperto")
    45, 48 -> Condition("🌫️", "Nebbia")
    51, 53, 55 -> Condition("🌦️", "Pioviggine")
    56, 57 -> Condition("🌧️", "Pioviggine gelata")
    61 -> Condition("🌧️", "Pioggia debole")
    63 -> Condition("🌧️", "Pioggia")
    65 -> Condition("🌧️", "Pioggia forte")
    66, 67 -> Condition("🌧️", "Pioggia gelata")
    71, 73, 75, 77 -> Condition("❄️", "Neve")
    80, 81, 82 -> Condition("🌦️", "Rovesci")
    85, 86 -> Condition("🌨️", "Rovesci di neve")
    95 -> Condition("⛈️", "Temporale")
    96, 99 -> Condition("⛈️", "Temporale con grandine")
    else -> Condition("🌡️", "Variabile")
}

// ── Utilità di formato ───────────────────────────────────────────────────────

val IT: Locale = Locale("it", "IT")
private val COMPASS = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")

fun compass(deg: Double): String = COMPASS[(Math.round(deg / 45.0).toInt() % 8 + 8) % 8]

fun degrees(v: Double?): String = if (v == null) "--" else "${Math.round(v)}°"

fun number(v: Double?, decimals: Int = 0): String =
    if (v == null) "--" else String.format(IT, "%.${decimals}f", v)

/** Velocità del vento (Open-Meteo in km/h) mostrata sempre in km/h e in m/s. */
fun windText(kmh: Double?): String =
    if (kmh == null) "--" else "${number(kmh)} km/h · ${number(kmh / 3.6, 1)} m/s"

/** Versione compatta per le tabelle: "12 · 3,3". */
fun windShort(kmh: Double?): String =
    if (kmh == null) "--" else "${number(kmh)} · ${number(kmh / 3.6, 1)}"

/** "2026-12-16T08:15" -> 8 */
fun hourOf(time: String): Int = time.substring(11, 13).toIntOrNull() ?: 0

/** "2026-12-16T08:15" -> "08:15" */
fun clock(time: String?): String = if (time == null || time.length < 16) "--:--" else time.substring(11, 16)

fun dowShort(date: String): String =
    LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.SHORT, IT)
        .replaceFirstChar { it.uppercase() }

fun dowLong(date: String): String =
    LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.FULL, IT)
        .replaceFirstChar { it.uppercase() }

fun dayTop(date: String, index: Int): String = when (index) {
    0 -> "Oggi"
    1 -> "Domani"
    else -> dowShort(date)
}

fun dayDate(date: String): String {
    val d = LocalDate.parse(date)
    return "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, IT)}"
}

// ── Indici e testi descrittivi ───────────────────────────────────────────────

fun uvLabel(uv: Double?): String = when {
    uv == null -> "--"
    uv < 3 -> "Basso"
    uv < 6 -> "Moderato"
    uv < 8 -> "Alto"
    uv < 11 -> "Molto alto"
    else -> "Estremo"
}

fun aqiLabel(aqi: Double?): String = when {
    aqi == null -> "--"
    aqi <= 20 -> "Ottima"
    aqi <= 40 -> "Buona"
    aqi <= 60 -> "Discreta"
    aqi <= 80 -> "Scadente"
    aqi <= 100 -> "Molto scadente"
    else -> "Pessima"
}

data class MoonPhase(val emoji: String, val name: String, val illumination: Int)

/** Fase lunare calcolata in locale (nessun servizio esterno). */
fun moonPhase(date: LocalDate): MoonPhase {
    val synodic = 29.530588853
    val knownNewMoonEpochDay = 10962.76 // 6 gennaio 2000, 18:14 UTC
    var frac = ((date.toEpochDay() + 0.5 - knownNewMoonEpochDay) / synodic) % 1.0
    if (frac < 0) frac += 1.0
    val illum = Math.round((1 - Math.cos(2 * Math.PI * frac)) / 2 * 100).toInt()
    val idx = ((frac * 8) + 0.5).toInt() % 8
    val emoji = listOf("🌑", "🌒", "🌓", "🌔", "🌕", "🌖", "🌗", "🌘")[idx]
    val name = listOf(
        "Luna nuova", "Luna crescente", "Primo quarto", "Gibbosa crescente",
        "Luna piena", "Gibbosa calante", "Ultimo quarto", "Luna calante"
    )[idx]
    return MoonPhase(emoji, name, illum)
}

/** Breve testo descrittivo del giorno, in stile redazionale. */
fun summaryText(place: Place, w: WeatherResponse, dayIdx: Int): String {
    val d = w.daily
    val label = condition(d.code(dayIdx)).label.lowercase(IT)
    val sb = StringBuilder()
    val when_ = when (dayIdx) {
        0 -> "Oggi"
        1 -> "Domani"
        else -> dowLong(d.time[dayIdx])
    }
    sb.append("$when_ a ${place.name}: $label. ")
    sb.append("Temperature comprese tra ${degrees(d.min(dayIdx))} e ${degrees(d.max(dayIdx))}. ")
    val wind = d.wind(dayIdx)
    val dir = d.dir(dayIdx)
    if (wind != null && dir != null) {
        sb.append("Vento da ${compass(dir)} fino a ${windText(wind)}. ")
    }
    val prob = d.prob(dayIdx)
    val mm = d.mm(dayIdx)
    if (prob != null && prob >= 30 && mm != null && mm >= 0.2) {
        sb.append("Probabilità di precipitazioni fino al $prob% (${number(mm, 1)} mm).")
    } else {
        sb.append("Nessuna precipitazione significativa prevista.")
    }
    return sb.toString().trim()
}

// ── Nuove utilità (v3) ───────────────────────────────────────────────────────

/** Livello indicativo di pollini in grani/m³. Restituisce (etichetta, frazione 0..1). */
fun pollenLevel(v: Double?): Pair<String, Float> = when {
    v == null -> Pair("--", 0f)
    v < 1.0 -> Pair("Assente", 0.02f)
    v < 20.0 -> Pair("Basso", 0.25f)
    v < 80.0 -> Pair("Moderato", 0.5f)
    v < 200.0 -> Pair("Alto", 0.75f)
    else -> Pair("Molto alto", 1f)
}

/** Descrizione breve delle precipitazioni nei prossimi minuti, dal dato a 15 minuti. */
fun nowcastText(m: Minutely15?): String {
    if (m == null) return ""
    val p = m.precipitation ?: return ""
    val t = m.time ?: return ""
    if (p.isEmpty()) return ""
    val first = p.indexOfFirst { (it ?: 0.0) >= 0.1 }
    val total = p.sumOf { it ?: 0.0 }
    return when {
        first < 0 -> "Nessuna pioggia prevista nelle prossime ore."
        first == 0 -> "Sta piovendo: ${number(total, 1)} mm nelle prossime ${if (p.size * 15 >= 60) "${p.size * 15 / 60} ore" else "${p.size * 15} minuti"}."
        else -> "Pioggia in arrivo verso le ${clock(t.getOrNull(first))}: ${number(total, 1)} mm previsti."
    }
}

fun waveText(m: MarineCurrent?): String =
    if (m == null || m.waveHeight == null) "--" else "${number(m.waveHeight, 1)} m"
