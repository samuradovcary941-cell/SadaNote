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

/** Accent choices. The first is the new cobalt dashboard palette. */
val CinemaAccents = listOf(
    Color(0xFF4054CF), // Cobalt (default)
    Color(0xFF117FCE), // Signal blue
    Color(0xFFE5484D), // Premiere red
    Color(0xFFF5A524), // Marquee amber
    Color(0xFF17C3A2), // Teal
    Color(0xFF8E6CF7), // Violet
    Color(0xFFEC5FA6), // Rose
)

/** Dark ink on bright accents (amber, teal), white on deep ones. */
fun onAccentFor(accent: Color): Color = if (accent.luminance() >= 0.18f) Color(0xFF0A101C) else Color.White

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
    val effectiveAccent = if (accent == CinemaAccents.first()) Color(0xFF94C8FF) else accent.lighten(0.10f)
    CinemaColors(
        isDark = true,
        background = Color(0xFF0C111B),
        surface = Color(0xFF151E2D),
        surfaceHigh = Color(0xFF202D40),
        text = Color(0xFFF2F5FC),
        textSecondary = Color(0xFFB2BFD3),
        textTertiary = Color(0xFF8797B0),
        accent = effectiveAccent,
        onAccent = onAccentFor(effectiveAccent),
        divider = Color(0xFF2B394F),
        glassTint = Color(0xFF151E2D).copy(alpha = 0.38f),
        glassTintSolid = Color(0xFF151E2D).copy(alpha = 0.94f),
        glassPill = Color.White.copy(alpha = 0.09f),
        rimHighlight = 0.42f,
        rimBase = 0.10f,
        glassSaturation = 1.35f,
        glassBrightness = -0.04f,
        onGlass = Color.White,
        shadow = 0.55f,
        wait = Color(0xFFD4A14A),
        listed = Color(0xFF8DAAFF),
        sold = Color(0xFF52D8A4),
        danger = Color(0xFFFF6B5E),
    )
} else {
    CinemaColors(
        isDark = false,
        background = Color(0xFFF4F7FB),
        surface = Color.White,
        surfaceHigh = Color(0xFFEBF0F7),
        text = Color(0xFF132038),
        textSecondary = Color(0xFF4D5E78),
        textTertiary = Color(0xFF5D6E86),
        accent = accent,
        onAccent = onAccentFor(accent),
        divider = Color(0xFFD8E1EF),
        glassTint = Color.White.copy(alpha = 0.42f),
        glassTintSolid = Color.White.copy(alpha = 0.94f),
        glassPill = Color.White.copy(alpha = 0.7f),
        rimHighlight = 0.95f,
        rimBase = 0.45f,
        glassSaturation = 1.5f,
        glassBrightness = 0.06f,
        onGlass = Color(0xFF132038),
        shadow = 0.22f,
        wait = Color(0xFF926310),
        listed = Color(0xFF4054CF),
        sold = Color(0xFF147A55),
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
    val font = androidx.compose.ui.text.font.FontFamily.SansSerif
    return CinemaType(
        display = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp),
        headline = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp),
        section = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
        title = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp),
        body = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp),
        caption = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
        label = TextStyle(fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp),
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
    val ctx=androidx.compose.ui.platform.LocalContext.current
    val black=remember { amoled.apply { value=ctx.getSharedPreferences("screen",0).getBoolean("black",false) } }.value
    val colors = remember(dark, accentIndex,black) {
        val base=cinemaColors(dark || black, cinemaAccent(accentIndex))
        if(black) base.copy(background=Color.Black) else base
    }
    val type = remember { cinemaType() }
    val strings = sadaStrings(LocalAppLanguage.current)
    val scheme = if (dark || black) {
        darkColorScheme(primary = colors.accent, onPrimary = colors.onAccent, background = colors.background, surface = colors.surface, onBackground = colors.text, onSurface = colors.text, surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.textSecondary, outline = colors.divider, error = colors.danger)
    } else {
        lightColorScheme(primary = colors.accent, onPrimary = colors.onAccent, background = colors.background, surface = colors.surface, onBackground = colors.text, onSurface = colors.text, surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.textSecondary, outline = colors.divider, error = colors.danger)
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

internal val amoled=androidx.compose.runtime.mutableStateOf(false)
