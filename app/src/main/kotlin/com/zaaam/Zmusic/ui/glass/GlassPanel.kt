package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * GlassPanel — wrapper generik SATU resep glass.
 * Dipakai untuk: platter Now Playing, search bar, segmented control, chip,
 * nav pil, empty state, stat card.
 *
 * Resep (dari [GlassTokens], jangan diubah per pemakaian):
 * - bg putih 14% + blur asli Haze 24dp + border 1dp putih 21%
 * - Variasi hanya via [shape]/ukuran, BUKAN blur/opacity/border.
 *
 * @param hazeState null = fallback tanpa blur (tetap bg+border konsisten),
 * dipakai saat HazeState induk belum tersedia (preview/test).
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(GlassRadiusLg),
    containerColor: Color = GlassBg,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = GlassBorderWidth,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassModifier = if (hazeState != null) {
        modifier
            .clip(shape)
            .hazeChild(
                hazeState,
                HazeStyle(
                    backgroundColor = GlassBg,
                    tint = HazeTint(GlassBg),
                    blurRadius = GlassBlurRadius
                )
            )
    } else {
        modifier
    }
    Card(
        modifier = glassModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        content()
    }
}
