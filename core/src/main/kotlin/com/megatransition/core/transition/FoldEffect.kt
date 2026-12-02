package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Origami: the old screen is folded away like a sheet of paper, starting from the corner
 * nearest to the touch point. The folded flap shows the faint mirrored print on its back.
 */
internal object FoldEffect : RevealEffect {
    override val durationMillis: Int = 1250

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val w = size.width
        val h = size.height
        val o = originOr(spec, Offset(w, h))
        val corner = Offset(if (o.x > w / 2f) w else 0f, if (o.y > h / 2f) h else 0f)
        val opposite = Offset(w - corner.x, h - corner.y)
        val diagonal = opposite - corner
        val length = diagonal.getDistance()
        val u = diagonal / length
        val s = length * easeInOutCubic(progress) * 1.02f
        val foldPoint = corner + u * s

        val screen = listOf(Offset(0f, 0f), Offset(w, 0f), Offset(w, h), Offset(0f, h))
        val flat = clipHalfPlane(screen, corner, u, s, keepFar = true)
        val lifted = clipHalfPlane(screen, corner, u, s, keepFar = false)

        // 1. The part of the page that is still lying flat.
        if (flat.size >= 3) drawPath(flat.toPath(), snapshot.brush)
        if (lifted.size < 3) return

        val liftedPath = lifted.toPath()
        val lift = sin(PI * progress).toFloat()

        // 2. Shadow the lifted page casts on the newly revealed screen.
        val shadowWidth = 34.dp.toPx() * (0.4f + 0.6f * lift)
        drawPath(
            liftedPath,
            Brush.linearGradient(
                listOf(Color.Black.copy(alpha = 0.38f * (0.3f + 0.7f * lift)), Color.Transparent),
                start = foldPoint,
                end = foldPoint - u * shadowWidth,
            ),
        )

        // 3. The flap: the lifted region mirrored across the fold line, printed side down.
        val paper = if (spec.fromDark) Color(0xFF26232E) else Color(0xFFF3EFE7)
        withTransform({ transform(reflection(u, foldPoint)) }) {
            drawPath(liftedPath, snapshot.brush)
            drawPath(liftedPath, paper.copy(alpha = 0.86f))
            drawPath(
                liftedPath,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.16f)),
                    start = foldPoint,
                    end = corner,
                ),
            )
        }
    }

    /** Sutherland–Hodgman against the line (p - corner)·u = s. */
    private fun clipHalfPlane(points: List<Offset>, corner: Offset, u: Offset, s: Float, keepFar: Boolean): List<Offset> {
        fun f(p: Offset): Float {
            val v = (p.x - corner.x) * u.x + (p.y - corner.y) * u.y - s
            return if (keepFar) v else -v
        }
        val out = ArrayList<Offset>(6)
        for (i in points.indices) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            val fa = f(a)
            val fb = f(b)
            if (fa >= 0f) out += a
            if ((fa >= 0f) != (fb >= 0f)) {
                val t = fa / (fa - fb)
                out += a + (b - a) * t
            }
        }
        return out
    }

    private fun List<Offset>.toPath(): Path = Path().apply {
        moveTo(this@toPath[0].x, this@toPath[0].y)
        for (i in 1 until this@toPath.size) lineTo(this@toPath[i].x, this@toPath[i].y)
        close()
    }

    /** Reflection across the line through [p] whose normal is the unit vector [u]. */
    private fun reflection(u: Offset, p: Offset): Matrix {
        val d = 2f * (p.x * u.x + p.y * u.y)
        val m = Matrix()
        val v = m.values
        v[Matrix.ScaleX] = 1f - 2f * u.x * u.x
        v[Matrix.SkewY] = -2f * u.x * u.y
        v[Matrix.SkewX] = -2f * u.x * u.y
        v[Matrix.ScaleY] = 1f - 2f * u.y * u.y
        v[Matrix.TranslateX] = d * u.x
        v[Matrix.TranslateY] = d * u.y
        return m
    }
}
