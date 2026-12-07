package com.zaaam.Zmusic.ui.library

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.model.entity.PlaylistEntity
import com.zaaam.Zmusic.ui.components.AlbumArt
import com.zaaam.Zmusic.ui.components.GlassCard
import com.zaaam.Zmusic.ui.components.ZmusicLoadingIndicator
import com.zaaam.Zmusic.ui.glass.AmbientBackground
import com.zaaam.Zmusic.ui.glass.GlassAmbientNeutral
import com.zaaam.Zmusic.ui.glass.GlassBorder
import com.zaaam.Zmusic.ui.glass.GlassPanel
import com.zaaam.Zmusic.ui.glass.ListRow
import com.zaaam.Zmusic.ui.glass.glassSpringClickable
import dev.chrisbanes.haze.HazeState

// ── Design tokens — alias ke ZmusicTheme (sumber kebenaran tunggal) ────────────
// Nilai TIDAK berubah; sebelumnya hardcode duplikat dari token tema.
private val ScreenBg      = com.zaaam.Zmusic.ui.theme.Bg0
private val CardSurface   = com.zaaam.Zmusic.ui.theme.Bg2
private val CardBorder    = com.zaaam.Zmusic.ui.theme.GlassBorderColor
private val TextPrimary   = com.zaaam.Zmusic.ui.theme.TextPrimary
private val TextSecondary = com.zaaam.Zmusic.ui.theme.TextMuted
private val BluePrimary   = com.zaaam.Zmusic.ui.theme.AccentMagenta

// Gradien variatif senada palet aksen (amber→magenta→violet→cyan→green)
private val coverGradients = listOf(
    Brush.linearGradient(listOf(Color(0xFFFF5F6D), Color(0xFFFFC371))),
    Brush.linearGradient(listOf(Color(0xFF7F5AF0), Color(0xFFFF4D8D))),
    Brush.linearGradient(listOf(Color(0xFF2CCCFF), Color(0xFFB66BFF))),
    Brush.linearGradient(listOf(Color(0xFF43E97B), Color(0xFF38F9D7))),
)

