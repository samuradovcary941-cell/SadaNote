package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

// =============================================================================================
// LENS: a drop of liquid glass swells from the touch point. The new screen is already inside the
// drop; its thick rim refracts the old screen outward (magnified, with chromatic fringes and a
// specular edge), like the glass tab bar of the Cinema template blown up to full screen.
// =============================================================================================

private const val LENS_SKSL = """
uniform shader image;
uniform float2 origin;
uniform float radius;
uniform float band;
uniform float progress;
uniform float4 accent;

half4 main(float2 p) {
    float2 v = p - origin;
    float d = length(v);
    float2 n = v / max(d, 0.001);
    // Soft contact shadow just outside the drop.
    if (d >= radius) {
        half4 c = image.eval(p);
        float sh = 1.0 - smoothstep(0.0, band * 0.55, d - radius);
        return half4(c.rgb * half(1.0 - 0.28 * sh * step(1.0, radius)), c.a);
    }
    // x: 0 on the rim, 1 where the glass becomes flat and fully clear.
    float x = (radius - d) / band;
    if (x >= 1.0) return half4(0.0);
    float e = 1.0 - x;
    // Circular dome profile: strong bend near the rim, none in the middle.
    float bend = 1.0 - sqrt(max(1.0 - e * e, 0.0));
    float push = band * (0.25 + 1.35 * bend);
    float2 src = p + n * push;
    float ca = band * 0.10 * bend;
    half r = image.eval(src + n * ca).r;
    half g = image.eval(src).g;
    half b = image.eval(src - n * ca).b;
    half3 col = half3(r, g, b);
    // Specular: a thin bright line on the rim plus a key light from the top-left.
    float rim = 1.0 - smoothstep(0.0, 0.07, x);
    float key = clamp(dot(n, normalize(float2(-0.6, -0.8))), 0.0, 1.0);
    col += half3(rim * (0.35 + 0.65 * key));
    col += half3(accent.rgb) * half(0.12 * bend);
    // The inner part of the rim clears up, so the new screen shows through the glass.
    float a = 1.0 - smoothstep(0.45, 1.0, x);
    return half4(col * half(a), half(a));
}
"""

internal object LensEffect : RevealEffect {
    override val durationMillis = 1050
    private val cache = ShaderCache(LENS_SKSL)

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val o = originOr(spec)
        val maxD = farthestCornerDistance(o)
        // The drop overshoots a little so its rim leaves the screen completely.
        val band = 56.dp.toPx()
        val radius = (maxD + band * 1.6f) * easeInOutCubic(progress)
        val shader = cache.get(spec.shaders)
        if (shader != null) {
            shader.setShader("image", snapshot.shader)
            shader.setFloat2("origin", o.x, o.y)
            shader.setFloat("radius", radius)
            shader.setFloat("band", band)
            shader.setFloat("progress", progress)
            shader.setColor("accent", spec.accent)
            drawRect(shader.brush())
        } else {
            drawLensFallback(snapshot, o, radius, band)
        }
    }

    /** Canvas version (Android 8 – 12): magnified ring, specular rim and soft shadow. */
    private fun DrawScope.drawLensFallback(snapshot: RevealSnapshot, o: Offset, radius: Float, band: Float) {
        val outside = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addOval(Rect(center = o, radius = radius))
        }
        drawPath(outside, snapshot.brush)
        if (radius <= 1f) return

        // The rim: the old frame, slightly magnified around the drop's center, fading inward.
        val ring = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(center = o, radius = radius))
            addOval(Rect(center = o, radius = (radius - band).coerceAtLeast(0f)))
        }
        clipPath(ring) {
            val zoom = 1f + band / radius.coerceAtLeast(band)
            withTransform({ scale(1f / zoom, 1f / zoom, o) }) {
                drawRect(snapshot.brush, alpha = 0.85f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    ((radius - band) / radius).coerceIn(0f, 1f) to Color.Transparent,
                    1f to Color.White.copy(alpha = 0.18f),
                    center = o,
                    radius = radius,
                ),
                radius = radius,
                center = o,
            )
        }
        // Shadow outside, specular line on the rim.
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                radius / (radius + band * 0.6f) to Color.Black.copy(alpha = 0.22f),
                1f to Color.Transparent,
                center = o,
                radius = radius + band * 0.6f,
            ),
            radius = radius + band * 0.6f,
            center = o,
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.6f)),
                start = Offset(o.x - radius, o.y - radius),
                end = Offset(o.x + radius, o.y + radius),
            ),
            radius = radius - 1.dp.toPx(),
            center = o,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}
