package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

/** An ink blot spreads from the touch point with a wobbling edge and satellite droplets. */
internal object InkEffect : RevealEffect {
    override val durationMillis: Int = 1250

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val o = originOr(spec)
        val radius = farthestCornerDistance(o) * 1.22f * easeInOutCubic(progress)
        if (radius < 0.5f) {
            drawRect(snapshot.brush)
            return
        }
        val s = spec.seed
        val f1 = 3 + (hash01(1, 0, s) * 3f).toInt()
        val f2 = 7 + (hash01(2, 0, s) * 4f).toInt()
        val f3 = 13 + (hash01(3, 0, s) * 5f).toInt()
        val p1 = hash01(4, 0, s) * TWO_PI
        val p2 = hash01(5, 0, s) * TWO_PI
        val p3 = hash01(6, 0, s) * TWO_PI

        // Blot and droplets share the same (clockwise) winding, so NonZero fill unions them.
        val hole = Path()
        val steps = 140
        for (i in 0..steps) {
            val a = TWO_PI * i / steps
            val wobble = 0.1f * sin(f1 * a + p1 + progress * 2f) +
                0.05f * sin(f2 * a + p2 - progress * 3f) +
                0.025f * sin(f3 * a + p3)
            val r = radius * (1f + wobble)
            val x = o.x + cos(a) * r
            val y = o.y + sin(a) * r
            if (i == 0) hole.moveTo(x, y) else hole.lineTo(x, y)
        }
        hole.close()
        val dropsIn = smoothstep(0.04f, 0.3f, progress)
        for (k in 0 until 16) {
            val a = hash01(k, 5, s) * TWO_PI
            val dist = radius * (1.1f + hash01(k, 6, s) * 0.4f)
            val r = radius * (0.012f + 0.045f * hash01(k, 7, s)) * dropsIn
            if (r > 0.5f) hole.addOval(Rect(center = o + Offset(cos(a), sin(a)) * dist, radius = r))
        }

        val screen = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val outgoing = Path().apply { op(screen, hole, PathOperation.Difference) }
        drawPath(outgoing, snapshot.brush)

        val rim = if (spec.fromDark) Color.White else Color(0xFF1B1A17)
        drawPath(hole, rim.copy(alpha = 0.22f * (1f - progress)), style = Stroke(5.dp.toPx()))
        drawPath(hole, spec.accent.copy(alpha = 0.55f * (1f - progress)), style = Stroke(1.5.dp.toPx()))
    }
}

/** Concentric rings spin and collapse into the touch point like a black hole. */
internal object VortexEffect : RevealEffect {
    override val durationMillis: Int = 1350

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val o = originOr(spec)
        val maxR = farthestCornerDistance(o) + 2f
        val rings = 12
        for (i in rings - 1 downTo 0) {
            val inner = maxR * i / rings
            val outer = maxR * (i + 1) / rings + 1.5f
            val depth = i / (rings - 1f)
            val local = ((progress - depth * 0.4f) / 0.6f).coerceIn(0f, 1f)
            if (local >= 1f) continue
            val ring = Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(o, outer))
                if (inner > 0f) addOval(Rect(o, inner))
            }
            if (local <= 0f) {
                drawPath(ring, snapshot.brush)
                continue
            }
            val e = easeInCubic(local)
            val angle = e * (260f + 260f * (1f - depth))
            val scale = 1f - e
            withTransform({
                rotate(angle, o)
                scale(scale, scale, o)
            }) {
                drawPath(ring, snapshot.brush, alpha = 1f - smoothstep(0.75f, 1f, local))
            }
        }
        val pulse = sin(PI.toFloat() * progress)
        val glow = 90.dp.toPx() * pulse
        if (glow > 1f) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.Black.copy(alpha = 0.7f * pulse), spec.accent.copy(alpha = 0.45f * pulse), Color.Transparent),
                    o,
                    glow,
                ),
                glow,
                o,
            )
        }
    }
}

