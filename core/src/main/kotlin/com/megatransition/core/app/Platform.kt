package com.megatransition.core.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.megatransition.core.graphics.ShaderCompiler

/**
 * Everything the shared UI needs from the host platform. Android fills it in
 * [com.megatransition.core.platform.megaPlatformHooks]; previews and tests can use the defaults.
 */
@Immutable
class PlatformHooks(
    /** Predictive-back aware handler: progress 0..1 while the gesture runs, then back or cancel. */
    val backHandler: @Composable (
        enabled: Boolean,
        onProgress: (Float) -> Unit,
        onCancel: () -> Unit,
        onBack: () -> Unit,
    ) -> Unit = { _, _, _, _ -> },
    /** Called whenever the effective theme changes so status/navigation bar icons stay readable. */
    val setSystemBarsDark: (Boolean) -> Unit = {},
    /** Compiles AGSL/SkSL runtime shaders, or null when unsupported (Android < 13). */
    val shaderCompiler: ShaderCompiler? = null,
    val versionName: String = "1.0.0",
)

val LocalPlatformHooks = staticCompositionLocalOf { PlatformHooks() }

/** True when the user enabled "Reduce motion": decorative loops pause, transitions become fades. */
val LocalReduceMotion = compositionLocalOf { false }

val LocalHapticsEnabled = compositionLocalOf { true }

/** System back (with predictive-back progress on Android 14+). */
@Composable
fun MegaBackHandler(
    enabled: Boolean = true,
    onProgress: (Float) -> Unit = {},
    onCancel: () -> Unit = {},
    onBack: () -> Unit,
) {
    LocalPlatformHooks.current.backHandler(enabled, onProgress, onCancel, onBack)
}

@Stable
class Haptics internal constructor(private val perform: (HapticFeedbackType) -> Unit) {
    /** Light tick for selections. */
    fun tick() = perform(HapticFeedbackType.TextHandleMove)

    /** Stronger confirmation for primary toggles. */
    fun confirm() = perform(HapticFeedbackType.LongPress)
}

@Composable
fun rememberHaptics(): Haptics {
    val feedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(feedback, enabled) {
        Haptics { type -> if (enabled) feedback.performHapticFeedback(type) }
    }
}
