package com.zaaam.Ztube.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.zaaam.Ztube.model.AudioTrackOption
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.ui.LocalIsInPip
import com.zaaam.Ztube.ui.components.VideoItem
import com.zaaam.Ztube.ui.theme.GradientAccent
import com.zaaam.Ztube.ui.theme.TextFaint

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
    onPlayerActiveChange: (Boolean) -> Unit = {},
    onVideoClick: (String) -> Unit = {},
    onChannelClick: (String) -> Unit = {}
) {
    val ui by viewModel.ui.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    val inPip = LocalIsInPip.current
    var isFullscreen by remember { mutableStateOf(false) }
    val hideChrome = isFullscreen || inPip
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var commentsOpen by remember { mutableStateOf(false) }   // komentar default TERTUTUP (ala YouTube)

    // Tandai layar Player aktif (buat auto-PiP saat pindah app).
    DisposableEffect(Unit) {
        onPlayerActiveChange(true)
        onDispose { onPlayerActiveChange(false) }
    }

    // Autoplay: pas video habis & toggle on → putar video terkait berikutnya.
    LaunchedEffect(Unit) {
        viewModel.autoPlayNext.collect { nextId -> onVideoClick(nextId) }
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

            // Gesture: double-tap KIRI = mundur 5 dtk, KANAN = maju 5 dtk.
            // Single-tap = toggle kontrol. Sisakan strip TENGAH (play/pause) & BAWAH
            // (seekbar) bebas biar kontrol bawaan tetap bisa dipakai.
            Row(Modifier.matchParentSize().padding(bottom = 64.dp)) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { viewModel.seekBy(-5000) },
                            onTap = { if (playerView.isControllerFullyVisible) playerView.hideController() else playerView.showController() }
                        )
                    }
                )
                Spacer(Modifier.width(80.dp).fillMaxHeight())   // tengah: area play/pause
                Box(
                    Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { viewModel.seekBy(5000) },
                            onTap = { if (playerView.isControllerFullyVisible) playerView.hideController() else playerView.showController() }
                        )
                    }
                )
            }

            // Tombol layar penuh di pojok kanan-bawah (saat belum fullscreen).
            if (!isFullscreen) {
                IconButton(
                    onClick = { isFullscreen = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, "Layar penuh", tint = Color.White)
                }
            }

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
            LazyColumn(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                // Judul + meta (views · waktu)
                item {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
                        Text(
                            ui.title.ifEmpty { "Memuat…" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(watchMeta(ui.viewCount, ui.uploadedText), style = MaterialTheme.typography.bodySmall, color = TextFaint)
                    }
                }
                // Chip kualitas + audio
                if (ui.qualities.isNotEmpty() || ui.audioTracks.size > 1) {
                    item {
                        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (ui.qualities.isNotEmpty()) {
                                PickerChip(Icons.Default.HighQuality, ui.currentQuality, ui.qualities.map { it.label to it.needsAudio }, ui.currentQuality) { viewModel.selectQuality(ui.qualities[it]) }
                            }
                            if (ui.audioTracks.size > 1) {
                                Spacer(Modifier.width(10.dp))
                                PickerChip(Icons.Default.Translate, ui.currentAudio, ui.audioTracks.map { it.label to false }, ui.currentAudio) { viewModel.selectAudio(ui.audioTracks[it]) }
                            }
                        }
                    }
                }
                // Channel row + Subscribe (fungsional, langganan lokal)
                item {
                    ChannelRow(
                        uploader = ui.uploader,
                        avatarUrl = ui.uploaderAvatarUrl,
                        subs = ui.subscriberCount,
                        subscribed = ui.isSubscribed,
                        canSubscribe = ui.uploaderUrl != null,
                        onSubscribe = { viewModel.toggleSubscribe() },
                        onChannelClick = { ui.uploaderUrl?.let(onChannelClick) }
                    )
                }
                // Action pills
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionPill(if (ui.isLiked) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt, "Suka", ui.isLiked) { viewModel.toggleLike() }
                        ActionPill(if (ui.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, if (ui.isSaved) "Tersimpan" else "Simpan", ui.isSaved) { viewModel.toggleSave() }
                        ActionPill(Icons.Default.Share, "Bagikan") { shareVideo(context, ui.videoId, ui.title) }
                        ActionPill(Icons.AutoMirrored.Filled.PlaylistAdd, "Playlist") { showPlaylistDialog = true }
                        ActionPill(Icons.Default.Download, "Unduh") { Toast.makeText(context, "Unduh offline segera hadir", Toast.LENGTH_SHORT).show() }
                        ActionPill(Icons.Default.PictureInPictureAlt, "Mini") { onEnterPip() }
                        ActionPill(Icons.Default.Fullscreen, "Penuh") { isFullscreen = true }
                    }
                }
                // Komentar (baca saja) — default TERTUTUP, tap header buat buka/tutup.
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                commentsOpen = !commentsOpen
                                if (commentsOpen) viewModel.loadComments()   // load lazy saat dibuka
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Komentar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(Modifier.weight(1f))
                            Icon(
                                if (commentsOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (commentsOpen) "Tutup komentar" else "Buka komentar",
                                tint = TextFaint
                            )
                        }
                        if (commentsOpen) {
                            when {
                                ui.commentsLoading -> Text("Memuat komentar…", style = MaterialTheme.typography.bodySmall, color = TextFaint, modifier = Modifier.padding(top = 8.dp))
                                ui.comments.isEmpty() -> Text("Komentar tidak tersedia.", style = MaterialTheme.typography.bodySmall, color = TextFaint, modifier = Modifier.padding(top = 8.dp))
                                else -> ui.comments.take(20).forEach { c -> CommentRow(c) }
                            }
                        }
                    }
                }
                // Autoplay + Selanjutnya
                if (ui.related.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                            Text("Selanjutnya", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                            Text("Putar otomatis", style = MaterialTheme.typography.bodySmall, color = TextFaint)
                            Spacer(Modifier.width(6.dp))
                            Switch(checked = ui.autoplay, onCheckedChange = { viewModel.setAutoplay(it) }, colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary))
                        }
                    }
                    items(ui.related, key = { it.id }) { rv ->
                        VideoItem(rv) { onVideoClick(rv.id) }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ChannelRow(
    uploader: String,
    avatarUrl: String?,
    subs: Long,
    subscribed: Boolean,
    canSubscribe: Boolean,
    onSubscribe: () -> Unit,
    onChannelClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canSubscribe, onClick = onChannelClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (avatarUrl != null) {
            AsyncImage(avatarUrl, uploader, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        } else {
            Box(Modifier.size(40.dp).clip(CircleShape).background(GradientAccent))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(uploader, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = formatSubs(subs)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = TextFaint)
        }
        if (canSubscribe) {
            if (subscribed) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onSubscribe).padding(horizontal = 16.dp, vertical = 9.dp)
                ) { Text("Langganan ✓", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.labelLarge) }
            } else {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(GradientAccent)
                        .clickable(onClick = onSubscribe).padding(horizontal = 18.dp, vertical = 9.dp)
                ) { Text("Subscribe", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun CommentRow(c: com.zaaam.Ztube.model.Comment) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (c.authorAvatarUrl != null) {
            AsyncImage(c.authorAvatarUrl, c.author, contentScale = ContentScale.Crop, modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        } else {
            Box(Modifier.size(32.dp).clip(CircleShape).background(GradientAccent))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                buildString {
                    append(c.author)
                    c.time?.takeIf { it.isNotBlank() }?.let { append("  ·  $it") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextFaint
            )
            Text(c.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 2.dp))
            if (c.likeCount > 0) {
                Text("👍 ${c.likeCount}", style = MaterialTheme.typography.bodySmall, color = TextFaint, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
private fun ActionPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean = false, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Icon(icon, null, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
    }
}

private fun shareVideo(context: android.content.Context, videoId: String, title: String) {
    if (videoId.isBlank()) return
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, "$title\nhttps://youtu.be/$videoId")
    }
    context.startActivity(android.content.Intent.createChooser(intent, "Bagikan via"))
}

private fun watchMeta(viewCount: Long, uploaded: String?): String {
    val parts = mutableListOf<String>()
    if (viewCount >= 0) {
        val v = when {
            viewCount >= 1_000_000_000 -> "%.1f M".format(viewCount / 1_000_000_000.0)
            viewCount >= 1_000_000 -> "${viewCount / 1_000_000} jt"
            viewCount >= 1_000 -> "${viewCount / 1_000} rb"
            else -> "$viewCount"
        }
        parts.add("$v x ditonton")
    }
    uploaded?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    return if (parts.isEmpty()) "" else parts.joinToString(" · ")
}

private fun formatSubs(n: Long): String? {
    if (n < 0) return null
    val v = when {
        n >= 1_000_000_000 -> "%.1f M".format(n / 1_000_000_000.0)
        n >= 1_000_000 -> "${n / 1_000_000} jt"
        n >= 1_000 -> "${n / 1_000} rb"
        else -> "$n"
    }
    return "$v subscriber"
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
