package com.megatransition.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.graphics.LocalShaderCompiler
import com.megatransition.core.transition.RevealSnapshot
import com.megatransition.core.transition.RevealSpec
import com.megatransition.core.transition.RevealStyle
import kotlin.math.roundToInt

/** Colors of the miniature mock screen used by [RevealPreview]. */
@Immutable
data class MockPalette(
    val background: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val text: Color,
    val accent: Color,
    val accent2: Color,
)

/**
 * A tiny, endlessly looping demo of a [RevealStyle]: a mock light screen transforms into a mock
 * dark screen and back, using the exact same effect code as the real full-screen transition.
 */
@Composable
fun RevealPreview(
    style: RevealStyle,
    light: MockPalette,
    dark: MockPalette,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val effect = style.effect
    val shaders = LocalShaderCompiler.current
    val holdMillis = 700
    val cycleMillis = effect.durationMillis + holdMillis
    val paused = LocalReduceMotion.current
    val loop by rememberInfiniteTransition(label = "preview").animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(cycleMillis * 2, easing = LinearEasing)),
        label = "previewLoop",
    )
    Spacer(
        modifier.drawWithCache {
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            val lightShot = RevealSnapshot(mockScreen(w, h, light, this))
            val darkShot = RevealSnapshot(mockScreen(w, h, dark, this))
            val origin = Offset(size.width * 0.8f, size.height * 0.1f)
            onDrawBehind {
                val phase = if (paused) 0.5f else loop
                val forward = phase < 1f
                val local = phase - if (forward) 0f else 1f
                val hold = holdMillis.toFloat() / cycleMillis
                val progress = ((local - hold) / (1f - hold)).coerceIn(0f, 1f)
                val old = if (forward) lightShot else darkShot
                val new = if (forward) darkShot else lightShot
                drawImage(new.image)
                with(effect) {
                    drawOutgoing(old, progress, RevealSpec(origin = origin, accent = accent, towardsDark = forward, fromDark = !forward, seed = 42, shaders = shaders))
                }
            }
        },
    )
}

/** Paints a generic app screen (header, avatar, hero card, list) into a bitmap. */
internal fun mockScreen(width: Int, height: Int, p: MockPalette, density: Density): ImageBitmap {
    val image = ImageBitmap(width, height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
        val u = size.width / 20f
        drawRect(Brush.verticalGradient(listOf(p.background, p.backgroundBottom)))
        // Header.
        drawRoundRect(p.text.copy(alpha = 0.85f), Offset(u * 1.6f, u * 2.4f), Size(u * 8f, u * 1.2f), CornerRadius(u * 0.6f))
        drawRoundRect(p.text.copy(alpha = 0.35f), Offset(u * 1.6f, u * 4.2f), Size(u * 5.5f, u * 0.8f), CornerRadius(u * 0.4f))
        drawCircle(p.accent2, u * 1.4f, Offset(size.width - u * 3f, u * 3.2f))
        // Hero card.
        val heroTop = u * 6.6f
        drawRoundRect(
            Brush.linearGradient(listOf(p.accent, p.accent2), Offset(0f, heroTop), Offset(size.width, heroTop + u * 8f)),
            Offset(u * 1.6f, heroTop),
            Size(size.width - u * 3.2f, u * 8f),
            CornerRadius(u * 1.6f),
        )
        drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(u * 3f, heroTop + u * 1.6f), Size(u * 6f, u * 1.1f), CornerRadius(u * 0.5f))
        drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(u * 3f, heroTop + u * 3.3f), Size(u * 9f, u * 0.7f), CornerRadius(u * 0.35f))
        // List rows.
        var y = heroTop + u * 10f
        repeat(4) { i ->
            if (y + u * 4f > size.height) return@repeat
            drawRoundRect(p.surface, Offset(u * 1.6f, y), Size(size.width - u * 3.2f, u * 3.6f), CornerRadius(u * 1.1f))
            drawCircle(if (i % 2 == 0) p.accent else p.accent2, u * 1.0f, Offset(u * 3.6f, y + u * 1.8f))
            drawRoundRect(p.text.copy(alpha = 0.7f), Offset(u * 5.6f, y + u * 1.0f), Size(u * (7f + i), u * 0.7f), CornerRadius(u * 0.35f))
            drawRoundRect(p.text.copy(alpha = 0.3f), Offset(u * 5.6f, y + u * 2.1f), Size(u * 5f, u * 0.6f), CornerRadius(u * 0.3f))
            y += u * 4.4f
        }
    }
    return image
}
