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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.graphics.vector.ImageVector

data class GlassNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val glassNavItems = listOf(
    GlassNavItem("home", "Home", Icons.Default.Home, Icons.Outlined.Home),
    GlassNavItem("search", "Cari", Icons.Default.Search, Icons.Outlined.Search),
    GlassNavItem("library", "Koleksi", Icons.Default.Favorite, Icons.Outlined.FavoriteBorder),
    GlassNavItem("stats", "Statistik", Icons.Default.ShowChart, Icons.Default.ShowChart),
    GlassNavItem("mood", "Mood", Icons.Default.Person, Icons.Outlined.Person)
)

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
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onItemClick(item.route) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (selected) accent else GlassInkDim,
                            modifier = Modifier.size(GlassS24)
                        )
                    }
                }
            }
        }
    }
}
