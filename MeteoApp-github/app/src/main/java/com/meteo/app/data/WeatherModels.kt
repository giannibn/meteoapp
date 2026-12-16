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
    val daily: DailyWeather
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
    @SerializedName("pressure_msl") val pressure: Double?
)

data class HourlyWeather(
    val time: List<String>,
    @SerializedName("temperature_2m") val temperature: List<Double>,
    @SerializedName("weather_code") val weatherCode: List<Int>,
    @SerializedName("precipitation_probability") val precipProb: List<Int?>,
    @SerializedName("wind_speed_10m") val windSpeed: List<Double>,
    @SerializedName("is_day") val isDay: List<Int>
)

data class DailyWeather(
    val time: List<String>,
    @SerializedName("weather_code") val weatherCode: List<Int>,
    @SerializedName("temperature_2m_max") val tempMax: List<Double>,
    @SerializedName("temperature_2m_min") val tempMin: List<Double>,
    @SerializedName("precipitation_sum") val precipSum: List<Double?>,
    @SerializedName("uv_index_max") val uvMax: List<Double?>,
    val sunrise: List<String>,
    val sunset: List<String>
)

// ── Stato della schermata ────────────────────────────────────────────────────

sealed class WeatherUiState {
    object Idle : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(val place: Place, val data: WeatherResponse) : WeatherUiState()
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

private val IT = Locale("it", "IT")
private val COMPASS = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")

fun compass(deg: Double): String = COMPASS[(Math.round(deg / 45.0).toInt() % 8 + 8) % 8]

/** "2026-12-16T08:15" -> 8 */
fun hourOf(time: String): Int = time.substring(11, 13).toIntOrNull() ?: 0

/** Etichette dei tab giorno: "Oggi", "Domani", poi "Ven" + "18 dic". */
fun dayTop(date: String, index: Int): String {
    if (index == 0) return "Oggi"
    if (index == 1) return "Domani"
    val d = LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.SHORT, IT)
    return d.replaceFirstChar { it.uppercase() }
}

fun dayDate(date: String): String {
    val d = LocalDate.parse(date)
    return "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, IT)}"
}
