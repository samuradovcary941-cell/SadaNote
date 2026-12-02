package com.megatransition.core.transition

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sin

/** Circular reveal from the touch point with a soft glowing rim. */
internal object RippleEffect : RevealEffect {
    override val durationMillis: Int = 900

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val o = originOr(spec)
        val radius = farthestCornerDistance(o) * easeInOutCubic(progress)

        // Everything outside the growing circle still shows the old frame.
        val outside = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addOval(Rect(center = o, radius = radius))
        }
        drawPath(outside, snapshot.brush)
        if (radius <= 1f) return

        val fade = 1f - smoothstep(0.72f, 1f, progress)
        val band = 40.dp.toPx()
        val outer = radius + band * 0.3f
        val inner = (radius - band).coerceAtLeast(0f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                inner / outer to Color.Transparent,
                radius / outer to spec.accent.copy(alpha = 0.6f * fade),
                1f to Color.Transparent,
                center = o,
                radius = outer,
            ),
            radius = outer,
            center = o,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f * fade),
            radius = radius,
            center = o,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

/** The new screen floods in from the bottom: two layered waves, a foam band and bubbles. */
internal object TideEffect : RevealEffect {
    override val durationMillis: Int = 1400

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val w = size.width
        val h = size.height
        val amp = w * 0.06f * (0.35f + 0.65f * sin(PI * progress).toFloat())
        val bottom = h + amp * 2.4f
        val top = -amp * 2.4f
        val level = bottom + (top - bottom) * easeInOutCubic(progress)
        val phase = progress * 7.5f
        val k = (2.0 * PI / w * 1.2).toFloat()

        fun waveY(x: Float, shift: Float, a: Float): Float =
            level + a * (0.62f * sin(k * x + phase + shift) + 0.38f * sin(2.15f * k * x - phase * 1.7f + shift * 0.6f))

        val steps = 56
        // Old frame above the main wave.
        val front = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            for (i in steps downTo 0) {
                val x = w * i / steps
                lineTo(x, waveY(x, 0f, amp))
            }
            close()
        }
        drawPath(front, snapshot.brush)

        // Translucent foam band riding just above the main wave.
        val foam = Path().apply {
            for (i in 0..steps) {
                val x = w * i / steps
                val y = waveY(x, 2.4f, amp * 0.8f) - amp * 0.85f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val x = w * i / steps
                lineTo(x, waveY(x, 0f, amp))
            }
            close()
        }
        drawPath(foam, spec.accent.copy(alpha = 0.26f))

        // Bright crest line.
        val crest = Path().apply {
            for (i in 0..steps) {
                val x = w * i / steps
                val y = waveY(x, 0f, amp)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(crest, Color.White.copy(alpha = 0.6f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

        // Bubbles rising through the water (only drawn below the waterline).
        val bubbleBase = 3.dp.toPx()
        for (i in 0 until 22) {
            val r0 = hash01(i, 1, spec.seed)
            val r1 = hash01(i, 2, spec.seed)
            val r2 = hash01(i, 3, spec.seed)
            val start = r0 * 0.6f
            val life = 0.3f + r1 * 0.3f
            val t = (progress - start) / life
            if (t <= 0f || t >= 1f) continue
            val x = w * r2 + sin(t * 9f + i) * 6.dp.toPx()
            val y = h + 24.dp.toPx() - h * 0.8f * t
            val radius = bubbleBase * (1f + 2.2f * r1) * (0.6f + 0.4f * t)
            if (y - radius < waveY(x, 0f, amp)) continue
            val alpha = 1f - t
            drawCircle(spec.accent.copy(alpha = 0.18f * alpha), radius, Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.5f * alpha), radius, Offset(x, y), style = Stroke(1.2.dp.toPx()))
        }
    }
}

/** The old frame breaks into a grid of dots that shrink away, rippling out from the touch point. */
internal object HalftoneEffect : RevealEffect {
    override val durationMillis: Int = 1150

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val cols = 14
        val cell = size.width / cols
        val rows = ceil(size.height / cell).toInt()
        val o = originOr(spec)
        val maxD = farthestCornerDistance(o)
        val window = 0.34f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = (c + 0.5f) * cell
                val cy = (r + 0.5f) * cell
                val d = hypot(cx - o.x, cy - o.y) / maxD
                val start = (d * 0.8f + hash01(c, r, spec.seed) * 0.2f) * (1f - window)
                val local = ((progress - start) / window).coerceIn(0f, 1f)
                if (local >= 1f) continue
                val scale = 1f - easeInQuad(local)
                // A hair of overlap on untouched cells hides anti-aliasing seams.
                val half = cell * 0.5f * scale + if (local == 0f) 0.6f else 0f
                val corner = half * (local * 2.6f).coerceAtMost(1f)
                drawRoundRect(
                    brush = snapshot.brush,
                    topLeft = Offset(cx - half, cy - half),
                    size = Size(half * 2f, half * 2f),
                    cornerRadius = CornerRadius(corner, corner),
                )
            }
        }
    }
}

/** Plain cross-fade, used for "Reduce motion". */
internal object FadeEffect : RevealEffect {
    override val durationMillis: Int = 380

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        drawImage(snapshot.image, alpha = 1f - easeOutCubic(progress))
    }
}
