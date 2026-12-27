package com.androidps2.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color.Black,
    surface = Color(0xFF101418),
    background = Color(0xFF0A0E12),
    onSurface = Color.White
)

@Composable
fun PS2Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
