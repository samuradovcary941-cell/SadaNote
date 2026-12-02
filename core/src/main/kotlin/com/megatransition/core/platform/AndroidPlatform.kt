package com.megatransition.core.platform

import android.graphics.RuntimeShader
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import com.megatransition.core.app.PlatformHooks
import com.megatransition.core.graphics.RuntimeShaderHandle
import com.megatransition.core.graphics.ShaderCompiler
import kotlinx.coroutines.CancellationException

/** Builds the [PlatformHooks] for an Android activity: predictive back, system bars, AGSL. */
fun ComponentActivity.megaPlatformHooks(): PlatformHooks = PlatformHooks(
    backHandler = { enabled, onProgress, onCancel, onBack ->
        val progress by rememberUpdatedState(onProgress)
        val cancel by rememberUpdatedState(onCancel)
        val back by rememberUpdatedState(onBack)
        PredictiveBackHandler(enabled) { events ->
            try {
                events.collect { progress(it.progress) }
                back()
            } catch (e: CancellationException) {
                cancel()
                throw e
            }
        }
    },
    setSystemBarsDark = { dark ->
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (dark) {
            SystemBarStyle.dark(transparent)
        } else {
            SystemBarStyle.light(transparent, transparent)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    },
    shaderCompiler = AndroidShaderCompiler,
    versionName = runCatching {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull() ?: "1.0.0",
)

/** AGSL runtime shaders on Android 13+; null below so callers draw their Canvas fallback. */
object AndroidShaderCompiler : ShaderCompiler {
    override fun compile(source: String): RuntimeShaderHandle? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { AgslShaderHandle(RuntimeShader(source)) }.getOrNull()
        } else {
            null
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslShaderHandle(private val shader: RuntimeShader) : RuntimeShaderHandle {
    private val brush = ShaderBrush(shader)

    override fun setFloat(name: String, value: Float) = shader.setFloatUniform(name, value)

    override fun setFloat2(name: String, x: Float, y: Float) = shader.setFloatUniform(name, x, y)

    override fun setColor(name: String, color: Color) =
        shader.setFloatUniform(name, color.red, color.green, color.blue, color.alpha)

    override fun brush(): Brush = brush

    override fun setShader(name: String, shader: Shader) = this.shader.setInputShader(name, shader)

    override fun renderEffect(childName: String): RenderEffect =
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, childName).asComposeRenderEffect()
}
