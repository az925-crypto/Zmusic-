package com.zaaam.Ztube.ui.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT   // tampilkan frame UTUH (jangan crop)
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

            // Muat video + infinite scroll saat halaman BENAR-BENAR settle (bukan di
            // tengah scroll) → hindari delay & double-trigger.
            LaunchedEffect(pagerState, shorts.size) {
                snapshotFlow { pagerState.settledPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        viewModel.playAt(page)
                        viewModel.loadMoreIfNeeded(page)      // FYP mengalir terus
                    }
            }

            // Watch-ratio: ukur berapa lama user nempel di tiap short (dwell).
            //  • setelah ≥3 dtk → catat ke history (bahan tab Riwayat).
            //  • saat PINDAH/keluar (effect dibatalkan) → finally hitung dwell aktual
            //    lalu kirim ke recordTasteFor. Swipe <3 dtk = dwell kecil = sinyal skip.
            LaunchedEffect(pagerState.settledPage, shorts.size) {
                val page = pagerState.settledPage
                val startedAt = System.currentTimeMillis()
                try {
                    delay(3000)
                    shorts.getOrNull(page)?.let { viewModel.recordWatch(it) }
                    awaitCancellation()
                } finally {
                    val dwell = System.currentTimeMillis() - startedAt
                    shorts.getOrNull(page)?.let { viewModel.recordTasteFor(it, dwell) }
                }
            }

            // Pas tab Shorts kembali aktif: rebuild feed kalau ada tontonan baru
            // (FYP nyusul selera) & user masih di atas (biar nggak ganggu scroll).
            LaunchedEffect(Unit) {
                viewModel.maybeRefresh(atTop = pagerState.currentPage == 0)
            }
            // PlayerView di-host SEKALI di level Box, di layer paling BELAKANG. JANGAN
            // taruh di dalam item pager (satu View tak boleh pindah parent antar page →
            // IllegalStateException "already has a parent" → force close). Player di
            // belakang biar TIDAK menangkap swipe — pager di atasnya yang terima gesture.
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                // 1) Player di BELAKANG — selalu nempel, tak intercept touch.
                AndroidView(factory = { playerView }, modifier = Modifier.fillMaxSize())
                // 2) Pager di ATAS — terima semua swipe. Tiap page = thumbnail, KECUALI
                //    page aktif yang sudah settle → transparan (jendela ke player).
                VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val showThumb = pagerState.isScrollInProgress || page != pagerState.currentPage
                    if (showThumb) {
                        val v = shorts[page]
                        AsyncImage(v.thumbnailUrl, v.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Spacer(Modifier.fillMaxSize())
                    }
                }
                // 3) Overlay info page aktif (di atas semua).
                val cur = shorts[pagerState.currentPage]
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                        .padding(16.dp)
                ) {
                    Text(cur.uploader, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(cur.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
