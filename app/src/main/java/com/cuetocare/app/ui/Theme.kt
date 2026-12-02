package com.cuetocare.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF0F6E6E)
val Good = Color(0xFF1B7F3B)
val Bad = Color(0xFFB3261E)

private val Light = lightColorScheme(
    primary = Teal, onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEDEA), onPrimaryContainer = Color(0xFF00201F),
    secondary = Color(0xFF4A6362), tertiary = Color(0xFF8A5A00),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF7FD6CF), onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504D), onPrimaryContainer = Color(0xFFCDEDEA),
)

@Composable
fun CueTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
