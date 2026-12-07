package com.zaaam.Zmusic.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val EaseOutRibbon = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseInRibbon = CubicBezierEasing(0.64f, 0f, 0.78f, 0f)
private val EaseInOutRibbon = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

private fun clampedProgress(
    frame: Float,
    start: Float,
    end: Float,
    easing: CubicBezierEasing
): Float {
    if (frame <= start) return 0f
    if (frame >= end) return 1f
    val t = ((frame - start) / (end - start)).coerceIn(0f, 1f)
    return easing.transform(t)
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

private class ZLogoPaths {
    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

    // Part 1: Garis Atas
    val topOuter = parse("M 112 120 C 122 97, 140 85, 168 85 L 274 85 C 284 85, 290 90, 290 96 C 290 103, 284 107, 274 107 L 154 107 C 134 107, 121 112, 112 120 Z")
    val topPill = parse("M 333 85 C 348 85, 358 90, 358 95 C 358 100, 348 105, 333 105 C 318 105, 309 100, 309 95 C 309 90, 318 85, 333 85 Z")
    val topInner = parse("M 105 144 C 105 130, 118 122, 138 122 L 266 122 C 287 122, 300 132, 300 144 C 300 154, 290 164, 268 179 C 270 167, 263 161, 246 161 L 128 161 C 113 161, 105 154, 105 144 Z")
    val topInnerRim = parse("M 134 125 L 264 125 C 283 125, 295 133, 295 144 C 295 150, 291 155, 285 160 C 290 153, 291 146, 287 139 C 283 132, 274 129, 262 129 L 134 129 Z")

    // Part 2: Diagonal Tengah
    val midUpper = parse("M 378 100 C 392 108, 395 123, 381 138 C 362 156, 326 177, 276 207 C 242 227, 212 246, 186 260 C 204 240, 232 214, 264 190 C 306 160, 348 135, 369 118 C 377 112, 380 106, 378 100 Z")
    val midUpperWhite = parse("M 268 197 C 244 214, 218 235, 194 254 C 216 242, 242 226, 272 208 C 294 194, 314 182, 328 173 C 306 183, 286 190, 268 197 Z")
    val midMain = parse("M 401 130 C 409 149, 405 174, 386 195 C 366 217, 326 242, 272 275 C 218 308, 168 336, 134 358 C 120 367, 113 375, 111 382 C 102 365, 105 338, 124 316 C 145 292, 186 267, 240 234 C 294 201, 344 173, 378 150 C 391 141, 398 135, 401 130 Z")
    val midLower = parse("M 324 247 C 306 268, 278 294, 246 318 C 204 348, 162 373, 141 390 C 133 396, 131 403, 133 409 C 119 401, 116 385, 130 370 C 149 351, 186 330, 236 300 C 270 280, 298 261, 324 247 Z")
    val midLowerWhite = parse("M 316 254 C 296 267, 272 282, 244 298 C 258 291, 274 285, 288 278 C 300 270, 309 262, 316 254 Z")

    // Part 3: Garis Bawah
    val botInner = parse("M 243 330 C 241 343, 248 349, 266 349 L 382 349 C 397 349, 406 356, 406 367 C 406 380, 393 388, 373 388 L 244 388 C 223 388, 210 378, 210 366 C 210 355, 221 345, 243 330 Z")
    val botInnerRim = parse("M 216 364 C 216 374, 226 384, 246 384 L 372 384 C 382 384, 390 382, 395 379 C 389 381, 381 381, 370 381 L 248 381 C 231 381, 221 373, 219 361 Z")
    val botOuter = parse("M 398 389 C 388 412, 370 424, 342 424 L 168 424 C 158 424, 152 419, 152 413 C 152 406, 158 402, 168 402 L 356 402 C 376 402, 389 397, 398 389 Z")

    // Gradients matching official Zmusic icon
    val gradTopOuter = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFFD84FF2),
            0.45f to Color(0xFFA132E6),
            1f to Color(0xFF5C21CE)
        ),
        start = Offset(112f, 100f),
        end = Offset(290f, 100f)
    )
    val gradTopPill = Brush.linearGradient(
        colors = listOf(Color(0xFF8E38EE), Color(0xFF772CE0)),
        start = Offset(309f, 95f),
        end = Offset(358f, 95f)
    )
    val gradTopInner = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFFEE5CF5),
            0.22f to Color(0xFFA73CEE),
            0.68f to Color(0xFF8237EA),
            1f to Color(0xFF6D2EE0)
        ),
        start = Offset(105f, 145f),
        end = Offset(300f, 145f)
    )
    val gradMidUpper = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFF8E59F8),
            0.45f to Color(0xFFC861F4),
            0.78f to Color(0xFFF5D8FF),
            1f to Color(0xFFFFFFFF)
        ),
        start = Offset(388f, 110f),
        end = Offset(195f, 252f)
    )
    val gradMidMain = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFFC442F2),
            0.32f to Color(0xFFA239EC),
            0.66f to Color(0xFF7A2EE6),
            1f to Color(0xFF4C1AB8)
        ),
        start = Offset(398f, 138f),
        end = Offset(112f, 372f)
    )
    val gradMidLower = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFFFFFFFF),
            0.28f to Color(0xFFE6C2FF),
            0.65f to Color(0xFFAF67F8),
            1f to Color(0xFFD166F5)
        ),
        start = Offset(320f, 250f),
        end = Offset(128f, 400f)
    )
    val gradBotInner = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFF6D28DE),
            0.45f to Color(0xFF6023D1),
            1f to Color(0xFF581EC9)
        ),
        start = Offset(210f, 365f),
        end = Offset(406f, 365f)
    )
    val gradBotOuter = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color(0xFF5B20CD),
            0.45f to Color(0xFF8438EB),
            0.80f to Color(0xFFC147F0),
            1f to Color(0xFFE15EF5)
        ),
        start = Offset(152f, 412f),
        end = Offset(398f, 404f)
    )
    val gradRimTop = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.10f),
            0.55f to Color(0xFFF6E8FF).copy(alpha = 0.85f),
            1f to Color.White.copy(alpha = 0.95f)
        ),
        start = Offset(134f, 125f),
        end = Offset(295f, 125f)
    )
    val gradRimBot = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.10f),
            0.55f to Color(0xFFF6E8FF).copy(alpha = 0.85f),
            1f to Color.White.copy(alpha = 0.95f)
        ),
        start = Offset(216f, 364f),
        end = Offset(395f, 364f)
    )
}

