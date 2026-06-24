package com.zaaam.Ztube.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ZtubeColors = darkColorScheme(
    primary = Color(0xFFFF2D55),
    onPrimary = Color.White,
    background = Color(0xFF0F0F0F),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF272727),
    onSurfaceVariant = Color(0xFFAAAAAA)
)

@Composable
fun ZtubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZtubeColors,
        content = content
    )
}
