package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.ui.components.AlbumArt
import dev.chrisbanes.haze.HazeState

/**
 * GlassMiniPlayerBar — platter kecil di atas nav, persist semua layar
 * KECUALI Now Playing full screen. Ikon Material (bukan emoji).
 */
@Composable
fun GlassMiniPlayerBar(
    currentSong: Song,
    isPlaying: Boolean,
    progress: Float,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onBarClick: () -> Unit,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
    onPreviousClick: () -> Unit = {}
) {
    GlassPanel(
        hazeState = hazeState,
        shape = RoundedCornerShape(GlassRadiusLg),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassS8, vertical = GlassS4)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassRadiusLg))
                .clickable(onClick = onBarClick)
                .padding(GlassS8)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AlbumArt(
                    thumbnailUrl = currentSong.thumbnailUrl,
                    size = 40.dp,
                    cornerRadius = GlassRadiusMd
                )
                Spacer(modifier = Modifier.width(GlassS12))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentSong.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = GlassInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassInkDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPreviousClick) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Sebelumnya",
                        tint = GlassInk,
                        modifier = Modifier.size(GlassS24)
                    )
                }
                IconButton(onClick = onPlayPauseClick) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        tint = GlassInk,
                        modifier = Modifier.size(GlassS24)
                    )
                }
                IconButton(onClick = onNextClick) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = GlassInk,
                        modifier = Modifier.size(GlassS24)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = GlassS8)
                    .clip(RoundedCornerShape(GlassRadiusPill)),
                color = GlassInk,
                trackColor = GlassInkDim.copy(alpha = 0.3f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}
