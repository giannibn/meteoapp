package com.meteo.app.data

/** Avviso ricavato dalle previsioni (non è un'allerta ufficiale). level: 1 attenzione, 2 importante, 3 forte. */
data class WeatherAlert(val level: Int, val title: String, val text: String)

/** Cerca fenomeni significativi nelle prossime [hoursAhead] ore. */
fun forecastAlerts(w: WeatherResponse, hoursAhead: Int): List<WeatherAlert> {
    val h = w.hourly
    val now = w.nowIndex()
    val last = minOf(now + hoursAhead, h.time.size - 1)
    val range = (now + 1)..last
    val out = ArrayList<WeatherAlert>()
    fun at(i: Int): String = "alle ${clock(h.time[i])}"

    val storm = range.firstOrNull { h.code(it) in 95..99 }
    if (storm != null) out.add(WeatherAlert(3, "Temporale", "Possibile temporale ${at(storm)}."))

    val rain = range.firstOrNull { (h.mm(it) ?: 0.0) >= 4.0 }
    if (rain != null) {
        out.add(WeatherAlert(2, "Pioggia intensa", "Fino a ${number(h.mm(rain), 1)} mm in un'ora ${at(rain)}."))
    }

    val snow = range.firstOrNull { h.code(it) in 71..77 || h.code(it) == 85 || h.code(it) == 86 }
    if (snow != null) out.add(WeatherAlert(2, "Neve", "Neve prevista ${at(snow)}."))

    val windIdx = range.maxByOrNull { h.wind(it) ?: 0.0 }
    if (windIdx != null && (h.wind(windIdx) ?: 0.0) >= 45.0) {
        out.add(WeatherAlert(2, "Vento forte", "Vento fino a ${windText(h.wind(windIdx))} ${at(windIdx)}."))
    }

    val coldIdx = range.minByOrNull { h.temp(it) ?: 99.0 }
    if (coldIdx != null && (h.temp(coldIdx) ?: 99.0) <= 0.0) {
        out.add(WeatherAlert(1, "Gelo", "Temperatura fino a ${degrees(h.temp(coldIdx))} ${at(coldIdx)}."))
    }

    val hotIdx = range.maxByOrNull { h.temp(it) ?: -99.0 }
    if (hotIdx != null && (h.temp(hotIdx) ?: -99.0) >= 35.0) {
        out.add(WeatherAlert(2, "Caldo intenso", "Temperatura fino a ${degrees(h.temp(hotIdx))} ${at(hotIdx)}."))
    }
    return out
}
