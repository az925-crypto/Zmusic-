package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/**
 * GlassTabBar — floating pill global (pengganti FloatingNavBar lama).
 * - Margin 16dp kiri/kanan/bawah, height 64dp.
 * - Background glass thin; icon outline 24dp.
 * - Active = warna [accent] DINAMIS (dari konten), TANPA background block solid.
 * - Spacing space-evenly. Ikon full outline, jangan campur filled.
 */
@Composable
fun GlassTabBar(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    hazeState: HazeState? = null,
    accent: Color = GlassAccentFallback,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassS16, vertical = GlassS12),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            hazeState = hazeState,
            cornerRadius = GlassRadiusPill,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = GlassS8),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                glassNavItems.forEach { item ->
                    val selected = currentRoute == item.route
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = if (selected) accent else GlassInkDim,
                        modifier = Modifier
                            .size(GlassS24)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onItemClick(item.route) }
                            )
                            .padding(GlassS4)
                    )
                }
            }
        }
    }
}
