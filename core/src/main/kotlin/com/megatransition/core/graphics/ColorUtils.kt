package com.megatransition.core.graphics

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Rotates the hue (HSL) by [degrees], keeping saturation, lightness and alpha. */
fun Color.shiftHue(degrees: Float): Color {
    val hsl = toHsl()
    val hue = ((hsl[0] + degrees) % 360f + 360f) % 360f
    return Color.hsl(hue, hsl[1], hsl[2], alpha)
}

/** Mixes towards white by [fraction] (0..1). */
fun Color.lighten(fraction: Float): Color = lerp(this, Color.White.copy(alpha = alpha), fraction)

/** Mixes towards black by [fraction] (0..1). */
fun Color.darken(fraction: Float): Color = lerp(this, Color.Black.copy(alpha = alpha), fraction)

private fun Color.toHsl(): FloatArray {
    val r = red
    val g = green
    val b = blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    if (max == min) return floatArrayOf(0f, 0f, l)
    val d = max - min
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> (g - b) / d + (if (g < b) 6f else 0f)
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}
