package com.zaaam.Zmusic.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
 * GlassTabBar — floating Liquid Glass pill dengan indikator kapsul aktif yang bergeser mulus.
 */
@Composable
fun GlassTabBar(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    hazeState: HazeState? = null,
    accent: Color = GlassAccentFallback,
    modifier: Modifier = Modifier
) {
    val activeIndex = glassNavItems.indexOfFirst { it.route == currentRoute }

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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = GlassS8, vertical = 6.dp)
            ) {
                val slotWidth = maxWidth / glassNavItems.size
                val targetIndex = activeIndex.coerceAtLeast(0)
                val pillOffset by animateDpAsState(
                    targetValue = slotWidth * targetIndex,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_pill_offset"
                )
                val pillAlpha by animateFloatAsState(
                    targetValue = if (activeIndex >= 0) 1f else 0f,
                    animationSpec = tween(180),
                    label = "nav_pill_alpha"
                )

                // Indikator kapsul kaca yang bergeser mulus antar tab
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp)
                        .graphicsLayer { alpha = pillAlpha }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    accent.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    glassNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) accent else GlassInkDim,
                            animationSpec = tween(220),
                            label = "nav_icon_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.10f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "nav_icon_scale"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .glassSpringClickable(pressedScale = 0.88f) {
                                    onItemClick(item.route)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(GlassS24)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
