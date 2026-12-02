package com.megatransition.core.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.megatransition.core.graphics.LocalShaderCompiler
import com.megatransition.core.graphics.ShaderCompiler
import com.megatransition.core.i18n.AppLanguage
import com.megatransition.core.i18n.ProvideAppLanguage
import com.megatransition.core.settings.AppSettings
import com.megatransition.core.settings.SettingsController
import com.megatransition.core.settings.ThemeMode
import com.megatransition.core.transition.RevealSpec
import com.megatransition.core.transition.RevealStyle
import com.megatransition.core.transition.ScreenTransitionHost
import com.megatransition.core.transition.ScreenTransitionState
import com.megatransition.core.transition.rememberScreenTransitionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * One-line APIs for the UI: every visual state change goes through the transition engine.
 *
 * ```
 * val actions = LocalMegaActions.current
 * DayNightToggle(isDark, onToggle = { origin -> actions.toggleDark(origin) })
 * ```
 */
@Stable
class MegaActions internal constructor(
    private val controller: SettingsController,
    private val transition: ScreenTransitionState,
    private val scope: CoroutineScope,
    /** The template's signature theme transition. */
    val signatureStyle: RevealStyle,
    /** Transition used when the language changes. */
    val languageStyle: RevealStyle,
) {
    internal var systemDark by mutableStateOf(false)
    internal var systemLanguageTag by mutableStateOf("en")
    internal var accent by mutableStateOf(Color.White)
    internal var shaderCompiler: ShaderCompiler? = null

    val settings: AppSettings get() = controller.settings
    val isDark: Boolean get() = settings.themeMode.isDark(systemDark)
    val language: AppLanguage get() = AppLanguage.resolve(settings.language, systemLanguageTag)
    val revealStyle: RevealStyle get() = settings.revealStyle ?: signatureStyle
    val isTransitionRunning: Boolean get() = transition.isRunning

    /** Plain settings update, no transition. */
    fun update(transform: (AppSettings) -> AppSettings) = controller.update(transform)

    fun setThemeMode(mode: ThemeMode, origin: Offset = Offset.Unspecified) {
        val target = mode.isDark(systemDark)
        if (target == isDark) {
            update { it.copy(themeMode = mode) }
            return
        }
        play(revealStyle, origin, towardsDark = target) { update { it.copy(themeMode = mode) } }
    }

    fun toggleDark(origin: Offset = Offset.Unspecified) =
        setThemeMode(if (isDark) ThemeMode.Light else ThemeMode.Dark, origin)

    /** Flips the theme with a specific style, so users can try effects from the gallery. */
    fun previewStyle(style: RevealStyle, origin: Offset = Offset.Unspecified) {
        val target = !isDark
        play(style, origin, towardsDark = target) {
            update { it.copy(themeMode = if (target) ThemeMode.Dark else ThemeMode.Light) }
        }
    }

    fun setLanguage(choice: AppLanguage?, origin: Offset = Offset.Unspecified) {
        if (choice == settings.language) return
        val visibleChange = AppLanguage.resolve(choice, systemLanguageTag) != language
        if (!visibleChange) {
            update { it.copy(language = choice) }
            return
        }
        play(languageStyle, origin, towardsDark = isDark) { update { it.copy(language = choice) } }
    }

    /** Changes the accent color with a quick transition from the tapped swatch. */
    fun setAccent(index: Int, origin: Offset = Offset.Unspecified) {
        if (index == settings.accentIndex) return
        play(revealStyle, origin, towardsDark = isDark, speed = 1.35f) { update { it.copy(accentIndex = index) } }
    }

    fun resetSettings(origin: Offset = Offset.Unspecified) {
        play(revealStyle, origin, towardsDark = AppSettings().themeMode.isDark(systemDark)) {
            update { AppSettings(onboardingDone = it.onboardingDone) }
        }
    }

    /** Run any state change (navigation, content swap...) through a full-screen effect. */
    fun transition(
        style: RevealStyle = revealStyle,
        origin: Offset = Offset.Unspecified,
        speed: Float = 1f,
        change: () -> Unit,
    ) = play(style, origin, isDark, speed, change)

    internal fun play(
        style: RevealStyle,
        origin: Offset,
        towardsDark: Boolean,
        speed: Float = 1f,
        change: () -> Unit,
    ) {
        val effective = if (settings.reduceMotion) RevealStyle.Fade else style
        val spec = RevealSpec(
            origin = origin,
            accent = accent,
            towardsDark = towardsDark,
            fromDark = isDark,
            seed = Random.nextInt(),
            shaders = shaderCompiler,
        )
        scope.launch { transition.play(effective.effect, spec, speed, change) }
    }
}

