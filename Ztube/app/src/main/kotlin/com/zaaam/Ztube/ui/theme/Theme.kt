package com.zaaam.Ztube.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ── Dark Plum (acuan mockup) — netral/gelap, vibe video ─────────────────────
val Bg0 = Color(0xFF0B0A0F)   // background utama
val Bg1 = Color(0xFF141119)   // surface low
val Bg2 = Color(0xFF1C1825)   // card
val Bg3 = Color(0xFF272031)   // elevated / chip
val LineColor = Color.White.copy(alpha = 0.06f)

val TextPrimary = Color(0xFFF1EEF7)
val TextMuted   = Color(0xFF948CA6)
val TextFaint   = Color(0xFF5F5872)

// ── Aksen GRADIENT pink→violet (selaras icon Ztube) ────────────────────────
val AccentPink = Color(0xFFFF3D8B)   // pink (atas icon)
val Violet     = Color(0xFF9B6BFF)   // violet (bawah icon)
val VioletDeep = Color(0xFF7A4DDB)
val VioletSoft = Color(0x249B6BFF)   // ~14% alpha

/** Gradient utama — dipakai brand, tombol, underline, progress. */
val GradientAccent: Brush = Brush.linearGradient(listOf(AccentPink, Violet))

private val ZtubeColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = VioletDeep,
    background = Bg0,
    onBackground = TextPrimary,
    surface = Bg2,
    onSurface = TextPrimary,
    surfaceVariant = Bg3,
    onSurfaceVariant = TextMuted,
    outline = TextFaint
)

@Composable
fun ZtubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZtubeColors,
        typography = ZtubeTypography,
        content = content
    )
}
