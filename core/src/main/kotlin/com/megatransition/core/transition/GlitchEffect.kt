package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Cyberpunk glitch: the old frame is cut into horizontal slices that jitter sideways with an
 * RGB channel split, flicker with noise blocks and drop out one by one.
 */
internal object GlitchEffect : RevealEffect {
    override val durationMillis: Int = 950

    private val channels = arrayOf(
        channelOnly(1f, 0f, 0f),
        channelOnly(0f, 1f, 0f),
        channelOnly(0f, 0f, 1f),
    )

    private fun channelOnly(r: Float, g: Float, b: Float) = ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                r, 0f, 0f, 0f, 0f,
                0f, g, 0f, 0f, 0f,
                0f, 0f, b, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val img = snapshot.image
        val iw = img.width
        val ih = img.height
        val intensity = smoothstep(0f, 0.3f, progress)
        val bucket = (progress * 26f).toInt()
        val split = (7.dp.toPx() * intensity).roundToInt()

        // Additive R + G + B passes inside one layer: aligned slices recombine to the original
        // colors, displaced ones leave colored fringes.
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
        for (pass in 0 until 3) {
            var y = 0
            var i = 0
            while (y < ih) {
                val sliceH = (ih / 42f + hash01(i, 7, spec.seed) * ih / 10f).toInt().coerceAtLeast(4)
                val h = min(sliceH, ih - y)
                val vanishAt = 0.3f + hash01(i, 3, spec.seed) * 0.62f
                if (progress < vanishAt) {
                    val active = hash01(i, bucket + 1000, spec.seed) < 0.3f + 0.55f * intensity
                    val jitter = (hash01(i, bucket, spec.seed) - 0.5f) * 2f
                    val dx = if (active) (jitter * iw * 0.16f * intensity).roundToInt() else 0
                    val channelShift = when (pass) {
                        0 -> -split
                        1 -> 0
                        else -> split
                    }
                    drawImage(
                        img,
                        srcOffset = IntOffset(0, y),
                        srcSize = IntSize(iw, h),
                        dstOffset = IntOffset(dx + channelShift, y),
                        dstSize = IntSize(iw, h),
                        colorFilter = channels[pass],
                        blendMode = if (pass == 0) BlendMode.SrcOver else BlendMode.Plus,
                    )
                }
                y += h
                i++
            }
        }
        drawContext.canvas.restore()

        // Flickering noise blocks.
        val blocks = (16 * intensity * (1f - progress * 0.6f)).toInt()
        for (b in 0 until blocks) {
            val rx = hash01(b, bucket, spec.seed + 11)
            val ry = hash01(b, bucket, spec.seed + 23)
            val rw = hash01(b, bucket, spec.seed + 37)
            val color = if (rw > 0.55f) spec.accent else Color.White
            drawRect(
                color = color.copy(alpha = 0.55f * (1f - progress)),
                topLeft = Offset(rx * size.width, ry * size.height),
                size = Size(size.width * (0.05f + rw * 0.3f), 2.dp.toPx() + rw * 10.dp.toPx()),
            )
        }
    }
}
