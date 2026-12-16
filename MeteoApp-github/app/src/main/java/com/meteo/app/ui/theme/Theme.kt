package com.meteo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MeteoColors {
    val Blue = Color(0xFF0B4F9E)       // intestazione e selezioni
    val BlueDark = Color(0xFF083A78)
    val BlueSoft = Color(0xFFEAF2FC)   // righe evidenziate
    val Background = Color(0xFFF1F4F8)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1C2B3A)
    val InkSoft = Color(0xFF5E7084)
    val Line = Color(0xFFE2E8EF)
    val Rain = Color(0xFF1E7BD8)
}

private val Scheme = lightColorScheme(
    primary = MeteoColors.Blue,
    onPrimary = Color.White,
    background = MeteoColors.Background,
    onBackground = MeteoColors.Ink,
    surface = MeteoColors.Card,
    onSurface = MeteoColors.Ink
)

@Composable
fun MeteoAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
