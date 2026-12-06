package com.zaaam.Zmusic.ui.search

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.model.entity.SearchHistoryEntity
import com.zaaam.Zmusic.ui.components.SongItem
import com.zaaam.Zmusic.ui.glass.AmbientBackground
import com.zaaam.Zmusic.ui.glass.BrowseTile
import com.zaaam.Zmusic.ui.glass.GlassAmbientNeutral
import com.zaaam.Zmusic.ui.glass.GlassInk
import com.zaaam.Zmusic.ui.glass.GlassInkDim
import com.zaaam.Zmusic.ui.glass.GlassMarginH
import com.zaaam.Zmusic.ui.glass.GlassRadiusMedium
import com.zaaam.Zmusic.ui.glass.GlassSurface
import com.zaaam.Zmusic.ui.glass.GlassType
import com.zaaam.Zmusic.ui.glass.ListRow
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

        // ── Search bar = GlassSurface corner Medium ────────────────────────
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
                .padding(horizontal = GlassMarginH, vertical = 12.dp),
            decorationBox  = { innerTextField ->
                GlassSurface(
                    hazeState = hazeState,
                    cornerRadius = GlassRadiusMedium,
                    modifier = Modifier.fillMaxWidth()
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

        // ── State Content ──────────────────────────────────────────────────
        // Crossfade: perpindahan loading → hasil/empty/error nggak lagi nyentak.
        Crossfade(
            targetState   = state,
            animationSpec = tween(250),
            modifier      = Modifier.weight(1f).fillMaxWidth(),
            label         = "searchState"
        ) { s ->
            when (s) {

            is SearchState.Idle -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (history.isNotEmpty()) {
                        SearchHistorySection(
                            history     = history,
                            onItemClick = { viewModel.searchFromHistory(it.query) },
                            onClearAll  = { viewModel.clearAllHistory() }
                        )
                    }
                    // ── Grid "Jelajahi" (gaya mockup) — tap = cari kategori ─
                    JelajahiGrid(onCategoryClick = { keyword -> viewModel.searchFromHistory(keyword) })
                }
            }

            is SearchState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color            = BluePrimary,
                        strokeWidth      = 2.dp,
                        modifier         = Modifier.size(36.dp)
                    )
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

// ── Grid Jelajahi — BrowseTile 16:10 full-bleed (tanpa blob) ───────────────

@Composable
private fun JelajahiGrid(onCategoryClick: (String) -> Unit) {
    data class Cat(val label: String, val query: String, val bg: Color)
    val cats = listOf(
        Cat("Galau",    "lagu galau indonesia",  Color(0xFF3A1F3D)),
        Cat("Fokus",    "musik fokus belajar",   Color(0xFF1F2B3D)),
        Cat("Indo Pop", "lagu pop indonesia",    Color(0xFF3D2E1F)),
        Cat("Santai",   "lagu santai akustik",   Color(0xFF1F3D2E))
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
                        imageUrl = null,
                        fallbackColor = cat.bg,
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
