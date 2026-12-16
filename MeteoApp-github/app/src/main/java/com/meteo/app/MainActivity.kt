package com.meteo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.meteo.app.data.Place
import com.meteo.app.ui.WeatherScreen
import com.meteo.app.ui.WeatherViewModel
import com.meteo.app.ui.theme.MeteoAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ricorda l'ultima città scelta.
        val prefs = getSharedPreferences("meteo", MODE_PRIVATE)
        viewModel.onPlaceChosen = { p ->
            prefs.edit()
                .putString("name", p.name)
                .putString("sub", p.sub)
                .putString("lat", p.lat.toString())
                .putString("lon", p.lon.toString())
                .apply()
        }
        if (savedInstanceState == null) {
            val name = prefs.getString("name", null)
            val lat = prefs.getString("lat", null)?.toDoubleOrNull()
            val lon = prefs.getString("lon", null)?.toDoubleOrNull()
            if (name != null && lat != null && lon != null) {
                viewModel.loadPlace(Place(name, prefs.getString("sub", "") ?: "", lat, lon))
            }
        }

        setContent {
            MeteoAppTheme {
                WeatherScreen(viewModel)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) viewModel.onPlaceChosen = null
    }
}
