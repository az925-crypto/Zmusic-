package com.zaaam.Zmusic.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.model.entity.SearchHistoryEntity
import com.zaaam.Zmusic.ui.components.SongItem
import com.zaaam.Zmusic.ui.components.ZmusicLoadingIndicator
import com.zaaam.Zmusic.ui.glass.AmbientBackground
import com.zaaam.Zmusic.ui.glass.BrowseTile
import com.zaaam.Zmusic.ui.glass.GlassAmbientNeutral
import com.zaaam.Zmusic.ui.glass.GlassBorder
import com.zaaam.Zmusic.ui.glass.GlassInk
import com.zaaam.Zmusic.ui.glass.GlassInkDim
import com.zaaam.Zmusic.ui.glass.GlassMarginH
import com.zaaam.Zmusic.ui.glass.GlassRadiusMedium
import com.zaaam.Zmusic.ui.glass.GlassSurface
import com.zaaam.Zmusic.ui.glass.GlassType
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

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onSongClick: (Song, List<Song>) -> Unit,
    onSongLongClick: (Song) -> Unit
) {
    val state   by viewModel.state.collectAsState()
    val query   by viewModel.query.collectAsState()
    val history by viewModel.searchHistory.collectAsState()
    // Liquid Glass: ambient netral (jadi berwarna saat mood/kategori difokuskan)
    val hazeState = remember { HazeState() }

    AmbientBackground(
        sourceColor = GlassAmbientNeutral,
        topCoverage = 0.5f,
        hazeState = hazeState
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // ── Header (transparent di atas ambient, tanpa gradient ungu) ──────
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(
                    start = GlassMarginH, end = GlassMarginH, top = 16.dp, bottom = 4.dp
                )
        ) {
            Text(
                text          = "Cari",
                fontSize      = GlassType.sectionSize,
                fontWeight    = FontWeight.SemiBold,
                color         = GlassInk
            )
        }

        // ── Search bar = GlassSurface + focus aura ─────────────────────────
        var isSearchFocused by remember { mutableStateOf(false) }
        val searchRimColor by animateColorAsState(
            targetValue = if (isSearchFocused) Color(0xFFC47BFF).copy(alpha = 0.65f) else Color.Transparent,
            animationSpec = tween(220),
            label = "search_rim"
        )
        BasicTextField(
            value          = query,
            onValueChange  = { viewModel.onQueryChange(it) },
            singleLine     = true,
            textStyle      = TextStyle(color = GlassInk, fontSize = GlassType.listSize),
            cursorBrush    = SolidColor(BluePrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
            modifier       = Modifier
                .fillMaxWidth()
                .padding(horizontal = GlassMarginH, vertical = 12.dp)
                .onFocusChanged { isSearchFocused = it.isFocused },
            decorationBox  = { innerTextField ->
                GlassSurface(
                    hazeState = hazeState,
                    cornerRadius = GlassRadiusMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, searchRimColor, RoundedCornerShape(GlassRadiusMedium))
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Search, null,
                        tint     = GlassInkDim,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                "Judul, artis, mood...",
                                fontSize = GlassType.listSize,
                                color    = GlassInkDim
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick  = { viewModel.clearSearch() },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Default.Clear, "Bersihkan",
                                tint     = GlassInkDim,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                }
            }
        )

        // ── State Content (transisi geser mulus antar Idle / Loading / Hasil) ──
        val searchSlideEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
        AnimatedContent(
            targetState   = state,
            contentKey    = { it::class.simpleName },
            transitionSpec = {
                val toIdle = targetState is SearchState.Idle
                val offsetFactor = if (toIdle) -1 else 1
                (slideInHorizontally(
                    animationSpec = tween(280, easing = searchSlideEasing),
                    initialOffsetX = { (it / 5) * offsetFactor }
                ) + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = tween(220, easing = searchSlideEasing),
                        targetOffsetX = { -(it / 5) * offsetFactor }
                    ) + fadeOut(tween(160)))
            },
            modifier      = Modifier.weight(1f).fillMaxWidth(),
            label         = "searchState"
        ) { s ->
            when (s) {

            is SearchState.Idle -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 128.dp)
                ) {
                    if (history.isNotEmpty()) {
                        SearchHistorySection(
                            history     = history,
                            onItemClick = { viewModel.searchFromHistory(it.query) },
                            onClearAll  = { viewModel.clearAllHistory() }
                        )
                    }
                    JelajahiGrid(onCategoryClick = { keyword -> viewModel.searchFromHistory(keyword) })
                    Spacer(Modifier.height(8.dp))
                    QuickSearchChipsSection(
                        onChipClick = { keyword -> viewModel.searchFromHistory(keyword) }
                    )
                }
            }

            is SearchState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ZmusicLoadingIndicator(size = 56.dp)
                }
            }

            is SearchState.Success -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Section label
                    Text(
                        text          = "HASIL PENCARIAN",
                        fontSize      = 10.sp,
                        fontWeight    = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp,
                        color         = TextSecondary,
                        modifier      = Modifier.padding(start = 20.dp, bottom = 6.dp)
                    )
                    LazyColumn(contentPadding = PaddingValues(bottom = 128.dp)) {
                        items(s.results, key = { it.id }) { song ->
                            ListRow(
                                title = song.title,
                                subtitle = song.artist,
                                artUrl = song.thumbnailUrl,
                                onClick = { onSongClick(song, s.results) },
                                onLongClick = { onSongLongClick(song) }
                            )
                        }
                    }
                }
            }

            is SearchState.Empty -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    com.zaaam.Zmusic.ui.components.StateDisplay(
                        icon    = Icons.Default.Search,
                        title   = "Tidak ada hasil",
                        message = "Coba kata kunci lain, atau cek ejaan judul lagunya."
                    )
                }
            }

            is SearchState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    com.zaaam.Zmusic.ui.components.StateDisplay(
                        icon        = Icons.Default.Warning,
                        title       = "Pencarian gagal",
                        message     = "Koneksi terputus saat memuat. Cek internetmu lalu coba lagi.",
                        isError     = true,
                        actionLabel = "Coba lagi",
                        onAction    = { viewModel.search(query) }
                    )
                }
            }
            }
        }
    }
    }
}

