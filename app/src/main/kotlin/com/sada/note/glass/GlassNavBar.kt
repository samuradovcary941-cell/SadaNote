package com.sada.note.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics

@Immutable
data class GlassTab(val icon: ImageVector, val label: String, val badge: Boolean = false)

private val BarHeight = 68.dp

/** Solid, high-contrast navigation; keep existing call sites and bottom-inset contract. */
@Composable
fun GlassNavBar(
    tabs: List<GlassTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val c = Cinema.colors
    val t = Cinema.type
    val haptics = rememberHaptics()
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 12.dp).padding(bottom = 8.dp)
            .fillMaxWidth().height(BarHeight)
            .clip(shape).background(c.surface).border(1.dp, c.divider, shape)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val active = selected == index
            val tint by animateColorAsState(if (active) c.accent else c.textSecondary, label = "navTint")
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(15.dp))
                    .selectable(selected = active, role = Role.Tab, onClick = {
                        if (!active) { haptics.tick(); onSelect(index) }
                    }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.width(44.dp).height(30.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                    if (tab.badge) Box(
                        Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 3.dp)
                            .size(8.dp).background(c.danger, CircleShape),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(tab.label, style = t.label.copy(fontSize = 10.5.sp, letterSpacing = 0.sp),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, color = tint)
            }
        }
    }
}

val GlassNavBarClearance = BarHeight + 8.dp + 24.dp