/** Hyperspace jump: the old frame rushes past with motion trails and star streaks. */
internal object WarpEffect : RevealEffect {
    override val durationMillis: Int = 1050

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val o = originOr(spec)
        val maxR = farthestCornerDistance(o)
        val e = easeInCubic(progress)
        val tunnel = maxR * progress.pow(1.6f) * 1.1f
        val hole = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset(-size.width * 4f, -size.height * 4f), Size(size.width * 9f, size.height * 9f)))
            if (tunnel > 0.5f) addOval(Rect(o, tunnel))
        }
        val fade = (1f - progress).pow(1.2f)
        for (k in 3 downTo 0) {
            val scale = 1f + e * (3.4f - k * 0.7f)
            val alpha = fade * (if (k == 0) 1f else 0.22f)
            withTransform({ scale(scale, scale, o) }) {
                drawPath(hole, snapshot.brush, alpha = alpha)
            }
        }
        val streaks = sin(PI.toFloat() * progress)
        if (streaks > 0.01f) {
            for (k in 0 until 70) {
                val a = hash01(k, 11, spec.seed) * TWO_PI
                val start = maxR * (0.05f + 0.85f * hash01(k, 12, spec.seed)) * (0.3f + e)
                val len = maxR * (0.08f + 0.35f * e) * (0.4f + hash01(k, 13, spec.seed))
                val dir = Offset(cos(a), sin(a))
                drawLine(
                    color = (if (k % 4 == 0) spec.accent else Color.White).copy(alpha = 0.7f * streaks),
                    start = o + dir * start,
                    end = o + dir * (start + len),
                    strokeWidth = (1f + 2f * hash01(k, 14, spec.seed)) * density,
                    cap = StrokeCap.Round,
                )
            }
            drawRect(Color.White.copy(alpha = 0.18f * smoothstep(0.35f, 0.5f, progress) * (1f - smoothstep(0.5f, 0.7f, progress))))
        }
    }
}

/** Theatre curtains: the two halves gather towards the sides with deepening pleats. */
internal object CurtainEffect : RevealEffect {
    override val durationMillis: Int = 1250

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val img = snapshot.image
        val iw = img.width
        val ih = img.height
        val half = iw / 2
        val e = easeInOutCubic(progress)
        val squeeze = 1f - 0.82f * e
        val alpha = 1f - smoothstep(0.86f, 1f, progress)
        val pleats = 9
        val pleatShade = 0.05f + 0.32f * e
        for (side in 0..1) {
            val left = side == 0
            val srcX = if (left) 0 else half
            val srcW = if (left) half else iw - half
            val pivotX = if (left) 0f else iw.toFloat()
            val sway = sin(PI.toFloat() * progress) * 18.dp.toPx() * (if (left) -1f else 1f)
            withTransform({
                translate(left = sway * 0.4f)
                scale(squeeze, 1f, Offset(pivotX, size.height / 2f))
            }) {
                drawImage(img, srcOffset = IntOffset(srcX, 0), srcSize = IntSize(srcW, ih), dstOffset = IntOffset(srcX, 0), dstSize = IntSize(srcW, ih), alpha = alpha)
                val pw = srcW / pleats.toFloat()
                for (k in 0 until pleats) {
                    val x = srcX + k * pw
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = pleatShade * alpha), Color.White.copy(alpha = 0.06f * e * alpha), Color.Black.copy(alpha = pleatShade * alpha)),
                            startX = x,
                            endX = x + pw,
                        ),
                        topLeft = Offset(x, 0f),
                        size = Size(pw, ih.toFloat()),
                    )
                }
                // Inner hem shadow where the curtains part.
                val hemX = if (left) srcX + srcW.toFloat() else srcX.toFloat()
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.35f * e * alpha), Color.Transparent),
                        startX = hemX,
                        endX = hemX + (if (left) -24f else 24f) * density,
                    ),
                    topLeft = Offset(if (left) hemX - 24f * density else hemX, 0f),
                    size = Size(24f * density, ih.toFloat()),
                )
            }
        }
    }
}
