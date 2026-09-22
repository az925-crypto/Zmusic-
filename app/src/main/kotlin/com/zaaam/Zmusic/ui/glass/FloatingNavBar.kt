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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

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
 * FloatingNavBar — pil translucent ngambang, margin kiri-kanan-bawah.
 * Dipasang SEKALI di level Scaffold, tampil di semua layar.
 * Ikon Material (bukan emoji).
 */
@Composable
fun FloatingNavBar(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassS24, vertical = GlassS8),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(
            hazeState = hazeState,
            shape = RoundedCornerShape(GlassRadiusPill),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .padding(horizontal = GlassS8),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                glassNavItems.forEach { item ->
                    val selected = currentRoute == item.route ||
                        (item.route == "library" && currentRoute == "library")
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else GlassInkDim,
                        modifier = Modifier
                            .size(GlassS24)
                            .clip(CircleShape)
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
