package com.zaaam.Zmusic.ui.mood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.graphicsLayer
import com.zaaam.Zmusic.ui.glass.glassSpringClickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.zaaam.Zmusic.ui.components.ZmusicLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Waves
import com.zaaam.Zmusic.model.Mood
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.ui.components.SongItem
import com.zaaam.Zmusic.ui.glass.AmbientBackground
import com.zaaam.Zmusic.ui.glass.GlassAmbientNeutral
import com.zaaam.Zmusic.ui.glass.GlassInk
import com.zaaam.Zmusic.ui.glass.GlassInkDim
import com.zaaam.Zmusic.ui.theme.MoodGradientColors
import dev.chrisbanes.haze.HazeState

// Warna mood terpusat di ui/theme/MoodColors.kt (dipakai juga oleh StatsScreen)
private val moodColors = MoodGradientColors

private fun moodIcon(iconKey: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (iconKey) {
        "sentiment_happy" -> Icons.Default.SentimentSatisfied
        "sentiment_sad" -> Icons.Default.SentimentDissatisfied
        "bolt" -> Icons.Default.Bolt
        "waves" -> Icons.Default.Waves
        "favorite" -> Icons.Default.Favorite
        "fire" -> Icons.Default.LocalFireDepartment
        else -> Icons.Default.MusicNote
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodScreen(
    viewModel: MoodViewModel,
    onSongClick: (Song, List<Song>, String) -> Unit,
    onSongLongClick: (Song) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val selectedMood by viewModel.selectedMood.collectAsState()
    val hazeState = androidx.compose.runtime.remember { HazeState() }
    val ambientSource = selectedMood?.let { moodColors[it]?.firstOrNull() } ?: GlassAmbientNeutral

    AmbientBackground(
        sourceColor = ambientSource,
        topCoverage = 0.45f,
        hazeState = hazeState
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 128.dp)
        ) {
            // Transparent Header menyatu dengan AmbientBackground
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = "Pilih Mood",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = GlassInk
                    )
                    Text(
                        text = "Hari ini kamu mau dengerin yang gimana?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassInkDim,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(Mood.entries) { mood ->
                        MoodCard(
                            mood = mood,
                            isSelected = selectedMood == mood,
                            onClick = { viewModel.selectMood(mood) }
                        )
                    }
                }
            }

            // Result Section
            when (val s = state) {
                is MoodState.Idle -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Pilih mood di atas untuk mulai",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is MoodState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ZmusicLoadingIndicator(size = 56.dp)
                                Text(
                                    "Nyari lagu yang pas...",
                                    modifier = Modifier.padding(top = 12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is MoodState.Success -> {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(
                                start = 16.dp, top = 20.dp, bottom = 8.dp
                            )
                        ) {
                            Icon(
                                moodIcon(s.mood.iconKey), null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Lagu ${s.mood.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    items(s.songs, key = { it.id }) { song ->
                        SongItem(
                            song = song,
                            onClick = { onSongClick(song, s.songs, s.mood.name) },
                            onLongClick = { onSongLongClick(song) }
                        )
                    }
                }

                is MoodState.Error -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(s.message, color = MaterialTheme.colorScheme.error)
                            Button(
                                onClick = { viewModel.retry() },
                                modifier = Modifier.padding(top = 12.dp)
                            ) { Text("Coba Lagi") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodCard(
    mood: Mood,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = moodColors[mood] ?: listOf(Color.Gray, Color.DarkGray)
    val contentTint = if (mood == Mood.HAPPY) Color(0xFF1E1600) else Color.White.copy(alpha = 0.94f)
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "mood_card_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(200),
        label = "mood_card_border"
    )

    Card(
        modifier = Modifier
            .height(64.dp)
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .glassSpringClickable(pressedScale = 0.93f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 6.dp else 2.dp
        ),
        border = BorderStroke(if (isSelected) 2.dp else 0.8.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    moodIcon(mood.iconKey), null,
                    tint = contentTint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = mood.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentTint
                )
            }
        }
    }
}
