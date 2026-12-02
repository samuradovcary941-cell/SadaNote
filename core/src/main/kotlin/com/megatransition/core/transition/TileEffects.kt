package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Square tiles flip away in 3D (alternating axes), spin a little and fall. */
internal val ShatterEffect: RevealEffect = TileEffect(durationMillis = 1300, cols = 7, strips = false)

/** Full-height slats rotate around their vertical axis, sweeping out from the touch point. */
internal val BlindsEffect: RevealEffect = TileEffect(durationMillis = 1100, cols = 9, strips = true)

internal class TileEffect(
    override val durationMillis: Int,
    private val cols: Int,
    private val strips: Boolean,
) : RevealEffect {

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val img = snapshot.image
        val iw = img.width
        val ih = img.height
        val tileW = ceil(iw.toFloat() / cols).toInt()
        val tileH = if (strips) ih else tileW
        val rows = if (strips) 1 else ceil(ih.toFloat() / tileH).toInt()
        val o = originOr(spec)
        val maxD = if (strips) max(o.x, size.width - o.x).coerceAtLeast(1f) else farthestCornerDistance(o)
        val stagger = if (strips) 0.45f else 0.5f
        val window = 1f - stagger
        val matrix = Matrix()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = c * tileW
                val top = r * tileH
                val w = min(tileW, iw - left)
                val h = min(tileH, ih - top)
                if (w <= 0 || h <= 0) continue
                val cx = left + w / 2f
                val cy = top + h / 2f
                val d = if (strips) abs(cx - o.x) / maxD else hypot(cx - o.x, cy - o.y) / maxD
                val n = hash01(c, r, spec.seed)
                val start = (d * 0.85f + n * 0.15f).coerceIn(0f, 1f) * stagger
                val local = ((progress - start) / window).coerceIn(0f, 1f)
                if (local >= 1f) continue

                val src = IntOffset(left, top)
                val srcSize = IntSize(w, h)
                if (local <= 0f) {
                    drawImage(img, srcOffset = src, srcSize = srcSize, dstOffset = src, dstSize = srcSize)
                    continue
                }

                val e = if (strips) easeInOutCubic(local) else easeInCubic(local)
                val angle = 90f * e
                val dir = if (n > 0.5f) 1f else -1f
                val aroundX = !strips && (c + r) % 2 == 1
                setPerspectiveRotation(
                    matrix,
                    rotX = if (aroundX) angle * dir else 0f,
                    rotY = if (aroundX) 0f else angle * dir,
                    distance = (if (strips) w else max(w, h)) * 2.8f,
                )
                val fall = if (strips) 0f else easeInQuad(local) * h * 1.6f
                val spin = if (strips) 0f else (n - 0.5f) * 50f * e
                val scale = if (strips) 1f else 1f - 0.22f * e
                val alpha = if (strips) 1f else 1f - smoothstep(0.65f, 1f, local)
                val shade = sin(angle * (PI / 180.0).toFloat()) * 0.55f

                withTransform({
                    translate(cx, cy + fall)
                    rotate(spin, Offset.Zero)
                    transform(matrix)
                    scale(scale, scale, Offset.Zero)
                }) {
                    drawImage(
                        img,
                        srcOffset = src,
                        srcSize = srcSize,
                        dstOffset = IntOffset(-w / 2, -h / 2),
                        dstSize = srcSize,
                        alpha = alpha,
                    )
                    drawRect(
                        color = Color.Black.copy(alpha = shade * alpha),
                        topLeft = Offset(-w / 2f, -h / 2f),
                        size = Size(w.toFloat(), h.toFloat()),
                    )
                }
            }
        }
    }
}

/**
 * Writes a 3D rotation (around X then Y) followed by a perspective divide into [m].
 * Only the entries used for 2D drawing are meaningful; the platform canvas turns them into a
 * 3x3 perspective matrix, so tiles really tilt instead of just squashing.
 */
internal fun setPerspectiveRotation(m: Matrix, rotX: Float, rotY: Float, distance: Float) {
    val ax = rotX * (PI / 180.0).toFloat()
    val ay = rotY * (PI / 180.0).toFloat()
    val sx = sin(ax)
    val cx = cos(ax)
    val sy = sin(ay)
    val cy = cos(ay)
    val v = m.values
    v.fill(0f)
    v[Matrix.ScaleX] = cy
    v[Matrix.SkewY] = sy * sx
    v[Matrix.ScaleY] = cx
    v[Matrix.Perspective0] = sy * cx / distance
    v[Matrix.Perspective1] = -sx / distance
    v[Matrix.ScaleZ] = 1f
    v[Matrix.Perspective2] = 1f
}
