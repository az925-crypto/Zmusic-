package com.zaaam.Ztube.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaaam.Ztube.ui.components.VideoItem
import com.zaaam.Ztube.ui.theme.Bg2
import com.zaaam.Ztube.ui.theme.GradientAccent
import com.zaaam.Ztube.ui.theme.VioletSoft

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onVideoClick: (String) -> Unit,
    onPlaylistClick: (Long) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("Riwayat", "Tersimpan", "Disukai", "Playlist")

    val history by viewModel.history.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val liked by viewModel.liked.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Pustaka",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
        )

        // Tab — ScrollableTabRow Material3 (kiri, garis gradient pas selebar tab)
        ScrollableTabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            edgePadding = 16.dp,
            divider = {},
            indicator = { positions ->
                if (tab < positions.size) {
                    Box(
                        Modifier
                            .tabIndicatorOffset(positions[tab])
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(GradientAccent)
                    )
                }
            }
        ) {
            tabs.forEachIndexed { i, label ->
                val selected = i == tab
                Tab(
                    selected = selected,
                    onClick = { tab = i },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        when (tab) {
            0 -> {
                if (history.isEmpty()) EmptyMsg(Icons.Default.History, "Belum ada riwayat", "Video yang kamu tonton bakal muncul di sini.")
                else LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp), horizontalArrangement = Arrangement.End) {
                            Text(
                                "Hapus semua",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clickable { viewModel.clearHistory() }.padding(8.dp)
                            )
                        }
                    }
                    items(history, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                }
            }
            1 -> {
                if (saved.isEmpty()) EmptyMsg(Icons.Default.BookmarkBorder, "Belum ada simpanan", "Tap ikon bookmark di layar nonton buat nyimpen video.")
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(saved, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                }
            }
            2 -> {
                if (liked.isEmpty()) EmptyMsg(Icons.Default.ThumbUpOffAlt, "Belum ada yang disukai", "Tap tombol Suka di layar nonton.")
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(liked, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                }
            }
            3 -> {
                if (playlists.isEmpty()) EmptyMsg(Icons.AutoMirrored.Filled.PlaylistPlay, "Belum ada playlist", "Bikin playlist dari tombol + di layar nonton.")
                else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylistClick(pl.id) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Box(
                                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(GradientAccent),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                            Spacer(Modifier.size(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Playlist", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                Icon(Icons.Default.Delete, "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMsg(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(78.dp).clip(RoundedCornerShape(22.dp)).background(Bg2)
                .border(1.dp, VioletSoft, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp)) }
        Spacer(Modifier.size(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.size(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
