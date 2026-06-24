package com.zaaam.Ztube.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaaam.Ztube.ui.components.VideoItem

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onVideoClick: (String) -> Unit,
    onPlaylistClick: (Long) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("Riwayat", "Tersimpan", "Playlist")

    val history by viewModel.history.collectAsState()
    val saved by viewModel.saved.collectAsState()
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

        // Tab dengan underline violet (acuan mockup)
        Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            tabs.forEachIndexed { i, label ->
                val selected = i == tab
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { tab = i }) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .then(if (selected) Modifier.background(com.zaaam.Ztube.ui.theme.GradientAccent) else Modifier)
                    )
                }
            }
        }

        when (tab) {
            0 -> {
                if (history.isEmpty()) EmptyMsg("Belum ada riwayat tontonan.")
                else {
                    if (history.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.End) {
                            Text(
                                "Hapus semua",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { viewModel.clearHistory() }.padding(8.dp)
                            )
                        }
                    }
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(history, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                    }
                }
            }
            1 -> {
                if (saved.isEmpty()) EmptyMsg("Belum ada video tersimpan.\nTap ikon bookmark di player buat nyimpen.")
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(saved, key = { it.id }) { v -> VideoItem(v) { onVideoClick(v.id) } }
                }
            }
            2 -> {
                if (playlists.isEmpty()) EmptyMsg("Belum ada playlist.\nBikin dari tombol + di player.")
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylistClick(pl.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.size(12.dp))
                            Text(pl.name, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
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
private fun EmptyMsg(text: String) {
    Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
