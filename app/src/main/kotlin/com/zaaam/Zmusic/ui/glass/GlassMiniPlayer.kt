package com.zaaam.Zmusic.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.ui.components.AlbumArt
import dev.chrisbanes.haze.HazeState

private val MiniPlayerSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * GlassMiniPlayerBar — platter kecil di atas nav dengan swipe kiri/kanan ganti lagu
 * dan transisi geser mulus mengikuti arah swipe.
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
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 64.dp.toPx() }
    val maxDragPx = with(density) { 96.dp.toPx() }

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) } // +1 = next, -1 = previous

    val animatedDragX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = if (isDragging > 0) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "mini_drag_x"
    )

    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "mini_progress"
    )

    GlassPanel(
        hazeState = hazeState,
        shape = RoundedCornerShape(GlassRadiusLg),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassS8, vertical = GlassS4)
            .pointerInput(currentSong.id) {
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = 1 },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX = (dragOffsetX + dragAmount * 0.72f).coerceIn(-maxDragPx, maxDragPx)
                    },
                    onDragEnd = {
                        when {
                            dragOffsetX <= -swipeThresholdPx -> {
                                slideDirection = 1
                                onNextClick()
                            }
                            dragOffsetX >= swipeThresholdPx -> {
                                slideDirection = -1
                                onPreviousClick()
                            }
                        }
                        isDragging = 0
                        dragOffsetX = 0f
                    },
                    onDragCancel = {
                        isDragging = 0
                        dragOffsetX = 0f
                    }
                )
            }
            .glassSpringClickable(pressedScale = 0.98f, onClick = onBarClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassRadiusLg))
                .padding(GlassS8)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = currentSong,
                    contentKey = { it.id },
                    transitionSpec = {
                        val dir = slideDirection
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = MiniPlayerSlideEasing),
                            initialOffsetX = { (it / 3) * dir }
                        ) + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(220, easing = MiniPlayerSlideEasing),
                                targetOffsetX = { -(it / 3) * dir }
                            ) + fadeOut(tween(160)))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            translationX = animatedDragX
                        },
                    label = "mini_song_slide"
                ) { song ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AlbumArt(
                            thumbnailUrl = song.thumbnailUrl,
                            size = 40.dp,
                            cornerRadius = GlassRadiusMd
                        )
                        Spacer(modifier = Modifier.width(GlassS12))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = GlassInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = GlassInkDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = {
                    slideDirection = -1
                    onPreviousClick()
                }) {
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
                IconButton(onClick = {
                    slideDirection = 1
                    onNextClick()
                }) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = GlassInk,
                        modifier = Modifier.size(GlassS24)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { smoothProgress },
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