// ── Grid Jelajahi — Luminous Glass BrowseTile ──────────────────────────────

@Composable
private fun JelajahiGrid(onCategoryClick: (String) -> Unit) {
    data class Cat(
        val label: String,
        val subtitle: String,
        val query: String,
        val bg: Color,
        val icon: ImageVector
    )
    val cats = listOf(
        Cat("Galau",    "Malam & melankolis", "lagu galau indonesia",  Color(0xFFB83BFF), Icons.Default.Nightlight),
        Cat("Fokus",    "Lo-fi & instrumental", "musik fokus belajar", Color(0xFF3898FF), Icons.Default.Headphones),
        Cat("Indo Pop", "Hits tanah air",     "lagu pop indonesia",    Color(0xFFFF7A3D), Icons.Default.LocalFireDepartment),
        Cat("Santai",   "Akustik & kopi",     "lagu santai akustik",   Color(0xFF2ED59B), Icons.Default.Spa)
    )
    Column(modifier = Modifier.padding(horizontal = GlassMarginH)) {
        Text(
            text       = "Jelajahi",
            fontSize   = GlassType.sectionSize,
            fontWeight = FontWeight.SemiBold,
            color      = GlassInk,
            modifier   = Modifier.padding(vertical = 12.dp)
        )
        cats.chunked(2).forEach { rowCats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowCats.forEach { cat ->
                    BrowseTile(
                        title = cat.label,
                        subtitle = cat.subtitle,
                        imageUrl = null,
                        fallbackColor = cat.bg,
                        icon = cat.icon,
                        modifier = Modifier.weight(1f),
                        onClick = { onCategoryClick(cat.query) }
                    )
                }
                if (rowCats.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// ── Pencarian Cepat — Glass Chips ──────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSearchChipsSection(onChipClick: (String) -> Unit) {
    val suggestions = remember {
        listOf(
            "Top Hits Indonesia",
            "Lo-Fi Chill",
            "Indie Senja",
            "Akustik Kafe",
            "Phonk Workout",
            "Nostalgia 2000an",
            "K-Pop Terbaru",
            "Jazz Malam"
        )
    }
    Column(modifier = Modifier.padding(horizontal = GlassMarginH)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Icon(
                Icons.Default.TrendingUp,
                contentDescription = null,
                tint = Color(0xFFC47BFF),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Pencarian Cepat",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = GlassInk
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { chip ->
                Row(
                    modifier = Modifier
                        .glassSpringClickable(pressedScale = 0.94f) { onChipClick(chip) }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.8.dp, GlassBorder, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFFC47BFF).copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = chip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = GlassInk
                    )
                }
            }
        }
    }
}

// ── Riwayat Pencarian — chip style ────────────────────────────────────────────

@Composable
private fun SearchHistorySection(
    history: List<SearchHistoryEntity>,
    onItemClick: (SearchHistoryEntity) -> Unit,
    onClearAll: () -> Unit
) {
    Column {
        // Header section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text          = "TERAKHIR DICARI",
                fontSize      = 10.sp,
                fontWeight    = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                color         = TextSecondary,
                modifier      = Modifier.weight(1f)
            )
            Text(
                text     = "Hapus Semua",
                fontSize = 12.sp,
                color    = BluePrimary.copy(alpha = 0.80f),
                modifier = Modifier
                    .clickable(onClick = onClearAll)
                    .padding(4.dp)
            )
        }

        // Chip scroll horizontal
        LazyRow(
            contentPadding        = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier              = Modifier.padding(bottom = 8.dp)
        ) {
            items(history, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardSurface)
                        .border(0.8.dp, CardBorder, RoundedCornerShape(20.dp))
                        .clickable { onItemClick(item) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.History, null,
                        tint     = TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text     = item.query,
                        fontSize = 12.sp,
                        color    = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
