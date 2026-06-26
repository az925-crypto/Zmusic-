package com.zaaam.Ztube.ui.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaaam.Ztube.ui.components.ComingSoon
import com.zaaam.Ztube.ui.components.VideoItem
import com.zaaam.Ztube.ui.theme.GradientAccent

@Composable
fun SubscriptionScreen(
    viewModel: SubscriptionViewModel,
    onVideoClick: (String) -> Unit,
    onChannelClick: (String) -> Unit
) {
    val channels by viewModel.channels.collectAsState()
    val feed by viewModel.feed.collectAsState()

    if (channels.isEmpty()) {
        ComingSoon("Belum ada langganan", "Tap Subscribe di channel mana pun, upload terbarunya muncul di sini 🔔", Icons.Default.Subscriptions)
        return
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Text("Langganan", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))

        // Baris avatar channel
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(channels, key = { it.channelUrl }) { ch ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp).clickable { onChannelClick(ch.channelUrl) }) {
                    if (ch.avatarUrl != null) {
                        AsyncImage(ch.avatarUrl, ch.name, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                    } else {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(GradientAccent))
                    }
                    Text(ch.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        when (val s = feed) {
            is SubFeedState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
            }
            is SubFeedState.Empty -> Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
                Text("Belum ada video dari channel langgananmu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is SubFeedState.Success -> LazyColumn(Modifier.fillMaxSize()) {
                items(s.videos, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
            }
        }
    }
}