private val LibrarySlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onPlaylistClick: (Long) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onNavigateToSmartPlaylist: () -> Unit = {}
) {
    val context         = LocalContext.current
    val playlists       by viewModel.playlists.collectAsState()
    val downloadedSongs by viewModel.downloadedSongs.collectAsState()
    var showCreateDialog    by remember { mutableStateOf(false) }
    var newPlaylistName     by remember { mutableStateOf("") }
    val pagerState          = rememberPagerState(pageCount = { 3 })
    val coroutineScope      = rememberCoroutineScope()
    val selectedTab         = pagerState.currentPage
    var fabExpanded         by remember { mutableStateOf(false) }
    var showJsonIoDialog    by remember { mutableStateOf(false) }
    var showExportPicker    by remember { mutableStateOf(false) }   // dialog pilih playlist
    var showSpotifyDialog   by remember { mutableStateOf(false) }
    var spotifyInput        by remember { mutableStateOf("") }
    val spotifyImportState  by viewModel.spotifyImportState.collectAsState()

    LaunchedEffect(selectedTab) {
        if (selectedTab != 0) fabExpanded = false
    }

    // ── File picker untuk Import ───────────────────────────────────────────
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importPlaylist(context, it) } }
    // Liquid Glass: ambient dari playlist terakhir (netral kalau kosong)
    val hazeState = remember { HazeState() }

    // ── Collect events dari ViewModel ──────────────────────────────────────
    LaunchedEffect(Unit) {
        viewModel.exportIntent.collect { intent -> context.startActivity(intent) }
    }
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        AmbientBackground(
            sourceColor = GlassAmbientNeutral,
            topCoverage = 0.5f,
            hazeState = hazeState
        ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Header ─────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(
                        start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp
                    )
            ) {
                Text(
                    text       = "Koleksi",
                    fontSize   = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color      = TextPrimary,
                    letterSpacing = (-0.3).sp
                )
                val subtitle = buildString {
                    if (playlists.isNotEmpty()) append("${playlists.size} playlist")
                    if (playlists.isNotEmpty() && downloadedSongs.isNotEmpty()) append(" · ")
                    if (downloadedSongs.isNotEmpty()) append("${downloadedSongs.size} tersimpan")
                    if (isEmpty()) append("Koleksi musikmu")
                }
                Text(
                    text     = subtitle,
                    fontSize = 13.sp,
                    color    = TextSecondary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            // ── Segmented control = GlassPanel pill dengan indikator geser mulus ──
            val tabs = remember { listOf("Playlist", "Tersimpan", "Smart") }
            GlassPanel(
                hazeState = hazeState,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(4.dp)
                ) {
                    val segmentWidth = maxWidth / tabs.size
                    val pageProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (tabs.size - 1).toFloat())

                    // Kapsul aktif yang ikut bergeser 60fps mengikuti tap & swipe jari
                    Box(
                        modifier = Modifier
                            .offset(x = segmentWidth * pageProgress)
                            .width(segmentWidth)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(TextPrimary)
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        tabs.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) ScreenBg else TextSecondary,
                                animationSpec = tween(200),
                                label = "lib_tab_text_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(
                                                page = index,
                                                animationSpec = tween(
                                                    durationMillis = 300,
                                                    easing = LibrarySlideEasing
                                                )
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text       = title,
                                        fontSize   = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color      = textColor
                                    )
                                    if (index == 1 && downloadedSongs.isNotEmpty()) {
                                        Spacer(Modifier.width(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) ScreenBg.copy(alpha = 0.16f)
                                                    else BluePrimary.copy(alpha = 0.18f)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text       = "${downloadedSongs.size}",
                                                fontSize   = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color      = if (isSelected) ScreenBg else BluePrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Tab Content: HorizontalPager geser kiri/kanan mulus ────────
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> Column(modifier = Modifier.fillMaxSize()) {
                        if (playlists.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                playlists.take(2).forEachIndexed { i, pinned ->
                                    GlassPanel(
                                        hazeState = hazeState,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .glassSpringClickable { onPlaylistClick(pinned.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(coverGradients[i % coverGradients.size]),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.92f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text       = pinned.name,
                                                fontSize   = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color      = TextPrimary,
                                                maxLines   = 1,
                                                overflow   = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (playlists.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        PlaylistTab(
                            playlists        = playlists,
                            hazeState        = hazeState,
                            onPlaylistClick  = onPlaylistClick,
                            onDeletePlaylist = { viewModel.deletePlaylist(it) }
                        )
                    }
                    1 -> DownloadedTab(
                        songs            = downloadedSongs,
                        onSongClick      = { song -> onSongClick(song, downloadedSongs) },
                        onSongLongClick  = onSongLongClick,
                        onDeleteDownload = { viewModel.deleteDownload(it) }
                    )
                    2 -> SmartPlaylistEntryTab(
                        onNavigate = onNavigateToSmartPlaylist
                    )
                }
            }
        }

        // ── Dim backdrop saat + Speed-Dial terbuka ───────────────────────
        AnimatedVisibility(
            visible = selectedTab == 0 && fabExpanded,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { fabExpanded = false }
            )
        }

        // ── Unified + Glass Speed-Dial FAB (animasi mulus saat pindah tab) ─
        AnimatedVisibility(
            visible = selectedTab == 0,
            enter = scaleIn(
                initialScale = 0.7f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(180)),
            exit = scaleOut(
                targetScale = 0.7f,
                animationSpec = tween(160)
            ) + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 108.dp)
                .navigationBarsPadding()
        ) {
            val fabRotation by animateFloatAsState(
                targetValue = if (fabExpanded) 45f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "fab_rotation"
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                AnimatedVisibility(
                    visible = fabExpanded,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 2 } + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(tween(130)) + slideOutVertically(tween(130)) { it / 3 } + scaleOut(targetScale = 0.9f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        SpeedDialGlassPill(
                            hazeState = hazeState,
                            icon = Icons.Default.LibraryMusic,
                            iconTint = Color(0xFF1ED760),
                            badgeColor = Color(0xFF1DB954).copy(alpha = 0.22f),
                            title = "Import dari Spotify",
                            subtitle = "Playlist, album, atau lagu",
                            onClick = {
                                fabExpanded = false
                                viewModel.resetSpotifyImportState()
                                showSpotifyDialog = true
                            }
                        )
                        SpeedDialGlassPill(
                            hazeState = hazeState,
                            icon = Icons.Default.PlaylistAdd,
                            iconTint = Color(0xFFFF7EB3),
                            badgeColor = Color(0xFFFF4D8D).copy(alpha = 0.22f),
                            title = "Buat Playlist Baru",
                            subtitle = "Susun koleksi sendiri",
                            onClick = {
                                fabExpanded = false
                                showCreateDialog = true
                            }
                        )
                        SpeedDialGlassPill(
                            hazeState = hazeState,
                            icon = Icons.Default.ImportExport,
                            iconTint = Color(0xFFC47BFF),
                            badgeColor = Color(0xFF9B4DFF).copy(alpha = 0.22f),
                            title = "Import / Export JSON",
                            subtitle = "Cadangkan atau pulihkan",
                            onClick = {
                                fabExpanded = false
                                showJsonIoDialog = true
                            }
                        )
                    }
                }

                // Main + Glass FAB (rotates 45° to × with spring rebound)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .glassSpringClickable(pressedScale = 0.90f) { fabExpanded = !fabExpanded }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFB64BFF), Color(0xFFFF4D8D))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (fabExpanded) "Tutup menu" else "Tambah atau Import",
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { rotationZ = fabRotation }
                    )
                }
            }
        }

        // ── Frosted Liquid Glass Sheet: Import dari Spotify (slide dari bawah) ──
        val isImporting = spotifyImportState is SpotifyImportUiState.Importing
        AnimatedVisibility(
            visible = showSpotifyDialog,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!isImporting) {
                            showSpotifyDialog = false
                            viewModel.resetSpotifyImportState()
                        }
                    }
            )
        }
        AnimatedVisibility(
            visible = showSpotifyDialog,
            enter = slideInVertically(
                animationSpec = tween(320, easing = LibrarySlideEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(250, easing = LibrarySlideEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            GlassPanel(
                hazeState = hazeState,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = Color(0xFF14111D).copy(alpha = 0.88f),
                borderColor = Color.White.copy(alpha = 0.16f),
                borderWidth = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click inside sheet */ }
            ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Drag handle pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f))
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1DB954).copy(alpha = 0.20f))
                                    .border(0.8.dp, Color(0xFF1ED760).copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.LibraryMusic,
                                    contentDescription = null,
                                    tint = Color(0xFF1ED760),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Import dari Spotify",
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Tempel link atau URI playlist, album, atau lagu publik",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = spotifyInput,
                            onValueChange = { spotifyInput = it },
                            enabled = !isImporting,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = {
                                Text(
                                    "https://open.spotify.com/playlist/...",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF1ED760),
                                unfocusedBorderColor = GlassBorder,
                                cursorColor = Color(0xFF1ED760),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (val st = spotifyImportState) {
                            is SpotifyImportUiState.Importing -> {
                                val fraction = if (st.total > 0) (st.done.toFloat() / st.total).coerceIn(0f, 1f) else 0f
                                val animatedFraction by animateFloatAsState(
                                    targetValue = fraction,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                                    label = "spotify_progress"
                                )
                                val label = if (st.total > 0) {
                                    "Mencocokkan ${st.done}/${st.total} lagu${if (st.playlistName.isNotBlank()) " · ${st.playlistName}" else ""}..."
                                } else {
                                    "Mengambil data dari Spotify..."
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ZmusicLoadingIndicator(size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF1ED760),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.10f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (st.total > 0) animatedFraction.coerceAtLeast(0.06f) else 0.35f)
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(Color(0xFF1DB954), Color(0xFFB64BFF))
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            is SpotifyImportUiState.Error -> {
                                Text(
                                    text = st.message,
                                    fontSize = 12.sp,
                                    color = Color(0xFFFF6B8A)
                                )
                            }
                            else -> {}
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .glassSpringClickable {
                                        if (isImporting) {
                                            viewModel.cancelSpotifyImport()
                                        } else {
                                            showSpotifyDialog = false
                                            viewModel.resetSpotifyImportState()
                                        }
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, GlassBorder, RoundedCornerShape(14.dp))
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isImporting) "Batalkan" else "Tutup",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (!isImporting) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .glassSpringClickable {
                                            viewModel.importFromSpotify(spotifyInput) {
                                                spotifyInput = ""
                                                showSpotifyDialog = false
                                            }
                                        }
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF1ED760), Color(0xFF16A34A))
                                            )
                                        )
                                        .padding(vertical = 13.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Import Sekarang",
                                        color = Color(0xFF07130B),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
        }

        // ── Dialog Import / Export JSON ──────────────────────────────────
        if (showJsonIoDialog) {
            AlertDialog(
                onDismissRequest = { showJsonIoDialog = false },
                containerColor = Color(0xFF181424),
                title = {
                    Text("Import / Export JSON", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSpringClickable {
                                    showJsonIoDialog = false
                                    showExportPicker = true
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.8.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Upload, null, tint = BluePrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Export Playlist ke JSON", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Bagikan atau cadangkan daftar lagu", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSpringClickable {
                                    showJsonIoDialog = false
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.8.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Download, null, tint = Color(0xFFC47BFF), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Import Playlist dari JSON", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Pulihkan dari file cadangan JSON", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showJsonIoDialog = false }) {
                        Text("Tutup", color = TextSecondary)
                    }
                }
            )
        }

        // ── Dialog Pilih Playlist untuk Export ────────────────────────────
        if (showExportPicker) {
            if (playlists.isEmpty()) {
                // Tidak ada playlist — langsung toast
                LaunchedEffect(Unit) {
                    Toast.makeText(context, "Belum ada playlist untuk di-export", Toast.LENGTH_SHORT).show()
                    showExportPicker = false
                }
            } else {
                AlertDialog(
                    onDismissRequest = { showExportPicker = false },
                    containerColor   = Color(0xFF1E1828),
                    title = {
                        Text("Pilih Playlist", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Playlist mana yang ingin di-export?",
                                fontSize = 13.sp,
                                color    = TextSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            playlists.forEach { playlist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .border(0.8.dp, CardBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            showExportPicker = false
                                            viewModel.exportPlaylist(context, playlist.id)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.MusicNote, null,
                                        tint     = BluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text      = playlist.name,
                                        fontSize  = 14.sp,
                                        color     = TextPrimary,
                                        maxLines  = 1,
                                        overflow  = TextOverflow.Ellipsis,
                                        modifier  = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showExportPicker = false }) {
                            Text("Batal", color = TextSecondary)
                        }
                    }
                )
            }
        }
        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false; newPlaylistName = "" },
                containerColor   = Color(0xFF1E1828),
                title = {
                    Text(
                        "Buat Playlist Baru",
                        color      = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    OutlinedTextField(
                        value         = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label         = { Text("Nama Playlist") },
                        singleLine    = true,
                        shape         = RoundedCornerShape(12.dp),
                        colors        = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = BluePrimary,
                            unfocusedBorderColor = CardBorder,
                            focusedLabelColor    = BluePrimary,
                            cursorColor          = BluePrimary,
                            focusedTextColor     = TextPrimary,
                            unfocusedTextColor   = TextPrimary
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.createPlaylist(newPlaylistName)
                        showCreateDialog = false
                        newPlaylistName  = ""
                    }) {
                        Text("Buat", color = BluePrimary, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showCreateDialog = false
                        newPlaylistName  = ""
                    }) {
                        Text("Batal", color = TextSecondary)
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun SpeedDialGlassPill(
    hazeState: HazeState,
    icon: ImageVector,
    iconTint: Color,
    badgeColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GlassPanel(
        hazeState = hazeState,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color(0xFF181426).copy(alpha = 0.86f),
        borderColor = Color.White.copy(alpha = 0.18f),
        borderWidth = 0.9.dp,
        modifier = Modifier.glassSpringClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(0.8.dp, iconTint.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

// ── Tab Playlist ───────────────────────────────────────────────────────────────

@Composable
private fun PlaylistTab(
    playlists: List<PlaylistEntity>,
    hazeState: HazeState,
    onPlaylistClick: (Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    if (playlists.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            com.zaaam.Zmusic.ui.components.StateDisplay(
                icon    = Icons.Default.PlaylistPlay,
                title   = "Belum ada playlist",
                message = "Kumpulkan lagu favoritmu — tap + di kanan bawah untuk membuat atau import dari Spotify."
            )
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(
                start  = 16.dp,
                end    = 16.dp,
                top    = 4.dp,
                bottom = 96.dp   // ruang untuk FAB
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(playlists, key = { _, pl -> pl.id }) { index, playlist ->
                var showMenu by remember { mutableStateOf(false) }

                GlassPanel(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSpringClickable(pressedScale = 0.97f) { onPlaylistClick(playlist.id) }
                ) {
                    Row(
                        modifier          = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cover gradient
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(coverGradients[index % coverGradients.size]),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote, null,
                                tint     = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text      = playlist.name,
                                fontSize  = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color     = TextPrimary,
                                maxLines  = 1,
                                overflow  = TextOverflow.Ellipsis
                            )
                            Text(
                                text     = "Playlist",
                                fontSize = 11.sp,
                                color    = TextSecondary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        // 3-dot menu
                        Box {
                            IconButton(
                                onClick  = { showMenu = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert, "Menu",
                                    tint     = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded          = showMenu,
                                onDismissRequest  = { showMenu = false },
                                containerColor    = Color(0xFF1A2030)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Hapus Playlist",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Delete, null,
                                            tint     = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onDeletePlaylist(playlist.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Tab Tersimpan ─────────────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DownloadedTab(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onDeleteDownload: (Song) -> Unit
) {
    if (songs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            com.zaaam.Zmusic.ui.components.StateDisplay(
                icon    = Icons.Default.DownloadDone,
                title   = "Belum ada lagu tersimpan",
                message = "Unduh lagu dari halaman Player untuk didengarkan secara offline."
            )
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 128.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(songs, key = { it.id }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onSongClick(song) },
                            onLongClick = { onSongLongClick(song) }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArt(thumbnailUrl = song.thumbnailUrl, size = 46.dp)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text       = song.title,
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color      = TextPrimary,
                            maxLines   = 1,
                            overflow   = TextOverflow.Ellipsis
                        )
                        Text(
                            text     = song.artist,
                            fontSize = 11.sp,
                            color    = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    // Badge offline
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BluePrimary.copy(alpha = 0.12f))
                            .border(0.5.dp, BluePrimary.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text          = "OFFLINE",
                            fontSize      = 9.sp,
                            fontWeight    = FontWeight.Bold,
                            color         = BluePrimary,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick  = { onDeleteDownload(song) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete, "Hapus Download",
                            tint     = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── Tab Smart Playlist entry ──────────────────────────────────────────────────

@Composable
private fun SmartPlaylistEntryTab(onNavigate: () -> Unit) {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                    .background(BluePrimary.copy(alpha = 0.12f))
                    .border(1.dp, BluePrimary.copy(alpha = 0.25f), androidx.compose.foundation.shape.RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AutoAwesome, null,
                    tint = BluePrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Smart Playlist",
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Playlist yang dibuat otomatis dari histori dengaran kamu — Top Picks, Mood Mix, dan Recent Faves.",
                fontSize  = 13.sp,
                color     = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onNavigate,
                shape   = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                colors  = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lihat Smart Playlist", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
