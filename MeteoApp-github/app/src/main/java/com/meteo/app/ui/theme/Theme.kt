package com.meteo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MeteoColors {
    val Blue = Color(0xFF0B4F9E)        // barra e intestazioni di sezione
    val BlueDark = Color(0xFF083A78)    // barra delle schede
    val BlueLight = Color(0xFF2A7BD1)   // sfumatura dell'intestazione meteo
    val Bg = Color(0xFFE8F0F9)          // sfondo pagina
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1B2733)
    val Muted = Color(0xFF5B6B7B)
    val Line = Color(0xFFD5E2F0)
    val Accent = Color(0xFFF5A300)      // sottolineature e ora corrente
    val AccentSoft = Color(0xFFFFF3D6)
    val Max = Color(0xFFE8590C)         // temperatura massima
    val Min = Color(0xFF1C7ED6)         // temperatura minima
    val Rain = Color(0xFF1C7ED6)
}

private val Scheme = lightColorScheme(
    primary = MeteoColors.Blue,
    onPrimary = Color.White,
    background = MeteoColors.Bg,
    onBackground = MeteoColors.Ink,
    surface = MeteoColors.Card,
    onSurface = MeteoColors.Ink
)

@Composable
fun MeteoAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
