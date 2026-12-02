package com.megatransition.core.graphics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shader
import com.megatransition.core.app.LocalReduceMotion

/** A compiled runtime shader: AGSL on Android 13+, SkSL in desktop previews. */
interface RuntimeShaderHandle {
    fun setFloat(name: String, value: Float)
    fun setFloat2(name: String, x: Float, y: Float)

    /** Sets a `uniform float4` from a Compose color (r, g, b, a in 0..1). */
    fun setColor(name: String, color: Color)

    /** Brush reflecting the current uniforms; call again after changing them. */
    fun brush(): Brush

    /** Binds a child shader declared as `uniform shader [name];`, e.g. an [ImageShader]. */
    fun setShader(name: String, shader: Shader) {}

    /**
     * This shader as a layer effect: the layer's own pixels arrive in `uniform shader [childName];`.
     * Use it with `Modifier.graphicsLayer { renderEffect = ... }` to filter live content (a camera
     * preview, a whole screen). Call again after changing uniforms. Null when unsupported.
     */
    fun renderEffect(childName: String): RenderEffect? = null
}

fun interface ShaderCompiler {
    /** Returns null when runtime shaders are not available on this device. */
    fun compile(source: String): RuntimeShaderHandle?
}

val LocalShaderCompiler = staticCompositionLocalOf<ShaderCompiler?> { null }

/**
 * Compiles [source] once. Null means "draw your fallback": always provide one, because
 * Android 8 – 12 devices have no runtime shaders.
 */
@Composable
fun rememberRuntimeShader(source: String): RuntimeShaderHandle? {
    val compiler = LocalShaderCompiler.current
    return remember(compiler, source) {
        compiler?.let { runCatching { it.compile(source) }.getOrNull() }
    }
}

/**
 * Seconds since first composition, advanced once per frame. Read it inside draw lambdas
 * (`drawBehind`, `Canvas`, `graphicsLayer`) so only the draw phase re-runs, never composition.
 * Pauses while "Reduce motion" is on.
 */
@Composable
fun rememberFrameTime(paused: Boolean = LocalReduceMotion.current): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(paused) {
        if (paused) return@LaunchedEffect
        val base = time.floatValue
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                // Wrapped to keep float precision high in shaders after long sessions.
                time.floatValue = (base + (now - start) / 1_000_000_000f) % 3600f
            }
        }
    }
    return time
}
