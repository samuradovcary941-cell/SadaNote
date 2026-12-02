package com.megatransition.core.transition

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.megatransition.core.graphics.ShaderCompiler
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow

/**
 * The catalogue of full-screen transitions. Every one of them works for theme switches,
 * language switches or any state change you wrap with [ScreenTransitionState.play].
 */
enum class RevealStyle {
    /** Circular reveal growing from the touch point, with a glowing rim. */
    Ripple,

    /** The new screen rises like water: layered waves, foam and bubbles. */
    Tide,

    /** The old screen breaks into tiles that flip away in 3D. */
    Shatter,

    /** The old screen dissolves into shrinking halftone dots. */
    Halftone,

    /** The old screen is folded away like a sheet of paper, from the nearest corner. */
    Fold,

    /** RGB-split slices jitter and drop out. */
    Glitch,

    /** Vertical slats rotate in perspective, like venetian blinds. */
    Blinds,

    /** An organic ink blot spreads from the touch point, flicking droplets ahead of it. */
    Ink,

    /** Rings spin and collapse into the touch point like a black hole. */
    Vortex,

    /** Hyperspace jump: the old frame rushes past with star streaks. */
    Warp,

    /** Theatre curtains gather to the sides with deepening pleats. */
    Curtain,

    /** The screen splits into glass prism facets that refract light into a spectrum and vanish. */
    Prism,

    /** A black hole lenses the old screen, swirls it past the event horizon and collapses. */
    Singularity,

    /** A drop of liquid glass swells from the touch point; its rim refracts the old screen away. */
    Lens,

    /** Plain cross-fade, used when "Reduce motion" is on. */
    Fade;

    val effect: RevealEffect
        get() = when (this) {
            Ripple -> RippleEffect
            Tide -> TideEffect
            Shatter -> ShatterEffect
            Halftone -> HalftoneEffect
            Fold -> FoldEffect
            Glitch -> GlitchEffect
            Blinds -> BlindsEffect
            Ink -> InkEffect
            Vortex -> VortexEffect
            Warp -> WarpEffect
            Curtain -> CurtainEffect
            Prism -> PrismEffect
            Singularity -> SingularityEffect
            Lens -> LensEffect
            Fade -> FadeEffect
        }

    companion object {
        /** Styles offered in the settings gallery. */
        val selectable: List<RevealStyle> = listOf(Ripple, Tide, Shatter, Halftone, Fold, Glitch, Blinds, Ink, Vortex, Warp, Curtain, Prism, Singularity, Lens)
    }
}

/** Per-run parameters handed to an effect. */
@Immutable
data class RevealSpec(
    /** Where the user touched, in root (window) pixels. Unspecified = screen center. */
    val origin: Offset = Offset.Unspecified,
    /** Glow / highlight color, usually the template accent. */
    val accent: Color = Color.White,
    /** True when the new screen is dark. */
    val towardsDark: Boolean = true,
    /** True when the old (outgoing) screen is dark, e.g. to pick the color of a folded page. */
    val fromDark: Boolean = !towardsDark,
    /** Randomness seed so every run looks a little different. */
    val seed: Int = 0,
    /** GPU shader compiler for effects that have a runtime-shader path (null = Canvas fallback). */
    val shaders: ShaderCompiler? = null,
)

/** The frozen "before" frame plus a brush that paints it at its original position. */
class RevealSnapshot(val image: ImageBitmap) {
    /** The frame as a shader, e.g. to feed a runtime shader's `uniform shader image;`. */
    val shader: Shader = ImageShader(image, TileMode.Clamp, TileMode.Clamp)
    val brush: ShaderBrush = ShaderBrush(shader)
}

/**
 * A transition effect. It only has to draw what is *left* of the old screen at a given
 * [progress]; the new screen is already rendered live underneath.
 */
interface RevealEffect {
    val durationMillis: Int

    /** @param progress linear time fraction 0 → 1; apply your own easing. */
    fun DrawScope.drawOutgoing(snapshot: RevealSnapshot, progress: Float, spec: RevealSpec)
}

// ---------------------------------------------------------------------------------------------
// Small math helpers shared by the effects.
// ---------------------------------------------------------------------------------------------

internal fun DrawScope.originOr(spec: RevealSpec, fallback: Offset = center): Offset =
    if (spec.origin.isSpecified) spec.origin else fallback

internal fun DrawScope.farthestCornerDistance(o: Offset): Float = max(
    max(hypot(o.x, o.y), hypot(size.width - o.x, o.y)),
    max(hypot(o.x, size.height - o.y), hypot(size.width - o.x, size.height - o.y)),
)

/** Deterministic hash → [0, 1). Cheap and allocation-free, good enough for visuals. */
internal fun hash01(a: Int, b: Int, seed: Int): Float {
    var h = seed xor (a * -0x61c88647) xor (b * 0x27d4eb2d)
    h = (h xor (h ushr 15)) * 0x2c1b3c6d
    h = (h xor (h ushr 12)) * 0x297a2d39
    h = h xor (h ushr 15)
    return (h ushr 8) / 16_777_216f
}

internal fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

internal fun easeOutCubic(t: Float): Float = 1f - (1f - t).pow(3)

internal fun easeInCubic(t: Float): Float = t * t * t

internal fun easeInQuad(t: Float): Float = t * t

internal fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
