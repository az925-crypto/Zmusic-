package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * GlassSurface — opsi utama permukaan kaca (padanan stabil haze-glass).
 *
 * Brief aslinya memakai modul experimental `haze-glass` (`hazeGlass` +
 * `GlassStyle` + `@OptIn(ExperimentalHazeApi)`). Modul itu TIDAK ADA di
 * Haze 1.0.2 (toolchain yang terbukti hijau di project ini), jadi komponen
 * ini memakai API stabil yang setara: `hazeChild` + tint setara preset thin.
 * Kalau suatu hari naik ke Haze 2.x, ganti isi fungsi ini saja — semua
 * pemakaian tetap sama.
 *
 * Resep (dari [GlassTokens]): fill putih 7% + blur 24dp + border 0.5dp
 * putih 12%. Tanpa hard drop shadow.
 *
 * Fallback API<31: Haze 1.0.2 otomatis mengganti blur dengan scrim solid
 * (tidak crash); fill + border di bawah menjamin tampilan tetap enak.
 */
@Composable
fun GlassSurface(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = GlassRadiusLarge,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    var m = modifier
        .clip(shape)
        .background(GlassBg)
    if (hazeState != null) {
        m = m.hazeChild(
            hazeState,
            HazeStyle(
                backgroundColor = GlassBg,
                tint = HazeTint(GlassBg),
                blurRadius = GlassBlurRadius
            )
        )
    }
    Box(
        modifier = m.border(GlassBorderWidth, GlassBorder, shape),
        content = content
    )
}
