package com.megatransition.core.graphics

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.transition.hash01
import kotlin.math.PI
import kotlin.math.sin

/** Procedural artwork styles: no image assets needed, every seed looks different. */
enum class ArtStyle { Orbs, Waves, Rings, Blobs }

/**
 * Animated, seed-based artwork for cards and hero headers. Lives entirely in the draw phase,
 * so it is cheap to keep many on screen.
 */
@Composable
fun GenerativeArt(
    seed: Int,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    style: ArtStyle = ArtStyle.Orbs,
    animated: Boolean = true,
) {
    val time by rememberFrameTime(paused = !animated || LocalReduceMotion.current)
    Spacer(
        modifier.drawWithCache {
            val path = Path()
            onDrawBehind { drawArt(style, seed, colors, time, path) }
        },
    )
}

fun DrawScope.drawArt(style: ArtStyle, seed: Int, colors: List<Color>, time: Float, path: Path = Path()) {
    if (colors.size < 3) return
    // colors[0] and colors[1] form the (dark) base gradient; the rest are seeded highlights.
    val highlights = colors.size - 2
    fun pick(i: Int): Color = if (i < 2) colors[i] else colors[2 + ((seed + i) % highlights + highlights) % highlights]
    when (style) {
        ArtStyle.Orbs -> {
            drawRect(Brush.linearGradient(listOf(pick(0), pick(1)), start = Offset.Zero, end = Offset(size.width, size.height)))
            for (i in 0 until 4) {
                val rx = hash01(seed, i, 11)
                val ry = hash01(seed, i, 17)
                val rr = hash01(seed, i, 23)
                val c = Offset(
                    size.width * (rx + 0.08f * sin(time * 0.45f + i * 1.7f)),
                    size.height * (ry + 0.08f * sin(time * 0.38f + i * 2.3f)),
                )
                val r = size.minDimension * (0.3f + 0.45f * rr)
                val color = pick(i + 2)
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.9f), color.copy(alpha = 0f)), c, r), r, c)
            }
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), endY = size.height * 0.55f))
        }

        ArtStyle.Waves -> {
            drawRect(Brush.verticalGradient(listOf(pick(0), pick(1))))
            val steps = 40
            for (layer in 0 until 4) {
                path.reset()
                val baseY = size.height * (0.32f + layer * 0.17f)
                val amp = size.height * (0.05f + 0.02f * layer)
                val freq = 1f + layer * 0.35f + hash01(seed, layer, 5) * 0.6f
                path.moveTo(0f, size.height)
                for (s in 0..steps) {
                    val x = size.width * s / steps
                    val y = baseY + amp * sin((x / size.width) * 2f * PI.toFloat() * freq + time * 0.8f + layer + seed)
                    path.lineTo(x, y)
                }
                path.lineTo(size.width, size.height)
                path.close()
                drawPath(path, pick(layer + 2).copy(alpha = 0.5f + 0.12f * layer))
            }
        }

        ArtStyle.Rings -> {
            drawRect(Brush.linearGradient(listOf(pick(0), pick(1)), start = Offset.Zero, end = Offset(size.width, size.height)))
            val c = Offset(size.width * (0.25f + 0.5f * hash01(seed, 1, 3)), size.height * (0.25f + 0.5f * hash01(seed, 2, 3)))
            val stroke = size.minDimension * 0.045f
            for (i in 0 until 7) {
                val r = size.maxDimension * (0.1f + i * 0.1f)
                val dir = if (i % 2 == 0) 1f else -1f
                drawArc(
                    color = pick(i + 2).copy(alpha = 0.85f),
                    startAngle = time * 22f * dir + i * 47f,
                    sweepAngle = 150f + 25f * i,
                    useCenter = false,
                    topLeft = c - Offset(r, r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        ArtStyle.Blobs -> {
            drawRect(Brush.linearGradient(listOf(pick(0), pick(1)), start = Offset(size.width, 0f), end = Offset(0f, size.height)))
            for (i in 0 until 3) {
                val c = Offset(size.width * (0.2f + 0.6f * hash01(seed, i, 41)), size.height * (0.2f + 0.6f * hash01(seed, i, 43)))
                val r = size.minDimension * (0.22f + 0.2f * hash01(seed, i, 47))
                blobPath(path, c, r, time, seed + i * 7, points = 6, wobble = 0.2f, speed = 0.7f)
                drawPath(
                    path,
                    Brush.linearGradient(listOf(pick(i + 2), pick(i + 3)), start = c - Offset(r, r), end = c + Offset(r, r)),
                    alpha = 0.92f,
                )
            }
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent), endY = size.height * 0.5f))
        }
    }
}
