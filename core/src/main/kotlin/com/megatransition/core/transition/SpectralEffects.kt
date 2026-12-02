package com.megatransition.core.transition

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.megatransition.core.graphics.RuntimeShaderHandle
import com.megatransition.core.graphics.ShaderCompiler
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Compiles a shader once per compiler and remembers failures (null = use the Canvas path). */
internal class ShaderCache(private val source: String) {
    private var compiler: ShaderCompiler? = null
    private var handle: RuntimeShaderHandle? = null

    fun get(c: ShaderCompiler?): RuntimeShaderHandle? {
        if (c == null) return null
        if (c !== compiler) {
            compiler = c
            handle = runCatching { c.compile(source) }.getOrNull()
        }
        return handle
    }
}

/** Hue (0..1) to a saturated spectral color. */
internal fun spectral(h: Float, alpha: Float = 1f): Color {
    val x = ((h % 1f) + 1f) % 1f * 6f
    val r = (kotlin.math.abs(x - 3f) - 1f).coerceIn(0f, 1f)
    val g = (2f - kotlin.math.abs(x - 2f)).coerceIn(0f, 1f)
    val b = (2f - kotlin.math.abs(x - 4f)).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

// =============================================================================================
// PRISM: the screen breaks into a lattice of glass triangles. A wave runs out from the touch:
// each facet flares with spectral edges, splits its colors apart, spins and shrinks to nothing.
// =============================================================================================

private const val PRISM_SKSL = """
uniform shader image;
uniform float2 resolution;
uniform float2 origin;
uniform float progress;
uniform float maxDist;
uniform float cell;

half3 hue(float h) {
    float3 k = abs(fract(float3(h) + float3(0.0, 2.0/3.0, 1.0/3.0)) * 6.0 - 3.0) - 1.0;
    return half3(clamp(k, 0.0, 1.0));
}

// Lattice coordinates of an equilateral triangle grid.
float2 toLattice(float2 p) {
    float v = p.y / (cell * 0.8660254);
    return float2(p.x / cell - v * 0.5, v);
}
float2 fromLattice(float2 l) {
    return float2((l.x + l.y * 0.5) * cell, l.y * cell * 0.8660254);
}
// Returns cell id (xy) and triangle half (z) for a lattice point.
float3 triOf(float2 l) {
    float2 c = floor(l);
    float2 f = l - c;
    return float3(c, step(1.0, f.x + f.y));
}

half4 main(float2 p) {
    float2 l = toLattice(p);
    float3 t = triOf(l);
    float2 cen = fromLattice(t.xy + (t.z > 0.5 ? float2(2.0/3.0) : float2(1.0/3.0)));
    float d = length(cen - origin) / maxDist;
    float jitter = fract(sin(dot(t.xy + t.z * 7.0, float2(12.9898, 78.233))) * 43758.5453);
    float local = clamp((progress * 1.55 - d * 0.75 - jitter * 0.1), 0.0, 1.0);
    if (local <= 0.0) return image.eval(p);
    if (local >= 0.999) return half4(0.0);

    float e = local * local;
    float k = max(1.0 - e, 0.001);
    float ang = e * (jitter - 0.5) * 2.4;
    float2 rel = (p - cen) / k;
    float2 src = cen + float2(rel.x * cos(ang) - rel.y * sin(ang), rel.x * sin(ang) + rel.y * cos(ang));
    float3 st = triOf(toLattice(src));
    if (distance(st, t) > 0.001) return half4(0.0);

    // Facet drifts outward and disperses: red, green and blue sample different places.
    float2 dir = normalize(cen - origin + float2(0.001));
    src -= dir * e * cell * 0.6;
    float spread = local * cell * 0.22;
    float2 side = float2(-dir.y, dir.x);
    half r = image.eval(src + side * spread).r;
    half g = image.eval(src).g;
    half b = image.eval(src - side * spread).b;
    half a = image.eval(src).a;
    half3 col = half3(r, g, b);

    // Distance to the triangle edges, from barycentric-ish coordinates in lattice space.
    float2 f = fract(toLattice(src));
    float edge = t.z > 0.5 ? min(min(1.0 - f.x, 1.0 - f.y), f.x + f.y - 1.0)
                           : min(min(f.x, f.y), 1.0 - f.x - f.y);
    float rim = (1.0 - smoothstep(0.0, 0.06, edge)) * smoothstep(0.0, 0.12, local) * (1.0 - smoothstep(0.35, 0.85, local));
    half3 spec = hue(d * 1.5 + jitter * 0.3 + progress * 0.8 + f.x * 0.4);
    col = mix(col, spec, half(rim * 0.75));
    col += spec * half(0.18 * sin(local * 3.14159));
    return half4(col, a) * half(1.0 - smoothstep(0.75, 1.0, local));
}
"""

internal object PrismEffect : RevealEffect {
    override val durationMillis = 1400
    private val cache = ShaderCache(PRISM_SKSL)

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val origin = originOr(spec)
        val maxDist = farthestCornerDistance(origin)
        val cell = size.minDimension / 5.2f
        val shader = cache.get(spec.shaders)
        if (shader != null) {
            shader.setShader("image", snapshot.shader)
            shader.setFloat2("resolution", size.width, size.height)
            shader.setFloat2("origin", origin.x, origin.y)
            shader.setFloat("progress", progress)
            shader.setFloat("maxDist", maxDist)
            shader.setFloat("cell", cell)
            drawRect(shader.brush())
        } else {
            drawPrismFallback(snapshot, progress, origin, maxDist, cell, spec.seed)
        }
        // A sweeping band of refracted light rides the wave front.
        val front = progress * 1.55f / 0.75f * maxDist
        if (progress in 0.02f..0.9f) {
            val fade = sin(progress / 0.9f * PI.toFloat())
            for (i in 0 until 6) {
                val r = front * (0.55f + i * 0.05f)
                drawCircle(spectral(i / 6f + progress, 0.18f * fade), r, origin, style = Stroke(size.minDimension * 0.012f))
            }
        }
    }

    private fun DrawScope.drawPrismFallback(snapshot: RevealSnapshot, progress: Float, origin: Offset, maxDist: Float, cell: Float, seed: Int) {
        val h = cell * 0.8660254f
        val rows = ceil(size.height / h).toInt() + 1
        val path = Path()
        for (v in -1..rows) {
            val uStart = floor(-v * 0.5f).toInt() - 2
            val uEnd = ceil(size.width / cell - v * 0.5f).toInt() + 1
            for (u in uStart..uEnd) {
                for (half in 0..1) {
                    val corners = if (half == 0) {
                        listOf(Offset(u.toFloat(), v.toFloat()), Offset(u + 1f, v.toFloat()), Offset(u.toFloat(), v + 1f))
                    } else {
                        listOf(Offset(u + 1f, v.toFloat()), Offset(u + 1f, v + 1f), Offset(u.toFloat(), v + 1f))
                    }.map { Offset((it.x + it.y * 0.5f) * cell, it.y * h) }
                    val cen = Offset(corners.sumOf { it.x.toDouble() }.toFloat() / 3f, corners.sumOf { it.y.toDouble() }.toFloat() / 3f)
                    if (cen.x < -cell || cen.x > size.width + cell || cen.y < -cell || cen.y > size.height + cell) continue
                    val d = (cen - origin).getDistance() / maxDist
                    val jitter = hash01(u, v * 2 + half, seed)
                    val local = (progress * 1.55f - d * 0.75f - jitter * 0.1f).coerceIn(0f, 1f)
                    if (local >= 0.999f) continue
                    if (local <= 0f) {
                        path.reset(); path.moveTo(corners[0].x, corners[0].y); path.lineTo(corners[1].x, corners[1].y); path.lineTo(corners[2].x, corners[2].y); path.close()
                        clipPath(path) { drawRect(snapshot.brush) }
                        continue
                    }
                    val e = local * local
                    val k = (1f - e).coerceAtLeast(0.001f)
                    val dir = (cen - origin).let { val l = it.getDistance().coerceAtLeast(0.001f); it / l }
                    path.reset()
                    path.moveTo(corners[0].x, corners[0].y)
                    path.lineTo(corners[1].x, corners[1].y)
                    path.lineTo(corners[2].x, corners[2].y)
                    path.close()
                    val alpha = 1f - smoothstep(0.75f, 1f, local)
                    withTransform({
                        translate(dir.x * e * cell * 0.6f, dir.y * e * cell * 0.6f)
                        rotate(e * (jitter - 0.5f) * 137f, cen)
                        scale(k, k, cen)
                    }) {
                        clipPath(path) {
                            drawRect(snapshot.brush, alpha = alpha)
                            if (local > 0f) drawRect(spectral(d * 1.5f + jitter * 0.3f + progress * 0.8f, 0.3f * sin(local * PI.toFloat())), blendMode = BlendMode.Screen)
                        }
                        val rim = smoothstep(0f, 0.12f, local) * (1f - smoothstep(0.35f, 0.85f, local))
                        if (rim > 0.01f) drawPath(path, spectral(d * 1.5f + progress, 0.8f * rim), style = Stroke(cell * 0.03f))
                    }
                }
            }
        }
    }
}

