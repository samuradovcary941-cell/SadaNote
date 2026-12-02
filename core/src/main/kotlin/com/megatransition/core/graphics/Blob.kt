package com.megatransition.core.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Writes a smooth, organically wobbling closed shape into [path].
 *
 * The outline passes through [points] samples whose radius oscillates over [time]; a
 * Catmull-Rom spline turns them into cubic Béziers, so the blob never shows corners.
 *
 * @param wobble radius variation as a fraction of [radius] (0.08 = subtle, 0.25 = gooey).
 */
fun blobPath(
    path: Path,
    center: Offset,
    radius: Float,
    time: Float,
    seed: Int = 0,
    points: Int = 7,
    wobble: Float = 0.12f,
    speed: Float = 1f,
) {
    path.reset()
    val xs = FloatArray(points)
    val ys = FloatArray(points)
    for (i in 0 until points) {
        val a = (2.0 * PI * i / points).toFloat()
        val f1 = 1.3f + (seed % 5) * 0.21f + i * 0.37f
        val f2 = 0.7f + (seed % 3) * 0.17f + i * 0.23f
        val r = radius * (1f + wobble * (0.6f * sin(time * speed * f1 + i * 1.9f + seed) + 0.4f * sin(time * speed * f2 - i * 0.7f)))
        xs[i] = center.x + cos(a) * r
        ys[i] = center.y + sin(a) * r
    }
    path.moveTo(xs[0], ys[0])
    for (i in 0 until points) {
        val p0 = (i - 1 + points) % points
        val p1 = i
        val p2 = (i + 1) % points
        val p3 = (i + 2) % points
        val c1x = xs[p1] + (xs[p2] - xs[p0]) / 6f
        val c1y = ys[p1] + (ys[p2] - ys[p0]) / 6f
        val c2x = xs[p2] - (xs[p3] - xs[p1]) / 6f
        val c2y = ys[p2] - (ys[p3] - ys[p1]) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, xs[p2], ys[p2])
    }
    path.close()
}
