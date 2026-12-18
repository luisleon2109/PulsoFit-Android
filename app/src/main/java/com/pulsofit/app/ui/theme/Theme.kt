package com.pulsofit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Rojo = Color(0xFFE5242F)
val Negro = Color(0xFF0B0B0D)
val TarjetaOscura = Color(0xFF17171B)

private val Oscuro = darkColorScheme(
    primary = Rojo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5A0F15),
    onPrimaryContainer = Color(0xFFFFD9DB),
    secondary = Color(0xFFFF5A64),
    onSecondary = Color.White,
    background = Negro,
    onBackground = Color(0xFFE8EAED),
    surface = Negro,
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = TarjetaOscura,
    onSurfaceVariant = Color(0xFF9AA0AA),
    surfaceContainer = TarjetaOscura,
    surfaceContainerHigh = Color(0xFF232731),
    surfaceContainerHighest = Color(0xFF2B303B),
    surfaceContainerLow = TarjetaOscura,
    surfaceContainerLowest = Negro,
    outline = Color(0xFF3A4050),
    outlineVariant = Color(0xFF2B303B),
    error = Color(0xFFF87171)
)

private val Claro = lightColorScheme(
    primary = Color(0xFFD7141F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DB),
    onPrimaryContainer = Color(0xFF410006),
    secondary = Color(0xFFB91C1C),
    onSecondary = Color.White,
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF0B0B0D),
    surface = Color(0xFFF4F6F8),
    onSurface = Color(0xFF0B0B0D),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF5B6270),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEDF0F3),
    surfaceContainerHighest = Color(0xFFE3E7EC),
    surfaceContainerLow = Color.White,
    surfaceContainerLowest = Color.White,
    outline = Color(0xFFC3C9D2),
    outlineVariant = Color(0xFFDDE1E7)
)

@Composable
fun PulsoFitTheme(oscuro: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, content = content)
}
