package com.megatransition.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.graphics.rememberFrameTime

/** Clickable that squishes on press and springs back (no ripple). */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "bouncy",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/**
 * Staggered entrance: fades in, rises and settles. Re-plays when [key] changes.
 * Disabled automatically when "Reduce motion" is on.
 */
fun Modifier.entrance(
    index: Int = 0,
    key: Any? = Unit,
    distance: Dp = 28.dp,
    delayPerItem: Int = 55,
    durationMillis: Int = 620,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(key) {
        progress.animateTo(1f, tween(durationMillis, delayMillis = index * delayPerItem, easing = EaseOutCubic))
    }
    val dy = with(LocalDensity.current) { distance.toPx() }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * dy
        scaleX = 0.96f + 0.04f * p
        scaleY = 0.96f + 0.04f * p
    }
}

/** Reports this element's center in root coordinates (handy as a transition origin). */
fun Modifier.onRootCenter(onCenter: (Offset) -> Unit): Modifier =
    onGloballyPositioned { onCenter(it.boundsInRoot().center) }

/** A soft highlight sweeping across the content, e.g. for primary buttons. */
fun Modifier.shimmer(
    color: Color = Color.White.copy(alpha = 0.32f),
    periodSeconds: Float = 2.6f,
): Modifier = composed {
    val time by rememberFrameTime()
    drawWithContent {
        drawContent()
        val phase = (time / periodSeconds) % 1f
        val x = -size.width * 0.5f + size.width * 2f * phase
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, color, Color.Transparent),
                start = Offset(x - size.width * 0.35f, 0f),
                end = Offset(x + size.width * 0.35f, size.height),
            ),
            blendMode = BlendMode.SrcOver,
        )
    }
}
