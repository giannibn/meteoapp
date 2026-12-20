package com.meteo.app.data

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Open-Meteo: servizio pubblico, open source, dati aperti (CC BY 4.0), nessuna chiave API.
// https://open-meteo.com/

interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "it",
        @Query("format") format: String = "json"
    ): GeoResponse
}

const val CURRENT_BASIC =
    "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code," +
    "pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m,cloud_cover,precipitation"

const val AIR_BASIC = "european_aqi,pm10,pm2_5,ozone,nitrogen_dioxide"

interface ForecastApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "$CURRENT_BASIC,dew_point_2m,visibility",
        @Query("hourly") hourly: String =
            "temperature_2m,weather_code,precipitation_probability,precipitation,wind_speed_10m," +
            "wind_direction_10m,is_day,freezing_level_height",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum," +
            "precipitation_probability_max,snowfall_sum,uv_index_max,sunrise,sunset," +
            "wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant,sunshine_duration",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 16,
        @Query("wind_speed_unit") windUnit: String = "kmh",
        @Query("minutely_15") minutely: String? = "precipitation",
        @Query("forecast_minutely_15") forecastMinutely: Int? = 8
    ): WeatherResponse
}

interface AirApi {
    @GET("v1/air-quality")
    suspend fun air(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "$AIR_BASIC,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen",
        @Query("timezone") timezone: String = "auto"
    ): AirResponse
}

interface MarineApi {
    @GET("v1/marine")
    suspend fun marine(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "wave_height,wave_direction,wave_period,sea_surface_temperature",
        @Query("timezone") timezone: String = "auto"
    ): MarineResponse
}

object ApiClient {
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val geocoding: GeocodingApi by lazy {
        retrofit("https://geocoding-api.open-meteo.com/").create(GeocodingApi::class.java)
    }
    val forecast: ForecastApi by lazy {
        retrofit("https://api.open-meteo.com/").create(ForecastApi::class.java)
    }
    val air: AirApi by lazy {
        retrofit("https://air-quality-api.open-meteo.com/").create(AirApi::class.java)
    }
    val marine: MarineApi by lazy {
        retrofit("https://marine-api.open-meteo.com/").create(MarineApi::class.java)
    }
}

/** Impostazioni e ultimi dati salvati (stesso file "meteo" della versione precedente). */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("meteo", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun place(c: Context): Place? {
        val p = sp(c)
        val name = p.getString("name", null) ?: return null
        val lat = p.getString("lat", null)?.toDoubleOrNull() ?: return null
        val lon = p.getString("lon", null)?.toDoubleOrNull() ?: return null
        return Place(name, p.getString("sub", "") ?: "", lat, lon)
    }

    fun savePlace(c: Context, p: Place) {
        sp(c).edit()
            .putString("name", p.name)
            .putString("sub", p.sub)
            .putString("lat", p.lat.toString())
            .putString("lon", p.lon.toString())
            .apply()
    }

    /** Passo delle previsioni orarie: 1 = ogni ora, 3 = ogni 3 ore. */
    fun hourStep(c: Context): Int = if (sp(c).getInt("hourStep", 1) == 3) 3 else 1

    fun setHourStep(c: Context, step: Int) {
        sp(c).edit().putInt("hourStep", if (step == 3) 3 else 1).apply()
    }

    /** Località preferite (massimo 8). */
    fun favorites(c: Context): List<Place> = try {
        val json = sp(c).getString("favorites", null)
        if (json == null) emptyList() else gson.fromJson(json, Array<Place>::class.java).toList()
    } catch (e: Exception) {
        emptyList()
    }

    fun saveFavorites(c: Context, list: List<Place>) {
        sp(c).edit().putString("favorites", gson.toJson(list)).apply()
    }

    /** Sfondo dell'app: 0 = animato (segue il meteo), 1 = neutro. */
    fun background(c: Context): Int = if (sp(c).getInt("bg", 0) == 1) 1 else 0
    fun setBackground(c: Context, v: Int) { sp(c).edit().putInt("bg", if (v == 1) 1 else 0).apply() }

    fun alertsOn(c: Context): Boolean = sp(c).getBoolean("alerts", false)
    fun setAlerts(c: Context, on: Boolean) { sp(c).edit().putBoolean("alerts", on).apply() }
    fun lastAlert(c: Context): String = sp(c).getString("lastAlert", "") ?: ""
    fun setLastAlert(c: Context, k: String) { sp(c).edit().putString("lastAlert", k).apply() }

    fun saveSnapshot(c: Context, s: Snapshot) {
        sp(c).edit().putString("snapshot", gson.toJson(s)).apply()
    }

    fun snapshot(c: Context): Snapshot? = try {
        val json = sp(c).getString("snapshot", null)
        if (json == null) null else gson.fromJson(json, Snapshot::class.java)
    } catch (e: Exception) {
        null
    }
}

object WeatherRepo {
    /** Scarica previsioni, aria e mare, e li salva per l'uso offline e per i widget. */
    suspend fun fetch(ctx: Context, place: Place): Snapshot = coroutineScope {
        val airJob = async {
            try {
                ApiClient.air.air(place.lat, place.lon).current
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                try {
                    ApiClient.air.air(place.lat, place.lon, current = AIR_BASIC).current
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: Exception) {
                    null
                }
            }
        }
        val marineJob = async {
            try {
                val m = ApiClient.marine.marine(place.lat, place.lon).current
                if (m != null && (m.waveHeight != null || m.seaTemp != null)) m else null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
        val data = try {
            ApiClient.forecast.forecast(place.lat, place.lon)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Se i dati aggiuntivi non sono accettati, riprova con quelli di base.
            ApiClient.forecast.forecast(
                place.lat, place.lon,
                current = CURRENT_BASIC, minutely = null, forecastMinutely = null
            )
        }
        val snap = Snapshot(place, data, airJob.await(), marineJob.await(), System.currentTimeMillis())
        Prefs.saveSnapshot(ctx, snap)
        snap
    }
}