val LocalMegaActions = staticCompositionLocalOf<MegaActions> {
    error("LocalMegaActions is only available inside MegaRoot { }")
}

/**
 * Root of every template: resolves theme + language (with RTL), provides [MegaActions] and hosts
 * the full-screen transition layer. System theme/language changes are animated as well.
 *
 * @param accentColor maps the stored accent index to a color for the current darkness.
 * @param content receives `isDark` so the template can pick its palette.
 */
@Composable
fun MegaRoot(
    controller: SettingsController,
    systemLanguageTag: String,
    signatureStyle: RevealStyle,
    languageStyle: RevealStyle,
    accentColor: (index: Int, dark: Boolean) -> Color,
    hooks: PlatformHooks = PlatformHooks(),
    content: @Composable (isDark: Boolean) -> Unit,
) {
    val transition = rememberScreenTransitionState()
    val scope = rememberCoroutineScope()
    val actions = remember(controller, transition, scope, signatureStyle, languageStyle) {
        MegaActions(controller, transition, scope, signatureStyle, languageStyle)
    }

    // The system values lag behind the real ones until their transition has captured the old frame.
    val systemDark = isSystemInDarkTheme()
    var appliedSystemDark by remember { mutableStateOf(systemDark) }
    var appliedSystemLanguage by remember { mutableStateOf(systemLanguageTag) }

    val settings = controller.settings
    val dark = settings.themeMode.isDark(appliedSystemDark)
    val language = AppLanguage.resolve(settings.language, appliedSystemLanguage)
    val accent = accentColor(settings.accentIndex, dark)

    SideEffect {
        actions.systemDark = appliedSystemDark
        actions.systemLanguageTag = appliedSystemLanguage
        actions.accent = accent
        actions.shaderCompiler = hooks.shaderCompiler
    }

    LaunchedEffect(systemDark) {
        if (systemDark == appliedSystemDark) return@LaunchedEffect
        if (controller.settings.themeMode == ThemeMode.System) {
            actions.play(actions.revealStyle, Offset.Unspecified, towardsDark = systemDark) {
                appliedSystemDark = systemDark
            }
        } else {
            appliedSystemDark = systemDark
        }
    }

    LaunchedEffect(systemLanguageTag) {
        if (systemLanguageTag == appliedSystemLanguage) return@LaunchedEffect
        if (controller.settings.language == null) {
            actions.play(languageStyle, Offset.Unspecified, towardsDark = dark) {
                appliedSystemLanguage = systemLanguageTag
            }
        } else {
            appliedSystemLanguage = systemLanguageTag
        }
    }

    LaunchedEffect(dark) { hooks.setSystemBarsDark(dark) }

    CompositionLocalProvider(
        LocalMegaActions provides actions,
        LocalPlatformHooks provides hooks,
        LocalShaderCompiler provides hooks.shaderCompiler,
        LocalReduceMotion provides settings.reduceMotion,
        LocalHapticsEnabled provides settings.haptics,
    ) {
        ProvideAppLanguage(language) {
            ScreenTransitionHost(transition, Modifier.fillMaxSize()) {
                content(dark)
            }
        }
    }
}
