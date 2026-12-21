package com.meteo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.meteo.app.ui.HomeScreen
import com.meteo.app.ui.Screen
import com.meteo.app.ui.SettingsScreen
import com.meteo.app.ui.WeatherViewModel
import com.meteo.app.ui.theme.MeteoAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.start()

        setContent {
            MeteoAppTheme {
                val screen by viewModel.screen.collectAsState()
                if (screen == Screen.SETTINGS) {
                    SettingsScreen(viewModel)
                } else {
                    HomeScreen(viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshIfStale()
    }
}