// =============================================================================================
// SINGULARITY: a black hole opens at the touch. Space around it is lensed; the old screen is
// squeezed and spun into a shrinking disk, an Einstein ring burns at the edge, then it is gone.
// =============================================================================================

private const val SINGULARITY_SKSL = """
uniform shader image;
uniform float2 resolution;
uniform float2 origin;
uniform float progress;
uniform float maxDist;
uniform float4 accent;

half3 hue(float h) {
    float3 k = abs(fract(float3(h) + float3(0.0, 2.0/3.0, 1.0/3.0)) * 6.0 - 3.0) - 1.0;
    return half3(clamp(k, 0.0, 1.0));
}

half4 main(float2 p) {
    float t = progress;
    float ease = t * t * (3.0 - 2.0 * t);
    float R = maxDist * (1.0 - ease) + 0.5;          // radius of what is left of the old frame
    float2 d = p - origin;
    float r = length(d);
    float horizon = min(R * 0.2, maxDist * 0.055) * smoothstep(0.0, 0.25, t);

    if (r > R) {
        // Outside the disk the new screen shows through, with a thin lensing halo.
        float halo = exp(-(r - R) / (maxDist * 0.025)) * smoothstep(0.0, 0.1, t);
        half h = half(halo * 0.6);
        return half4(hue(atan(d.y, d.x) / 6.2831 + t) * h, h);
    }
    if (r < horizon) return half4(0.0, 0.0, 0.0, 1.0);

    // Squeeze the whole old frame into the disk, swirl harder towards the horizon.
    float rn = r / R;
    float swirl = t * 9.0 * pow(1.0 - rn, 2.0) + t * 1.5;
    float lens = pow(rn, 1.0 + t * 0.8);                      // compress the middle
    float2 dir = d / max(r, 0.001);
    float ang = atan(dir.y, dir.x) + swirl;
    float srcR = lens * maxDist;
    float2 src = origin + float2(cos(ang), sin(ang)) * srcR;
    float ab = (1.0 - rn) * t * 14.0;                          // chromatic aberration near the core
    float2 tang = float2(-sin(ang), cos(ang));
    half4 c = image.eval(src);
    half3 col = half3(image.eval(src + tang * ab).r, c.g, image.eval(src - tang * ab).b);

    // Einstein ring at the rim, photon ring around the horizon, red shift inward.
    float rim = exp(-pow((R - r) / (maxDist * 0.03), 2.0)) * smoothstep(0.0, 0.15, t);
    float photon = exp(-pow((r - horizon * 1.25) / (horizon * 0.25 + 1.0), 2.0)) * smoothstep(0.05, 0.3, t);
    col = mix(col, col * half3(1.0, 0.55, 0.45), half(t * (1.0 - rn) * 0.8));
    col += hue(atan(d.y, d.x) / 6.2831 - t * 2.0) * half(rim * 0.9);
    col += half3(accent.rgb) * half(photon * 1.4) + half3(1.0) * half(photon * 0.5);
    float darken = 1.0 - smoothstep(horizon, horizon * 1.7, r);
    col *= half(1.0 - darken * 0.9);
    return half4(col, 1.0);
}
"""

