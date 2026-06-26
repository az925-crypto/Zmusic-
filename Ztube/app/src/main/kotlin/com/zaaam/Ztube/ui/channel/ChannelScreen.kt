package com.zaaam.Ztube.ui.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.zaaam.Ztube.ui.components.VideoItem
import com.zaaam.Ztube.ui.theme.GradientAccent
import com.zaaam.Ztube.ui.theme.TextFaint

@Composable
fun ChannelScreen(viewModel: ChannelViewModel, onBack: () -> Unit, onVideoClick: (String) -> Unit) {
    val state by viewModel.state.collectAsState()
    val subscribed by viewModel.isSubscribed.collectAsState()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 12.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onBackground) }
            Text("Channel", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }

        when (val s = state) {
            is ChannelState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
            }
            is ChannelState.Error -> Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
                Text(s.message, color = TextFaint, textAlign = TextAlign.Center)
            }
            is ChannelState.Success -> {
                val ch = s.channel
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (ch.avatarUrl != null) {
                                AsyncImage(ch.avatarUrl, ch.name, contentScale = ContentScale.Crop, modifier = Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                            } else {
                                Box(Modifier.size(80.dp).clip(CircleShape).background(GradientAccent))
                            }
                            Spacer(Modifier.size(10.dp))
                            Text(ch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                            if (ch.subscriberCount >= 0) {
                                val subs = when {
                                    ch.subscriberCount >= 1_000_000 -> "${ch.subscriberCount / 1_000_000} jt"
                                    ch.subscriberCount >= 1_000 -> "${ch.subscriberCount / 1_000} rb"
                                    else -> "${ch.subscriberCount}"
                                }
                                Text("$subs subscriber", style = MaterialTheme.typography.bodySmall, color = TextFaint)
                            }
                            Spacer(Modifier.size(12.dp))
                            if (subscribed) {
                                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { viewModel.toggleSubscribe() }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                                    Text("Langganan ✓", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(GradientAccent).clickable { viewModel.toggleSubscribe() }.padding(horizontal = 22.dp, vertical = 10.dp)) {
                                    Text("Subscribe", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    items(ch.videos, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                }
            }
        }
    }
}
