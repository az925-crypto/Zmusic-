package com.zaaam.Zmusic.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.ui.components.ZmusicLoadingIndicator
import com.zaaam.Zmusic.ui.glass.AmbientBackground
import com.zaaam.Zmusic.ui.glass.GlassAmbientNeutral
import com.zaaam.Zmusic.ui.glass.GlassBase
import com.zaaam.Zmusic.ui.glass.GlassInk
import com.zaaam.Zmusic.ui.glass.GlassInkDim
import com.zaaam.Zmusic.ui.theme.rememberAccentColors
import dev.chrisbanes.haze.HazeState

// ── Background gradient — BATCH 5: navy tema lama diganti token Dark Plum ──
private val HomeBgGradient = com.zaaam.Zmusic.ui.theme.PageBgPlum

// Catatan refactor (pure extraction, nol perubahan perilaku):
// - Callback navigasi dibundel di HomeNavActions.kt
// - HomeContentLayout + section/kartu pindah ke HomeSections.kt

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSongClick: (Song, List<Song>) -> Unit,
    onSongLongClick: (Song) -> Unit,
    navActions: HomeNavActions = HomeNavActions()
) {
    val state by viewModel.state.collectAsState()
    // Liquid Glass: ambient dari "lanjut diputar", 40% atas lalu fade ke base
    val heroUrl = (state as? HomeState.Success)?.content?.heroSong?.thumbnailUrl
    val ambient = rememberAccentColors(heroUrl)
    val hazeState = remember { HazeState() }

    AmbientBackground(
        sourceColor = heroUrl?.let { ambient.primary } ?: GlassAmbientNeutral,
        topCoverage = 0.4f,
        hazeState = hazeState
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        when (val s = state) {
            is HomeState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ZmusicLoadingIndicator(size = 68.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text  = "Memuat musik...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is HomeState.Success -> {
                HomeContentLayout(
                    content         = s.content,
                    onSongClick     = onSongClick,
                    onSongLongClick = onSongLongClick,
                    onRefresh       = { viewModel.loadDiscovery() },
                    onLoadMore      = { viewModel.loadMore() },
                    navActions      = navActions,
                    hazeState       = hazeState
                )
                // Top status-bar scrim so scrolled content never collides with clock/battery
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    GlassBase.copy(alpha = 0.84f),
                                    GlassBase.copy(alpha = 0.40f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            is HomeState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier            = Modifier.padding(32.dp)
                    ) {
                        Text(
                            text  = s.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadDiscovery() }) { Text("Coba Lagi") }
                    }
                }
            }
        }
        }
    }
}
