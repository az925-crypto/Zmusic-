package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * AmbientBackground — SATU fungsi untuk semua layar.
 * Gradient dari [sourceColor] (warna dominan konten aktif) fade ke [GlassBase].
 * Cuma input warnanya yang beda per layar, resepnya sama:
 * - Home: artwork "lanjut diputar"
 * - Now Playing: artwork lagu aktif (ikut ganti tiap lagu)
 * - Search: mood/kategori fokus (default netral)
 * - Koleksi: playlist terakhir diputar (atau netral)
 * - Statistik: mood terkini
 *
 * @param topCoverage porsi atas yang ambient (Home pakai 0.4f, Now Playing 0.6f)
 */
@Composable
fun AmbientBackground(
    sourceColor: Color,
    modifier: Modifier = Modifier,
    topCoverage: Float = 0.6f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize().background(GlassBase)) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to sourceColor.copy(alpha = 0.55f),
                        (topCoverage * 0.6f) to sourceColor.copy(alpha = 0.25f),
                        topCoverage to GlassBase.copy(alpha = 0.0f),
                        1.0f to GlassBase
                    )
                )
            )
        )
        content()
    }
}
