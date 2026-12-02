package com.sada.note.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sada.note.theme.Cinema
import com.megatransition.core.app.LocalReduceMotion

/**
 * Frosted glass button (circle or capsule) that turns into a lens while pressed: it swells, its
 * rim starts to bend the content behind it and springs back on release.
 */
@Composable
fun GlassButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = Cinema.colors
    val reduceMotion = LocalReduceMotion.current
    val glass = rememberGlassRenderer()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lift = remember { Animatable(0f) }
    var nodeInWindow by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(pressed) {
        if (pressed) {
            lift.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 520f))
        } else {
            lift.animateTo(0f, spring(dampingRatio = if (reduceMotion) 1f else 0.45f, stiffness = 300f))
        }
    }

    Box(
        modifier
            .onGloballyPositioned { nodeInWindow = it.positionInWindow() }
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .drawBehind {
                val l = lift.value
                val la = l.coerceIn(0f, 1f)
                val grow = 1f + 0.14f * l
                val w = size.width * grow
                val h = size.height * grow
                val rect = Rect(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)
                val r = h / 2f
                drawSoftShadow(rect, r, 8.dp.toPx(), c.shadow * (0.35f + 0.4f * la), offsetY = 2.dp.toPx())
                val ok = with(glass) {
                    frosted(backdrop, nodeInWindow, rect, r, 16.dp.toPx(), glassColorFilter(c.glassSaturation, c.glassBrightness), alpha = 1f - la)
                }
                if (la > 0.002f) {
                    with(glass) {
                        lens(backdrop, nodeInWindow, rect, r, minOf(w, h) * 0.3f, 1.18f, la, 0.6f, alpha = la)
                    }
                }
                val tint = if (ok && GlassSupport.blur) c.glassTint else c.glassTintSolid
                drawRoundRect(tint.copy(alpha = tint.alpha * (1f - la * 0.85f)), topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(r))
                drawGlassSheen(rect, r, 0.06f + 0.1f * la)
                drawGlassRim(rect, r, (1f + 0.4f * la).dp.toPx(), c.rimHighlight + (0.95f - c.rimHighlight) * la, c.rimBase + 0.15f * la)
            }
            .graphicsLayer {
                val s = 1f + 0.08f * lift.value
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
