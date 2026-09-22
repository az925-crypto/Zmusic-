package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ProgressRing — ring melingkar (bukan bar lurus) untuk achievement.
 * Canvas/drawArc, warna dari token ambient ([color]).
 */
@Composable
fun ProgressRing(
    percent: Float,
    modifier: Modifier = Modifier,
    color: Color = GlassInk,
    trackColor: Color = Color.White.copy(alpha = 0.18f),
    size: Dp = 44.dp,
    stroke: Dp = 5.dp
) {
    val sweep = (percent.coerceIn(0f, 1f)) * 360f
    Canvas(modifier = modifier.size(size)) {
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            style = Stroke(width = stroke.toPx(), cap = StrokeCap.Round)
        )
    }
}
