package com.sada.note.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.sada.note.theme.Cinema
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.app.rememberHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor

@Immutable
data class GlassTab(val icon: ImageVector, val label: String, val badge: Boolean = false)

private val BarHeight = 64.dp
private val PillInset = 4.dp

/**
 * The floating liquid-glass tab bar.
 *
 * At rest it is frosted glass with a soft pill under the selected tab. Touch it and the pill lifts
 * off the bar: it swells past the bar's edges and turns into a clear lens that magnifies and bends
 * whatever scrolls underneath. Drag the lens between tabs (it squashes and stretches with speed),
 * or tap a tab and the lens flies there; on release it springs back into the bar.
 */
@Composable
fun GlassNavBar(
    tabs: List<GlassTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val c = Cinema.colors
    val t = Cinema.type
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = LocalReduceMotion.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val barGlass = rememberGlassRenderer()
    val pillGlass = rememberGlassRenderer()
    val currentSelected by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)

    var width by remember { mutableFloatStateOf(0f) }
    var nodeInWindow by remember { mutableStateOf(Offset.Zero) }
    val pillX = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    var interacting by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }

    val count = tabs.size
    val insetPx = with(density) { PillInset.toPx() }
    fun tabWidth() = (width - insetPx * 2f) / count
    fun centerOf(index: Int): Float {
        val x = insetPx + tabWidth() * (index + 0.5f)
        return if (rtl) width - x else x
    }
    fun indexAt(x: Float): Int {
        val ltr = if (rtl) width - x else x
        return floor((ltr - insetPx) / tabWidth()).toInt().coerceIn(0, count - 1)
    }

    // Place the pill once the bar is measured; follow selection changes made elsewhere (back key).
    LaunchedEffect(width, rtl) {
        if (width <= 0f) return@LaunchedEffect
        pillX.snapTo(centerOf(currentSelected))
        initialized = true
    }
    LaunchedEffect(selected) {
        if (!initialized || interacting) return@LaunchedEffect
        val target = centerOf(selected)
        if (abs(pillX.targetValue - target) < 1f) return@LaunchedEffect
        launch { pillX.animateTo(target, spring(dampingRatio = 0.68f, stiffness = 260f)) }
        if (!reduceMotion) {
            lift.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 500f))
            delay(140)
            lift.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 240f))
        }
    }

    val liftSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 420f)
    val dropSpring = spring<Float>(dampingRatio = if (reduceMotion) 1f else 0.5f, stiffness = 260f)
    val travelSpring = spring<Float>(dampingRatio = if (reduceMotion) 1f else 0.66f, stiffness = 300f)
    val followSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 1600f)

    Box(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 10.dp)
            .fillMaxWidth()
            .height(BarHeight)
            .onSizeChanged { width = it.width.toFloat() }
            .onGloballyPositioned { nodeInWindow = it.positionInWindow() }
            .pointerInput(count, rtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    interacting = true
                    val startIndex = indexAt(down.position.x)
                    val first = centerOf(0)
                    val last = centerOf(count - 1)
                    val lo = minOf(first, last)
                    val hi = maxOf(first, last)
                    scope.launch { lift.animateTo(1f, liftSpring) }
                    var dragging = false
                    var hovered = indexAt(pillX.value)
                    val slop = viewConfiguration.touchSlop
                    // If the press starts on the pill, it is grabbed where it is; otherwise it
                    // chases the finger once a drag begins.
                    val grabOffset = (pillX.value - down.position.x).takeIf { abs(it) < tabWidth() / 2f } ?: 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!dragging && abs(change.position.x - down.position.x) > slop) dragging = true
                        if (dragging) {
                            change.consume()
                            val raw = change.position.x + grabOffset
                            // Rubber band past the first and last tab.
                            val x = when {
                                raw < lo -> lo - (lo - raw) * 0.25f
                                raw > hi -> hi + (raw - hi) * 0.25f
                                else -> raw
                            }
                            scope.launch { pillX.animateTo(x, followSpring) }
                            val now = indexAt(x)
                            if (now != hovered) {
                                hovered = now
                                haptics.tick()
                            }
                        }
                    }
                    val target = if (dragging) indexAt(pillX.targetValue) else startIndex
                    if (target != currentSelected) {
                        haptics.tick()
                        select(target)
                    }
                    scope.launch {
                        launch { pillX.animateTo(centerOf(target), travelSpring) }
                        // Stay lifted while flying to a distant tab, then melt back into the bar.
                        if (lift.value < 0.85f) lift.animateTo(1f, liftSpring)
                        val distance = abs(pillX.value - centerOf(target)) / tabWidth()
                        delay((90 + 110 * distance.coerceAtMost(2f)).toLong())
                        lift.animateTo(0f, dropSpring)
                        interacting = false
                    }
                }
            }
            .drawBehind {
                if (width <= 0f) return@drawBehind
                val h = size.height
                val corner = h / 2f
                val bar = Rect(Offset.Zero, size)

                // ---- The bar: frosted glass ----------------------------------------------
                drawSoftShadow(bar, corner, 14.dp.toPx(), c.shadow * 0.55f, offsetY = 3.dp.toPx())
                val glass = with(barGlass) {
                    frosted(
                        backdrop = backdrop,
                        nodeInWindow = nodeInWindow,
                        rect = bar,
                        cornerRadius = corner,
                        blurRadius = 22.dp.toPx(),
                        colorFilter = glassColorFilter(c.glassSaturation, c.glassBrightness),
                    )
                }
                val tint = if (glass && GlassSupport.blur) c.glassTint else c.glassTintSolid
                drawRoundRect(tint, cornerRadius = CornerRadius(corner))
                drawGlassSheen(bar, corner, if (c.isDark) 0.05f else 0.25f)
                drawGlassRim(bar, corner, 1.dp.toPx(), c.rimHighlight, c.rimBase)

                // ---- The pill: frosted at rest, a lens when lifted --------------------------
                val l = lift.value
                val la = l.coerceIn(0f, 1f)
                val tabW = tabWidth()
                val stretch = if (reduceMotion) 0f else (abs(pillX.velocity) / (tabW * 26f)).coerceAtMost(0.3f)
                val restW = tabW
                val restH = h - insetPx * 2f
                val pw = lerp(restW, tabW * 1.2f + 6.dp.toPx(), l) * (1f + stretch)
                val ph = lerp(restH, h * 1.32f, l) * (1f - stretch * 0.38f)
                val px = pillX.value
                val pill = Rect(px - pw / 2f, h / 2f - ph / 2f, px + pw / 2f, h / 2f + ph / 2f)
                val pr = ph / 2f

                val rest = 1f - la
                if (rest > 0.002f) {
                    drawRoundRect(
                        c.glassPill.copy(alpha = c.glassPill.alpha * rest),
                        topLeft = pill.topLeft,
                        size = pill.size,
                        cornerRadius = CornerRadius(pr),
                    )
                    drawGlassRim(pill, pr, 1.dp.toPx(), c.rimHighlight * 0.75f * rest, c.rimBase * 1.4f * rest)
                }
                if (la > 0.002f) {
                    drawSoftShadow(pill, pr, 10.dp.toPx(), c.shadow * la * 0.7f, offsetY = 4.dp.toPx())
                    if (GlassSupport.backdrop) {
                        with(pillGlass) {
                            lens(
                                backdrop = backdrop,
                                nodeInWindow = nodeInWindow,
                                rect = pill,
                                cornerRadius = pr,
                                depth = minOf(pw, ph) * 0.34f,
                                zoom = 1.22f,
                                strength = la,
                                dispersion = 0.7f,
                                alpha = la,
                            )
                        }
                        drawRoundRect(
                            (if (c.isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.12f)).let { it.copy(alpha = it.alpha * la) },
                            topLeft = pill.topLeft,
                            size = pill.size,
                            cornerRadius = CornerRadius(pr),
                        )
                    } else {
                        drawRoundRect(c.surfaceHigh.copy(alpha = la), topLeft = pill.topLeft, size = pill.size, cornerRadius = CornerRadius(pr))
                    }
                    drawGlassSheen(pill, pr, 0.14f * la)
                    drawGlassRim(pill, pr, 1.4.dp.toPx(), 0.95f * la, 0.3f * la)
                }
            },
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = PillInset),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                val tint by animateColorAsState(
                    if (isSelected) c.accent else c.onGlass,
                    animationSpec = tween(260),
                    label = "tabTint",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            this.selected = isSelected
                            onClick(tab.label) {
                                select(index)
                                true
                            }
                        }
                        .graphicsLayer {
                            // Content under the lens is magnified a touch, like the backdrop.
                            if (width > 0f) {
                                val near = (1f - abs(pillX.value - centerOf(index)) / tabWidth()).coerceIn(0f, 1f)
                                val s = 1f + 0.1f * lift.value.coerceIn(0f, 1.2f) * near
                                scaleX = s
                                scaleY = s
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                        if (tab.badge) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-2).dp)
                                    .size(9.dp)
                                    .background(c.danger, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tab.label,
                        // Five tabs share the bar: a slightly smaller label keeps every word whole.
                        style = if (tabs.size >= 5) t.label.copy(fontSize = 11.sp, letterSpacing = 0.sp) else t.label,
                        softWrap = false,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Size helper for screens: how much bottom padding keeps content clear of the bar. */
val GlassNavBarClearance = BarHeight + 10.dp + 24.dp
