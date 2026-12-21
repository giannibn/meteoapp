package com.meteo.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

object MeteoColors {
    val Blue = Color(0xFF0B4F9E)        // barra delle Impostazioni
    val BlueDark = Color(0xFF072F63)
    val BlueLight = Color(0xFF2A7BD1)
    val Bright = Color(0xFF3D9BFF)      // evidenze su sfondo scuro
    val Bg = Color(0xFF0A3566)          // sfondo delle Impostazioni
    val Card = Color(0xCC0C2A55)        // schede scure semitrasparenti
    val Ink = Color(0xFFFFFFFF)
    val Muted = Color(0xFFB4C9E6)
    val Line = Color(0x33FFFFFF)
    val Accent = Color(0xFFF5A300)
    val AccentSoft = Color(0x33F5A300)
    val Max = Color(0xFFFF9955)         // temperatura massima
    val Min = Color(0xFF8CC4FF)         // temperatura minima
    val Rain = Color(0xFF8CC4FF)
    val Good = Color(0xFF51CF66)
    val Warn = Color(0xFFFFA94D)
    val Bad = Color(0xFFFF6B6B)
}

private val Scheme = darkColorScheme(
    primary = MeteoColors.Bright,
    onPrimary = Color.White,
    background = MeteoColors.Bg,
    onBackground = Color.White,
    surface = Color(0xFF0C2A55),
    onSurface = Color.White
)

@Composable
fun MeteoAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme) {
        CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
    }
}
