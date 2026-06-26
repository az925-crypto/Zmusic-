package com.zaaam.Ztube.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaaam.Ztube.model.Video
import com.zaaam.Ztube.ui.theme.Bg0
import com.zaaam.Ztube.ui.theme.Bg3
import com.zaaam.Ztube.ui.theme.GradientAccent
import com.zaaam.Ztube.ui.theme.TextFaint
import com.zaaam.Ztube.ui.theme.TextMuted

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSearchClick: () -> Unit,
    onVideoClick: (String) -> Unit,
    onProfileClick: () -> Unit = {}
) {
    val feed by viewModel.feed.collectAsState()
    val category by viewModel.category.collectAsState()
    val history by viewModel.history.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(onSearchClick, onProfileClick)
        CategoryChips(viewModel.categories, category) { viewModel.selectCategory(it) }

        when (val s = feed) {
            is FeedState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
            }
            is FeedState.Error -> Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.message, color = TextMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp)).background(GradientAccent)
                            .clickable { viewModel.refresh() }.padding(horizontal = 22.dp, vertical = 10.dp)
                    ) { Text("Coba lagi", color = Color.White, fontWeight = FontWeight.SemiBold) }
                }
            }
            is FeedState.Success -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (history.isNotEmpty()) {
                    item { SectionHead("Lanjut nonton") }
                    item { ContinueRow(history, onVideoClick) }
                }
                item { SectionHead(s.title) }
                items(s.videos, key = { it.id }) { v -> FeedCard(v, onVideoClick) }
            }
        }
    }
}

@Composable
private fun TopBar(onSearchClick: () -> Unit, onProfileClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
    ) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(GradientAccent), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text("Ztube", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSearchClick) {
            Icon(Icons.Default.Search, "Cari", tint = MaterialTheme.colorScheme.onBackground)
        }
        Box(Modifier.size(30.dp).clip(CircleShape).background(GradientAccent).clickable(onClick = onProfileClick))
    }
}

@Composable
private fun CategoryChips(categories: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { cat ->
            val sel = cat == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (sel) Color.White else Bg3)
                    .clickable { onSelect(cat) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    cat,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sel) Bg0 else TextMuted,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SectionHead(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp)
    )
}

@Composable
private fun ContinueRow(videos: List<Video>, onVideoClick: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(videos, key = { it.id }) { v ->
            Column(Modifier.width(220.dp).clickable { onVideoClick(v.id) }) {
                Thumb(v, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                Spacer(Modifier.height(7.dp))
                Text(v.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun FeedCard(video: Video, onVideoClick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onVideoClick(video.id) }.padding(bottom = 6.dp)) {
        Thumb(video, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 4.dp)) {
            // Avatar channel (bikin nggak flat)
            if (video.uploaderAvatarUrl != null) {
                AsyncImage(
                    model = video.uploaderAvatarUrl,
                    contentDescription = video.uploader,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Bg3)
                )
            } else {
                Box(Modifier.size(36.dp).clip(CircleShape).background(GradientAccent))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    metaLine(video),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextFaint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Icon(Icons.Default.MoreVert, null, tint = TextFaint, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun Thumb(video: Video, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surface)) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(0.dp))
        )
        if (video.durationSeconds > 0) {
            Text(
                formatDur(video.durationSeconds),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.82f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

private fun metaLine(v: Video): String {
    val parts = mutableListOf(v.uploader)
    formatViews(v.viewCount)?.let { parts.add(it) }
    v.uploadedText?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    return parts.joinToString(" · ")
}

private fun formatViews(n: Long): String? {
    if (n < 0) return null
    val v = when {
        n >= 1_000_000_000 -> "%.1f M".format(n / 1_000_000_000.0)
        n >= 1_000_000 -> "${n / 1_000_000} jt"
        n >= 1_000 -> "${n / 1_000} rb"
        else -> "$n"
    }
    return "$v x"
}

private fun formatDur(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
