package com.sada.note.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.i18n.sadaStrings
import com.megatransition.core.graphics.lighten
import com.megatransition.core.i18n.LocalAppLanguage

/** Accent choices offered in Settings. Amber matches the Sada Note logo. */
val CinemaAccents = listOf(
    Color(0xFFF2A100), // Sada amber (from the logo)
    Color(0xFF1E8BFF), // Signal blue
    Color(0xFFE5484D), // Premiere red
    Color(0xFFF5A524), // Marquee amber
    Color(0xFF17C3A2), // Teal
    Color(0xFF8E6CF7), // Violet
    Color(0xFFEC5FA6), // Rose
)

/** Dark ink on bright accents (amber, teal), white on deep ones. */
fun onAccentFor(accent: Color): Color = if (accent.luminance() > 0.4f) Color(0xFF142038) else Color.White

fun cinemaAccent(index: Int): Color = CinemaAccents[index.coerceIn(0, CinemaAccents.lastIndex)]

@Immutable
data class CinemaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    /** Tint laid over the blurred backdrop of glass surfaces. */
    val glassTint: Color,
    /** Tint used instead when the device cannot blur (Android 11 and older). */
    val glassTintSolid: Color,
    /** Resting tab pill inside the bar. */
    val glassPill: Color,
    val rimHighlight: Float,
    val rimBase: Float,
    val glassSaturation: Float,
    val glassBrightness: Float,
    /** Icons and labels on glass. */
    val onGlass: Color,
    val shadow: Float,
    /** Pipeline colors: waiting, listed on FunPay, sold. */
    val wait: Color,
    val listed: Color,
    val sold: Color,
    val danger: Color,
)

fun cinemaColors(dark: Boolean, accent: Color): CinemaColors = if (dark) {
    CinemaColors(
        isDark = true,
        background = Color(0xFF0A0B0F),
        surface = Color(0xFF15171D),
        surfaceHigh = Color(0xFF1E2129),
        text = Color(0xFFF5F6F8),
        textSecondary = Color(0xFFA3A8B4),
        textTertiary = Color(0xFF6B7180),
        accent = accent.lighten(0.04f),
        onAccent = onAccentFor(accent),
        divider = Color.White.copy(alpha = 0.08f),
        glassTint = Color(0xFF16181E).copy(alpha = 0.38f),
        glassTintSolid = Color(0xFF1A1C22).copy(alpha = 0.94f),
        glassPill = Color.White.copy(alpha = 0.09f),
        rimHighlight = 0.42f,
        rimBase = 0.10f,
        glassSaturation = 1.35f,
        glassBrightness = -0.04f,
        onGlass = Color.White,
        shadow = 0.55f,
        wait = Color(0xFF8A94A6),
        listed = Color(0xFF4F86FF),
        sold = Color(0xFF22C483),
        danger = Color(0xFFFF6B5E),
    )
} else {
    CinemaColors(
        isDark = false,
        background = Color(0xFFF3F4F7),
        surface = Color.White,
        surfaceHigh = Color(0xFFE8EAF0),
        text = Color(0xFF0E1015),
        textSecondary = Color(0xFF5A6070),
        textTertiary = Color(0xFF9097A6),
        accent = accent,
        onAccent = onAccentFor(accent),
        divider = Color(0xFF0E1015).copy(alpha = 0.08f),
        glassTint = Color.White.copy(alpha = 0.42f),
        glassTintSolid = Color.White.copy(alpha = 0.94f),
        glassPill = Color.White.copy(alpha = 0.7f),
        rimHighlight = 0.95f,
        rimBase = 0.45f,
        glassSaturation = 1.5f,
        glassBrightness = 0.06f,
        onGlass = Color(0xFF14161C),
        shadow = 0.22f,
        wait = Color(0xFF8A94A6),
        listed = Color(0xFF2F6BFF),
        sold = Color(0xFF12A26B),
        danger = Color(0xFFD2352B),
    )
}

@Immutable
data class CinemaType(
    val display: TextStyle,
    val headline: TextStyle,
    val section: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val overline: TextStyle,
)

fun cinemaType(): CinemaType {
    val font = CinemaFonts.Manrope
    return CinemaType(
        display = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp),
        headline = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
        section = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
        title = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp),
        caption = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, lineHeight = 17.sp),
        label = TextStyle(fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 15.sp),
        button = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp),
        overline = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.4.sp),
    )
}

// Dynamic so every reader (including lazy list items) updates on theme/accent changes.
val LocalCinemaColors = compositionLocalOf { cinemaColors(true, CinemaAccents[0]) }
val LocalCinemaType = staticCompositionLocalOf { cinemaType() }

/** Shorthand: `Cinema.colors.text`, `Cinema.type.section`. */
object Cinema {
    val colors: CinemaColors
        @Composable get() = LocalCinemaColors.current
    val type: CinemaType
        @Composable get() = LocalCinemaType.current
}

@Composable
fun CinemaTheme(dark: Boolean, accentIndex: Int, content: @Composable () -> Unit) {
    val colors = remember(dark, accentIndex) { cinemaColors(dark, cinemaAccent(accentIndex)) }
    val type = remember { cinemaType() }
    val strings = sadaStrings(LocalAppLanguage.current)
    val scheme = if (dark) {
        darkColorScheme(primary = colors.accent, background = colors.background, surface = colors.surface, onBackground = colors.text, onSurface = colors.text)
    } else {
        lightColorScheme(primary = colors.accent, background = colors.background, surface = colors.surface, onBackground = colors.text, onSurface = colors.text)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalCinemaColors provides colors,
            LocalCinemaType provides type,
            LocalSadaStrings provides strings,
            LocalContentColor provides colors.text,
            content = content,
        )
    }
}
