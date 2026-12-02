package com.megatransition.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.megatransition.core.app.rememberHaptics

/** Switch whose thumb stretches like jelly while it travels. Mirrors itself in RTL. */
@Composable
fun MegaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    track: Color,
    modifier: Modifier = Modifier,
    thumb: Color = Color.White,
) {
    val t by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.58f, stiffness = 420f), label = "switch")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptics = rememberHaptics()
    Canvas(
        modifier
            .size(54.dp, 32.dp)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) {
                haptics.tick()
                onCheckedChange(it)
            },
    ) {
        drawRoundRect(lerp(track, accent, t), cornerRadius = CornerRadius(size.height / 2f))
        val inset = 3.dp.toPx()
        val r = size.height / 2f - inset
        val stretch = 1f + 0.45f * (4f * t * (1f - t))
        val travel = (inset + r) + (size.width - 2f * (inset + r)) * t
        val cx = if (rtl) size.width - travel else travel
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = Offset(cx - r * stretch, size.height / 2f - r + 1.dp.toPx()),
            size = Size(2f * r * stretch, 2f * r),
            cornerRadius = CornerRadius(r),
        )
        drawRoundRect(
            color = thumb,
            topLeft = Offset(cx - r * stretch, size.height / 2f - r),
            size = Size(2f * r * stretch, 2f * r),
            cornerRadius = CornerRadius(r),
        )
    }
}

/**
 * Segmented control with a springy sliding thumb.
 * [onSelect] receives the tapped segment's center in root coordinates.
 */
@Composable
fun SegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (index: Int, origin: Offset) -> Unit,
    accent: Color,
    onAccent: Color,
    track: Color,
    content: Color,
    shape: Shape,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
) {
    val haptics = rememberHaptics()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(track),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * selectedIndex, spring(dampingRatio = 0.72f, stiffness = 380f), label = "segment")
        Box(
            Modifier
                .offset(x = offset)
                .width(segment)
                .fillMaxHeight()
                .padding(4.dp)
                .clip(shape)
                .background(accent),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                var center by remember { mutableStateOf(Offset.Unspecified) }
                val color by animateColorAsState(if (index == selectedIndex) onAccent else content, label = "segmentText")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onRootCenter { center = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (index != selectedIndex) haptics.tick()
                            onSelect(index, center)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = textStyle, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
