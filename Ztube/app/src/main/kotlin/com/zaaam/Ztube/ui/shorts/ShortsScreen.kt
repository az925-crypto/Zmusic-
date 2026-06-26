package com.zaaam.Ztube.ui.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.zaaam.Ztube.ui.components.ComingSoon

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(viewModel: ShortsViewModel, onVideoClick: (String) -> Unit) {
    val shorts by viewModel.shorts.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val context = LocalContext.current

    val playerView = remember {
        PlayerView(context).apply {
            player = viewModel.player
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        }
    }

    DisposableEffect(Unit) {
        viewModel.resume()
        onDispose { viewModel.pause() }
    }

    when {
        loading -> Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(40.dp))
        }
        shorts.isEmpty() -> ComingSoon("Shorts kosong", "Lagi nggak nemu video pendek. Coba lagi nanti 🎬", Icons.Default.Bolt)
        else -> {
            val pagerState = rememberPagerState(pageCount = { shorts.size })
            LaunchedEffect(pagerState.currentPage, shorts.size) {
                viewModel.playAt(pagerState.currentPage)
            }
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize().background(Color.Black)) { page ->
                val v = shorts[page]
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    if (page == pagerState.currentPage) {
                        AndroidView(factory = { playerView }, modifier = Modifier.fillMaxSize())
                    } else {
                        AsyncImage(v.thumbnailUrl, v.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    // Overlay info bawah
                    Column(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                            .padding(16.dp)
                    ) {
                        Text(v.uploader, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(v.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}