/**
 * ZmusicLoadingIndicator — animasi loading custom logo pita "Z" Zmusic.
 *
 * 100% vektor Compose Canvas 60fps tanpa latar belakang (transparan penuh),
 * port identik dari animasi Remotion `ZmusicLoading.tsx` (loop 2.5 detik):
 * 1. Tiga bagian pita Z (atas, diagonal tengah, bawah) masuk berurutan dengan aliran halus.
 * 2. Sapuan kilau (shine sweep) + glow ungu lembut menyala saat pita menyatu.
 * 3. Ketiga bagian menarik diri berkebalikan sehingga loop mulus tanpa lompatan.
 */
@Composable
fun ZmusicLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    durationMs: Int = 2500
) {
    val paths = remember { ZLogoPaths() }
    val transition = rememberInfiniteTransition(label = "zmusic_loading")
    val frame by transition.animateFloat(
        initialValue = 0f,
        targetValue = 74f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zmusic_frame"
    )

    // Phase 1: Draw-in (frames 1..30)
    val topIn = clampedProgress(frame, 1f, 16f, EaseOutRibbon)
    val midIn = clampedProgress(frame, 8f, 24f, EaseOutRibbon)
    val botIn = clampedProgress(frame, 16f, 30f, EaseOutRibbon)

    // Phase 3: Reverse retract (frames 50..74)
    val botOut = clampedProgress(frame, 50f, 62f, EaseInRibbon)
    val midOut = clampedProgress(frame, 56f, 68f, EaseInRibbon)
    val topOut = clampedProgress(frame, 62f, 74f, EaseInRibbon)

    val topVis = (topIn * (1f - topOut)).coerceIn(0f, 1f)
    val midVis = (midIn * (1f - midOut)).coerceIn(0f, 1f)
    val botVis = (botIn * (1f - botOut)).coerceIn(0f, 1f)

    val topAlpha = (topVis / 0.18f).coerceIn(0f, 1f)
    val midAlpha = (midVis / 0.18f).coerceIn(0f, 1f)
    val botAlpha = (botVis / 0.18f).coerceIn(0f, 1f)

    val topTx = (1f - topIn) * -22f + topOut * -18f
    val midFlow = (1f - midIn) * 20f + midOut * 18f
    val botTx = (1f - botIn) * -22f + botOut * -18f

    // Phase 2: Shine sweep + glow (frames 30..50)
    val shineT = clampedProgress(frame, 30f, 46f, EaseInOutRibbon)
    val shineVisible = frame in 30f..46f
    val shineX = lerpFloat(-220f, 660f, shineT)

    val glowStrength = when {
        frame < 30f -> lerpFloat(0f, 0.55f, clampedProgress(frame, 4f, 30f, EaseOutRibbon))
        frame <= 39f -> lerpFloat(0.55f, 0.95f, clampedProgress(frame, 30f, 39f, EaseInOutRibbon))
        frame <= 48f -> lerpFloat(0.95f, 0.55f, clampedProgress(frame, 39f, 48f, EaseInOutRibbon))
        else -> lerpFloat(0.55f, 0f, clampedProgress(frame, 48f, 72f, EaseInRibbon))
    }

    val breathScale = if (frame < 38f) {
        lerpFloat(0.97f, 1.02f, clampedProgress(frame, 0f, 38f, EaseOutRibbon))
    } else {
        lerpFloat(1.02f, 0.97f, clampedProgress(frame, 38f, 74f, EaseInOutRibbon))
    }

    val topClipWidth = 285f * topVis
    val botClipWidth = 285f * botVis
    val midClipLen = 470f * midVis

    // Offscreen compositing strategy so SrcAtop shine sweep masks strictly onto the Z ribbons
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val scaleFactor = minOf(this.size.width, this.size.height) / 512f
        val offsetX = (this.size.width - 512f * scaleFactor) / 2f
        val offsetY = (this.size.height - 512f * scaleFactor) / 2f

        translate(left = offsetX, top = offsetY) {
            scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                // Soft purple ambient glow behind the Z (purely transparent outer edge)
                if (glowStrength > 0.02f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFFB44CFF).copy(alpha = 0.34f * glowStrength),
                                0.52f to Color(0xFF7B2CE8).copy(alpha = 0.16f * glowStrength),
                                1f to Color.Transparent
                            ),
                            center = Offset(256f, 256f),
                            radius = 230f
                        ),
                        radius = 230f,
                        center = Offset(256f, 256f)
                    )
                }

                scale(scaleX = breathScale, scaleY = breathScale, pivot = Offset(256f, 256f)) {
                    // Part 1: Garis Atas
                    if (topVis > 0.001f) {
                        clipRect(left = 92f, top = 70f, right = 92f + topClipWidth, bottom = 195f) {
                            translate(left = topTx, top = 0f) {
                                drawPath(paths.topOuter, paths.gradTopOuter, alpha = topAlpha)
                                drawPath(paths.topPill, paths.gradTopPill, alpha = topAlpha)
                                drawPath(paths.topInner, paths.gradTopInner, alpha = topAlpha)
                                drawPath(paths.topInnerRim, paths.gradRimTop, alpha = topAlpha)
                            }
                        }
                    }

                    // Part 2: Diagonal Tengah
                    if (midVis > 0.001f) {
                        drawMidPart(
                            paths = paths,
                            midClipLen = midClipLen,
                            midAlpha = midAlpha,
                            midFlow = midFlow
                        )
                    }

                    // Part 3: Garis Bawah
                    if (botVis > 0.001f) {
                        clipRect(left = 140f, top = 320f, right = 140f + botClipWidth, bottom = 440f) {
                            translate(left = botTx, top = 0f) {
                                drawPath(paths.botInner, paths.gradBotInner, alpha = botAlpha)
                                drawPath(paths.botInnerRim, paths.gradRimBot, alpha = botAlpha)
                                drawPath(paths.botOuter, paths.gradBotOuter, alpha = botAlpha)
                            }
                        }
                    }

                    // Phase 2: Specular Shine Sweep masked strictly onto drawn ribbons via SrcAtop
                    if (shineVisible) {
                        val shineBrush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.38f to Color(0xFFF3D9FF).copy(alpha = 0.28f),
                                0.50f to Color.White.copy(alpha = 0.82f),
                                0.62f to Color(0xFFF3D9FF).copy(alpha = 0.28f),
                                1f to Color.Transparent
                            ),
                            start = Offset(shineX, 0f),
                            end = Offset(shineX + 150f, 0f)
                        )
                        rotate(degrees = 24f, pivot = Offset(shineX + 75f, 256f)) {
                            drawRect(
                                brush = shineBrush,
                                topLeft = Offset(shineX, -80f),
                                size = Size(150f, 680f),
                                blendMode = BlendMode.SrcAtop
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMidPart(
    paths: ZLogoPaths,
    midClipLen: Float,
    midAlpha: Float,
    midFlow: Float
) {
    // Diagonal clip rotated 138° around (425, 108) to sweep along ribbon flow
    val clip = Path().apply {
        addRect(Rect(left = -20f, top = -115f, right = -20f + midClipLen, bottom = 115f))
    }
    translate(left = 425f, top = 108f) {
        rotate(degrees = 138f, pivot = Offset.Zero) {
            clipPath(clip) {
                rotate(degrees = -138f, pivot = Offset.Zero) {
                    translate(left = -425f + midFlow * 0.8f, top = -108f - midFlow * 0.6f) {
                        drawPath(paths.midUpper, paths.gradMidUpper, alpha = midAlpha)
                        drawPath(paths.midUpperWhite, Color.White, alpha = 0.92f * midAlpha)
                        drawPath(paths.midMain, paths.gradMidMain, alpha = midAlpha)
                        drawPath(paths.midLower, paths.gradMidLower, alpha = midAlpha)
                        drawPath(paths.midLowerWhite, Color.White, alpha = 0.92f * midAlpha)
                    }
                }
            }
        }
    }
}
