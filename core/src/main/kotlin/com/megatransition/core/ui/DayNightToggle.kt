package com.megatransition.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.megatransition.core.app.rememberHaptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Day/night switch. The sun's rays retract and it cools into a cratered moon while clouds sink
 * away and stars fade in. [onToggle] receives the knob's destination in root coordinates, which
 * is the perfect origin for the screen transition.
 */
@Composable
fun DayNightToggle(
    isDark: Boolean,
    onToggle: (origin: Offset) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 76.dp,
    height: Dp = 40.dp,
    contentDescription: String = "Dark mode",
) {
    val progress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f),
        label = "dayNight",
    )
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.9f else 1f, spring(0.5f, 700f), label = "press")
    val haptics = rememberHaptics()

    Canvas(
        modifier
            .size(width, height)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .semantics { this.contentDescription = contentDescription }
            .toggleable(
                value = isDark,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
            ) {
                haptics.confirm()
                // Knob destination: right end when turning dark, left end when turning light.
                val r = bounds.height / 2f
                val x = if (!isDark) bounds.right - r else bounds.left + r
                onToggle(Offset(x, bounds.center.y))
            },
    ) {
        drawDayNight(progress)
    }
}

private val DayTop = Color(0xFF8FD3FF)
private val DayBottom = Color(0xFF3B95EF)
private val NightTop = Color(0xFF0A0F2E)
private val NightBottom = Color(0xFF2B2B72)
private val SunCore = Color(0xFFFFF4B8)
private val SunEdge = Color(0xFFFFB300)
private val MoonCore = Color(0xFFF6F8FF)
private val MoonEdge = Color(0xFFC3CCE6)

private fun DrawScope.drawDayNight(t: Float) {
    val w = size.width
    val h = size.height
    val r = h / 2f
    val track = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r, r))) }

    clipPath(track) {
        drawRect(Brush.verticalGradient(listOf(lerp(DayTop, NightTop, t), lerp(DayBottom, NightBottom, t))))

        // Stars twinkle in.
        val starAlpha = smooth(0.35f, 1f, t)
        if (starAlpha > 0f) {
            val stars = floatArrayOf(0.18f, 0.28f, 0.3f, 0.62f, 0.42f, 0.22f, 0.12f, 0.7f, 0.5f, 0.78f, 0.27f, 0.47f)
            for (i in stars.indices step 2) {
                val c = Offset(w * stars[i] * 0.85f, h * stars[i + 1])
                drawCircle(Color.White.copy(alpha = starAlpha * (0.55f + 0.45f * ((i / 2) % 2))), h * 0.035f, c)
            }
        }

        // Clouds sink and fade.
        val cloudAlpha = 1f - smooth(0f, 0.6f, t)
        if (cloudAlpha > 0f) {
            val dy = t * h * 0.7f
            val base = Offset(w * 0.72f, h * 0.86f + dy)
            drawCircle(Color.White.copy(alpha = 0.55f * cloudAlpha), h * 0.36f, base + Offset(-w * 0.1f, h * 0.02f))
            drawCircle(Color.White.copy(alpha = 0.9f * cloudAlpha), h * 0.3f, base)
            drawCircle(Color.White.copy(alpha = 0.9f * cloudAlpha), h * 0.24f, base + Offset(w * 0.12f, h * 0.06f))
            drawCircle(Color.White.copy(alpha = 0.9f * cloudAlpha), h * 0.22f, base + Offset(-w * 0.16f, h * 0.08f))
        }

        val pad = h * 0.12f
        val kr = r - pad
        val knob = Offset(pad + kr + (w - 2f * (pad + kr)) * t, h / 2f)

        // Warm halo for the sun, cool halo for the moon.
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE07A).copy(alpha = 0.6f * (1f - t)), Color.Transparent), knob, kr * 2.2f),
            kr * 2.2f,
            knob,
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFBFD4FF).copy(alpha = 0.45f * t), Color.Transparent), knob, kr * 2f),
            kr * 2f,
            knob,
        )

        // Rays retract while spinning.
        val rayAlpha = 1f - smooth(0f, 0.55f, t)
        if (rayAlpha > 0f) {
            rotate(degrees = t * 140f, pivot = knob) {
                for (i in 0 until 8) {
                    val a = (PI / 4 * i).toFloat()
                    val dir = Offset(cos(a), sin(a))
                    drawLine(
                        color = Color(0xFFFFE07A).copy(alpha = rayAlpha),
                        start = knob + dir * (kr * 1.18f),
                        end = knob + dir * (kr * (1.18f + 0.32f * (1f - t))),
                        strokeWidth = h * 0.055f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }

    // Knob body.
    val pad = h * 0.12f
    val kr = r - pad
    val knob = Offset(pad + kr + (w - 2f * (pad + kr)) * t, h / 2f)
    drawCircle(
        Brush.radialGradient(
            listOf(lerp(SunCore, MoonCore, t), lerp(SunEdge, MoonEdge, t)),
            center = knob - Offset(kr * 0.35f, kr * 0.35f),
            radius = kr * 1.7f,
        ),
        kr,
        knob,
    )
    // Craters appear on the moon.
    val crater = Color(0xFF8E9AC0).copy(alpha = 0.55f * smooth(0.4f, 1f, t))
    drawCircle(crater, kr * 0.22f, knob + Offset(kr * 0.28f, -kr * 0.22f))
    drawCircle(crater, kr * 0.14f, knob + Offset(-kr * 0.32f, kr * 0.3f))
    drawCircle(crater, kr * 0.1f, knob + Offset(kr * 0.18f, kr * 0.45f))
}

private fun smooth(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
