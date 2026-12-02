package com.sada.note.glass

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.megatransition.core.graphics.RuntimeShaderHandle
import com.megatransition.core.graphics.rememberRuntimeShader
import kotlin.math.ceil
import kotlin.math.floor

/*
 * LIQUID GLASS
 *
 * A glass surface has to see what is *behind* it. The screen content is recorded once per frame
 * into a [Backdrop] (a GraphicsLayer / RenderNode). Every glass element re-draws the part of that
 * layer that sits under it, through its own layer:
 *
 *   frosted  → blur RenderEffect + color matrix, clipped to the shape     (the bar, buttons)
 *   lens     → AGSL refraction RenderEffect: magnified middle, bent rim,  (the lifted tab pill)
 *              chromatic fringes
 *
 * Because layers reference the backdrop's RenderNode, scrolling content updates the glass on the
 * RenderThread without recomposing anything.
 *
 * Fallbacks: no blur below Android 12 (a denser tint instead), Canvas magnifier instead of the
 * refraction shader below Android 13, plain tint below Android 10.
 */

object GlassSupport {
    /** Drawing a RenderNode in a second place is reliable from Android 10. */
    val backdrop: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /** RenderEffect blur. */
    val blur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
}

/** What glass surfaces see through. Install it with [backdropSource] on the content behind them. */
@Stable
class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var windowOffset by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** Records this node's drawing so glass placed above it can refract and blur it. */
fun Modifier.backdropSource(backdrop: Backdrop): Modifier = this
    .onGloballyPositioned { backdrop.windowOffset = it.positionInWindow() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/** Saturation + brightness matrix: frosted glass looks richer than the content behind it. */
fun glassColorFilter(saturation: Float, brightness: Float): ColorFilter {
    val m = ColorMatrix().apply { setToSaturation(saturation) }
    val values = m.values
    val offset = brightness * 255f
    values[4] += offset
    values[9] += offset
    values[14] += offset
    return ColorFilter.colorMatrix(ColorMatrix(values))
}

private const val LENS_SKSL = """
uniform shader content;
uniform float2 center;     // lens center in layer pixels
uniform float2 halfSize;   // lens half extents
uniform float radius;      // corner radius
uniform float depth;       // width of the refracting rim
uniform float zoom;        // magnification of the flat middle
uniform float strength;    // 0 = flat glass, 1 = full lens
uniform float dispersion;  // chromatic aberration on the rim (0..1)

float sdf(float2 p) {
    float2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 coord) {
    float2 p = coord - center;
    float d = sdf(p);
    if (d > 1.0) return half4(0.0);

    float2 g = float2(sdf(p + float2(1.0, 0.0)) - sdf(p - float2(1.0, 0.0)),
                      sdf(p + float2(0.0, 1.0)) - sdf(p - float2(0.0, 1.0)));
    float2 n = g / max(length(g), 0.0001);

    // e: 1 on the rim, 0 once we are 'depth' pixels inside.
    float e = clamp(1.0 + d / depth, 0.0, 1.0);
    // Circular dome profile: flat in the middle, steep at the rim.
    float bend = 1.0 - sqrt(max(1.0 - e * e, 0.0));
    float z = mix(1.0, zoom, strength);
    float2 src = center + p / z + n * bend * depth * 1.15 * strength;

    float ca = bend * depth * 0.22 * dispersion * strength;
    half4 c = content.eval(src);
    half r = content.eval(src + n * ca).r;
    half b = content.eval(src - n * ca).b;
    half3 col = half3(r, c.g, b);

    // A faint brightening where the glass is thickest bends extra light toward the viewer.
    col += half3(0.06 * bend * strength);

    float mask = 1.0 - smoothstep(-1.0, 0.5, d);
    return half4(col * half(mask), half(mask) * c.a);
}
"""

/**
 * Draws glass shapes from a [Backdrop]. Holds its own layers, so keep one per glass element
 * (a bar and its pill each get one).
 */
@Stable
class GlassRenderer internal constructor(
    private val frostLayer: GraphicsLayer,
    private val lensLayer: GraphicsLayer,
    private val lensShader: RuntimeShaderHandle?,
) {
    /**
     * Blurred, tinted backdrop inside [rect] (local coordinates of the calling node, whose window
     * position is [nodeInWindow]). Returns false when glass is unsupported and only a tint should
     * be drawn.
     */
    fun DrawScope.frosted(
        backdrop: Backdrop,
        nodeInWindow: Offset,
        rect: Rect,
        cornerRadius: Float,
        blurRadius: Float,
        colorFilter: ColorFilter?,
        alpha: Float = 1f,
    ): Boolean {
        if (!GlassSupport.backdrop || alpha <= 0.002f) return GlassSupport.backdrop
        val ix = floor(rect.left)
        val iy = floor(rect.top)
        val w = ceil(rect.right - ix).toInt()
        val h = ceil(rect.bottom - iy).toInt()
        if (w <= 0 || h <= 0) return true
        val source = nodeInWindow - backdrop.windowOffset + Offset(ix, iy)
        frostLayer.renderEffect = if (GlassSupport.blur && blurRadius > 0.5f) {
            BlurEffect(blurRadius, blurRadius, TileMode.Clamp)
        } else {
            null
        }
        frostLayer.colorFilter = colorFilter
        frostLayer.alpha = alpha
        frostLayer.setRoundRectOutline(Offset(rect.left - ix, rect.top - iy), rect.size, cornerRadius)
        frostLayer.clip = true
        frostLayer.record(IntSize(w, h)) {
            translate(-source.x, -source.y) { drawLayer(backdrop.layer) }
        }
        frostLayer.topLeft = IntOffset(ix.toInt(), iy.toInt())
        drawLayer(frostLayer)
        return true
    }

    /**
     * A refracting lens: the backdrop under [rect] magnified by [zoom], its rim bending the
     * surroundings inward over [depth] pixels. [strength] blends from flat glass (0) to lens (1).
     */
    fun DrawScope.lens(
        backdrop: Backdrop,
        nodeInWindow: Offset,
        rect: Rect,
        cornerRadius: Float,
        depth: Float,
        zoom: Float,
        strength: Float,
        dispersion: Float,
        alpha: Float = 1f,
    ) {
        if (!GlassSupport.backdrop || alpha <= 0.002f || rect.width < 2f || rect.height < 2f) return
        // Room around the lens for the rim to pull content in from.
        val margin = ceil(depth * 1.4f)
        val ix = floor(rect.left - margin)
        val iy = floor(rect.top - margin)
        val w = ceil(rect.right + margin - ix).toInt()
        val h = ceil(rect.bottom + margin - iy).toInt()
        val source = nodeInWindow - backdrop.windowOffset + Offset(ix, iy)
        val localCenter = Offset(rect.center.x - ix, rect.center.y - iy)
        val shader = lensShader
        if (shader != null) {
            shader.setFloat2("center", localCenter.x, localCenter.y)
            shader.setFloat2("halfSize", rect.width / 2f, rect.height / 2f)
            shader.setFloat("radius", cornerRadius.coerceAtMost(minOf(rect.width, rect.height) / 2f))
            shader.setFloat("depth", depth.coerceAtLeast(1f))
            shader.setFloat("zoom", zoom)
            shader.setFloat("strength", strength.coerceIn(0f, 1.2f))
            shader.setFloat("dispersion", dispersion)
            lensLayer.renderEffect = shader.renderEffect("content")
            lensLayer.clip = false
            lensLayer.record(IntSize(w, h)) {
                translate(-source.x, -source.y) { drawLayer(backdrop.layer) }
            }
        } else {
            // Canvas magnifier: no bent rim, but the same zoom and shape.
            val z = 1f + (zoom - 1f) * strength.coerceIn(0f, 1f)
            lensLayer.renderEffect = null
            lensLayer.setRoundRectOutline(Offset(rect.left - ix, rect.top - iy), rect.size, cornerRadius)
            lensLayer.clip = true
            lensLayer.record(IntSize(w, h)) {
                scaleAround(z, localCenter) {
                    translate(-source.x, -source.y) { drawLayer(backdrop.layer) }
                }
            }
        }
        lensLayer.alpha = alpha
        lensLayer.topLeft = IntOffset(ix.toInt(), iy.toInt())
        drawLayer(lensLayer)
    }
}

private inline fun DrawScope.scaleAround(scale: Float, pivot: Offset, block: DrawScope.() -> Unit) {
    drawContext.transform.scale(scale, scale, pivot)
    block()
    drawContext.transform.scale(1f / scale, 1f / scale, pivot)
}

@Composable
fun rememberGlassRenderer(): GlassRenderer {
    val frost = rememberGraphicsLayer()
    val lens = rememberGraphicsLayer()
    val shader = rememberRuntimeShader(LENS_SKSL)
    return remember(frost, lens, shader) { GlassRenderer(frost, lens, shader) }
}

/**
 * The light-catching edge of a glass shape: bright where the key light (top-left) and its bounce
 * (bottom-right) hit, nearly invisible on the sides.
 */
fun DrawScope.drawGlassRim(
    rect: Rect,
    cornerRadius: Float,
    strokeWidth: Float,
    highlight: Float,
    base: Float,
    color: Color = Color.White,
) {
    val inset = strokeWidth / 2f
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to color.copy(alpha = highlight),
            0.3f to color.copy(alpha = base),
            0.7f to color.copy(alpha = base),
            1f to color.copy(alpha = highlight * 0.75f),
            start = rect.topLeft,
            end = Offset(rect.right, rect.bottom + rect.height),
        ),
        topLeft = Offset(rect.left + inset, rect.top + inset),
        size = Size(rect.width - strokeWidth, rect.height - strokeWidth),
        cornerRadius = CornerRadius((cornerRadius - inset).coerceAtLeast(0f)),
        style = Stroke(strokeWidth),
    )
}

/** Soft sheen across the upper half of a glass shape. */
fun DrawScope.drawGlassSheen(rect: Rect, cornerRadius: Float, alpha: Float, color: Color = Color.White) {
    if (alpha <= 0.002f) return
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to color.copy(alpha = alpha),
            0.55f to color.copy(alpha = 0f),
            startY = rect.top,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(cornerRadius),
    )
}

/** A soft drop shadow made of stacked translucent outlines (no blur needed). */
fun DrawScope.drawSoftShadow(rect: Rect, cornerRadius: Float, spread: Float, alpha: Float, offsetY: Float = 0f) {
    if (alpha <= 0.002f) return
    val steps = 6
    for (i in steps downTo 1) {
        val f = i / steps.toFloat()
        val grow = spread * f
        drawRoundRect(
            color = Color.Black.copy(alpha = alpha * (1f - f) * 0.5f),
            topLeft = Offset(rect.left - grow, rect.top - grow + offsetY),
            size = Size(rect.width + grow * 2f, rect.height + grow * 2f),
            cornerRadius = CornerRadius(cornerRadius + grow),
        )
    }
}
