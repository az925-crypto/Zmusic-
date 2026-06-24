package com.zaaam.Ztube.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.zaaam.Ztube.model.AudioTrackOption
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.ui.LocalIsInPip

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onEnterPip: () -> Unit = {},
    onPlayerActiveChange: (Boolean) -> Unit = {}
) {
    val ui by viewModel.ui.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    val inPip = LocalIsInPip.current
    var isFullscreen by remember { mutableStateOf(false) }
    val hideChrome = isFullscreen || inPip
    var showPlaylistDialog by remember { mutableStateOf(false) }

    // Tandai layar Player aktif (buat auto-PiP saat pindah app).
    DisposableEffect(Unit) {
        onPlayerActiveChange(true)
        onDispose { onPlayerActiveChange(false) }
    }

    if (showPlaylistDialog) {
        PlaylistDialog(
            playlists = ui.playlists.map { it.id to it.name },
            onPick = { viewModel.addToPlaylist(it); showPlaylistDialog = false },
            onCreate = { viewModel.createPlaylistAndAdd(it); showPlaylistDialog = false },
            onDismiss = { showPlaylistDialog = false }
        )
    }

    // Satu PlayerView dipakai ulang (tidak di-recreate saat toggle fullscreen).
    val playerView = remember {
        PlayerView(context).apply {
            player = viewModel.player
            useController = true
        }
    }

    // Saat PiP, sembunyikan kontrol bawaan PlayerView (sistem kasih kontrol sendiri).
    LaunchedEffect(inPip) {
        playerView.useController = !inPip
        if (inPip) playerView.hideController()
    }

    // Tombol back keluar dari fullscreen dulu (bukan tutup layar).
    BackHandler(enabled = isFullscreen) { isFullscreen = false }

    // Orientasi + system bars mengikuti status fullscreen.
    LaunchedEffect(isFullscreen) {
        val a = activity ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(a.window, a.window.decorView)
        if (isFullscreen) {
            a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    // Kembalikan orientasi/bar saat keluar layar player.
    DisposableEffect(Unit) {
        onDispose {
            activity?.let { a ->
                a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
                WindowCompat.getInsetsController(a.window, a.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hideChrome) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 12.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text("Ztube", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Video surface — fullscreen/PiP mengisi layar, normal 16:9.
        Box(
            modifier = if (hideChrome) {
                Modifier.fillMaxWidth().weight(1f).background(Color.Black)
            } else {
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
            },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { playerView }, modifier = Modifier.fillMaxSize())

            if (ui.loading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(40.dp))
            }
            if (ui.error != null) {
                Text(ui.error!!, color = Color.White, modifier = Modifier.padding(24.dp), textAlign = TextAlign.Center)
            }
            if (isFullscreen) {
                IconButton(
                    onClick = { isFullscreen = false },
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Icon(Icons.Default.FullscreenExit, "Keluar layar penuh", tint = Color.White)
                }
            }
        }

        if (!hideChrome) {
            Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                Text(
                    text = ui.title.ifEmpty { "Memuat…" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.size(4.dp))
                Text(ui.uploader, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(Modifier.size(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ui.qualities.isNotEmpty()) {
                        PickerChip(
                            icon = Icons.Default.HighQuality,
                            text = ui.currentQuality,
                            items = ui.qualities.map { it.label to (it.needsAudio) },
                            onSelectIndex = { viewModel.selectQuality(ui.qualities[it]) },
                            selectedLabel = ui.currentQuality
                        )
                    }
                    if (ui.audioTracks.size > 1) {
                        Spacer(Modifier.width(10.dp))
                        PickerChip(
                            icon = Icons.Default.Translate,
                            text = ui.currentAudio,
                            items = ui.audioTracks.map { it.label to false },
                            onSelectIndex = { viewModel.selectAudio(ui.audioTracks[it]) },
                            selectedLabel = ui.currentAudio
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { viewModel.toggleSave() }) {
                        Icon(
                            if (ui.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            "Simpan",
                            tint = if (ui.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = { showPlaylistDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, "Tambah ke playlist", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, "Layar mengambang", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = { isFullscreen = true }) {
                        Icon(Icons.Default.Fullscreen, "Layar penuh", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    items: List<Pair<String, Boolean>>,   // label, isHd
    selectedLabel: String,
    onSelectIndex: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
            Icon(Icons.Default.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEachIndexed { index, (label, isHd) ->
                DropdownMenuItem(
                    text = { Text(if (isHd) "$label  (HD)" else label) },
                    onClick = {
                        onSelectIndex(index)
                        expanded = false
                    },
                    trailingIcon = {
                        if (label == selectedLabel) {
                            Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PlaylistDialog(
    playlists: List<Pair<Long, String>>,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah ke playlist") },
        text = {
            Column {
                playlists.forEach { (id, name) ->
                    Text(
                        text = name,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(id) }
                            .padding(vertical = 12.dp)
                    )
                }
                if (playlists.isNotEmpty()) HorizontalDivider()
                Spacer(Modifier.size(8.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(newName.trim()) }, enabled = newName.isNotBlank()) {
                Text("Buat & tambah")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