internal object SingularityEffect : RevealEffect {
    override val durationMillis = 1500
    private val cache = ShaderCache(SINGULARITY_SKSL)

    override fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec) {
        val origin = originOr(spec)
        val maxDist = farthestCornerDistance(origin)
        val shader = cache.get(spec.shaders)
        // The last moments: the disk is a dot, it flashes and the flash fades out.
        val collapse = ((progress - 0.86f) / 0.14f).coerceIn(0f, 1f)
        if (shader != null) {
            shader.setShader("image", snapshot.shader)
            shader.setFloat2("resolution", size.width, size.height)
            shader.setFloat2("origin", origin.x, origin.y)
            shader.setFloat("progress", progress)
            shader.setFloat("maxDist", maxDist)
            shader.setColor("accent", spec.accent)
            drawRect(shader.brush(), alpha = 1f - collapse)
        } else {
            drawSingularityFallback(snapshot, progress, origin, maxDist, spec.accent, 1f - collapse)
        }
        if (collapse > 0f) {
            val r = maxDist * (0.05f + 0.5f * collapse)
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 1f - collapse), spec.accent.copy(alpha = 0.5f * (1f - collapse)), Color.Transparent), origin, r),
                r,
                origin,
            )
        }
    }

    private fun DrawScope.drawSingularityFallback(snapshot: RevealSnapshot, progress: Float, origin: Offset, maxDist: Float, accent: Color, alpha: Float) {
        val t = progress
        val ease = t * t * (3f - 2f * t)
        val radius = maxDist * (1f - ease) + 0.5f
        val k = (radius / maxDist).coerceAtLeast(0.001f)
        val horizon = minOf(radius * 0.2f, maxDist * 0.055f) * smoothstep(0f, 0.25f, t)
        val disk = Path().apply { addOval(Rect(origin, radius)) }
        clipPath(disk) {
            withTransform({
                rotate(t * 220f, origin)
                scale(k, k, origin)
            }) {
                drawRect(snapshot.brush, alpha = alpha)
            }
            // Swirl bands suggest the lensing the shader does per pixel.
            for (i in 0 until 10) {
                val rr = horizon + (radius - horizon) * (i + 0.5f) / 10f
                rotate(t * 360f * (1.5f - i / 10f), origin) {
                    drawArc(
                        spectral(i / 10f - t, 0.22f * alpha),
                        startAngle = i * 37f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = origin - Offset(rr, rr),
                        size = androidx.compose.ui.geometry.Size(rr * 2f, rr * 2f),
                        style = Stroke(maxDist * 0.01f),
                    )
                }
            }
        }
        if (horizon > 0.5f) {
            drawCircle(
                Brush.radialGradient(listOf(Color.Black, Color.Black, accent.copy(alpha = 0.8f * alpha), Color.Transparent), origin, horizon * 1.8f),
                horizon * 1.8f,
                origin,
            )
            drawCircle(Color.Black.copy(alpha = alpha), horizon, origin)
        }
        val ring = smoothstep(0f, 0.15f, t) * alpha
        for (i in 0 until 3) {
            drawCircle(spectral(i / 3f + t, 0.5f * ring), radius - i * maxDist * 0.006f, origin, style = Stroke(maxDist * 0.008f))
        }
        val sparks = 24
        for (i in 0 until sparks) {
            val a = (i.toFloat() / sparks) * 2f * PI.toFloat() + t * 6f
            val rr = radius * (0.4f + 0.6f * hash01(i, 3, 99))
            val pt = origin + Offset(cos(a), sin(a)) * rr
            drawCircle(accent.copy(alpha = 0.5f * alpha * (1f - t)), maxDist * 0.004f, pt)
        }
    }
}
