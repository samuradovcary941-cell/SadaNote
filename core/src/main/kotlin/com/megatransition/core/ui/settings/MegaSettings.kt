package com.megatransition.core.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megatransition.core.app.LocalMegaActions
import com.megatransition.core.app.LocalPlatformHooks
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.AppLanguage
import com.megatransition.core.i18n.LocalAppLanguage
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.settings.ThemeMode
import com.megatransition.core.transition.RevealStyle
import com.megatransition.core.ui.DayNightToggle
import com.megatransition.core.ui.MegaIcons
import com.megatransition.core.ui.MegaSwitch
import com.megatransition.core.ui.MockPalette
import com.megatransition.core.ui.RevealPreview
import com.megatransition.core.ui.SegmentedSelector
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import com.megatransition.core.ui.onRootCenter

/** Visual language of the shared settings screen; every template supplies its own. */
@Immutable
class SettingsStyle(
    /** Container for each section: glass, neon panel, clay card... */
    val card: @Composable (modifier: Modifier, content: @Composable ColumnScope.() -> Unit) -> Unit,
    val sectionTitle: TextStyle,
    val rowTitle: TextStyle,
    val rowHint: TextStyle,
    val content: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color,
    val track: Color,
    val itemShape: Shape,
    val previewShape: Shape,
    val previewLight: MockPalette,
    val previewDark: MockPalette,
    val uppercaseTitles: Boolean = false,
)

/**
 * The complete settings experience: dark mode, theme mode, transition gallery with live
 * previews, instant language switching, accent colors, motion/haptics and about.
 */
@Composable
fun MegaSettingsContent(
    style: SettingsStyle,
    templateName: String,
    accents: List<Color>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    header: @Composable () -> Unit = {},
    /** Languages the app is actually translated into. */
    languages: List<AppLanguage> = AppLanguage.entries,
    /** Template / "built with" rows in About; apps built on a template turn them off. */
    showTemplateInfo: Boolean = true,
    /** The transition-style gallery; apps with one fixed transition hide it. */
    showTransitions: Boolean = true,
) {
    val actions = LocalMegaActions.current
    val strings = LocalCoreStrings.current
    val settings = actions.settings
    val haptics = rememberHaptics()

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header()

        // ---- Appearance -------------------------------------------------------------------
        SectionTitle(strings.appearance, style, Modifier.entrance(0))
        style.card(Modifier.entrance(1)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(strings.darkMode, style = style.rowTitle, color = style.content)
                    Text(strings.darkModeHint, style = style.rowHint, color = style.secondary)
                }
                Spacer(Modifier.width(12.dp))
                DayNightToggle(
                    isDark = actions.isDark,
                    onToggle = { origin -> actions.toggleDark(origin) },
                    contentDescription = strings.darkMode,
                )
            }
            Spacer(Modifier.height(16.dp))
            SegmentedSelector(
                options = listOf(strings.themeLight, strings.themeDark, strings.themeSystem),
                selectedIndex = settings.themeMode.ordinal,
                onSelect = { index, origin -> actions.setThemeMode(ThemeMode.entries[index], origin) },
                accent = style.accent,
                onAccent = style.onAccent,
                track = style.track,
                content = style.content,
                shape = style.itemShape,
                textStyle = style.rowTitle.copy(fontSize = 14.sp),
            )
        }

        // ---- Transition gallery -----------------------------------------------------------
        if (showTransitions) {
            SectionTitle(strings.transitionStyle, style, Modifier.entrance(2))
            style.card(Modifier.entrance(3)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.transitionHint,
                        style = style.rowHint,
                        color = style.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    var playCenter by remember { mutableStateOf(Offset.Unspecified) }
                    Row(
                        Modifier
                            .clip(style.itemShape)
                            .background(style.accent)
                            .onRootCenter { playCenter = it }
                            .bouncyClickable {
                                haptics.confirm()
                                actions.previewStyle(actions.revealStyle, playCenter)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(MegaIcons.Play, contentDescription = null, tint = style.onAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.playPreview, style = style.rowTitle.copy(fontSize = 14.sp), color = style.onAccent)
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(RevealStyle.selectable, key = { it.name }) { item ->
                        EffectCard(
                            item = item,
                            selected = item == actions.revealStyle,
                            isSignature = item == actions.signatureStyle,
                            name = strings.effectName(item),
                            signatureLabel = strings.signature,
                            style = style,
                            onClick = {
                                haptics.tick()
                                actions.update { it.copy(revealStyle = item) }
                            },
                        )
                    }
                }
            }
        }

        // ---- Language -----------------------------------------------------------------------
        SectionTitle(strings.language, style, Modifier.entrance(4))
        style.card(Modifier.entrance(5)) {
            Text(strings.languageHint, style = style.rowHint, color = style.secondary)
            Spacer(Modifier.height(8.dp))
            val current = LocalAppLanguage.current
            LanguageRow(
                flag = "🌐",
                title = strings.systemDefault,
                subtitle = if (settings.language == null) current.nativeName else null,
                selected = settings.language == null,
                style = style,
                onClick = { origin -> actions.setLanguage(null, origin) },
            )
            languages.forEach { language ->
                LanguageRow(
                    flag = language.flag,
                    title = language.nativeName,
                    subtitle = language.englishName,
                    selected = settings.language == language,
                    style = style,
                    onClick = { origin -> actions.setLanguage(language, origin) },
                )
            }
        }

        // ---- Accent ---------------------------------------------------------------------------
        SectionTitle(strings.accentColor, style, Modifier.entrance(6))
        style.card(Modifier.entrance(7)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                accents.forEachIndexed { index, color ->
                    AccentSwatch(
                        color = color,
                        selected = index == settings.accentIndex,
                        onClick = { origin ->
                            haptics.tick()
                            actions.setAccent(index, origin)
                        },
                    )
                }
            }
        }

        // ---- Motion & feedback -----------------------------------------------------------------
        SectionTitle(strings.motionAndFeedback, style, Modifier.entrance(8))
        style.card(Modifier.entrance(9)) {
            SwitchRow(MegaIcons.Motion, strings.reduceMotion, strings.reduceMotionHint, settings.reduceMotion, style) { on ->
                actions.update { it.copy(reduceMotion = on) }
            }
            Spacer(Modifier.height(10.dp))
            SwitchRow(MegaIcons.Vibration, strings.haptics, strings.hapticsHint, settings.haptics, style) { on ->
                actions.update { it.copy(haptics = on) }
            }
        }

        // ---- About ----------------------------------------------------------------------------
        SectionTitle(strings.about, style, Modifier.entrance(10))
        style.card(Modifier.entrance(11)) {
            if (showTemplateInfo) {
                InfoRow(MegaIcons.Sparkle, strings.template, templateName, style)
                Spacer(Modifier.height(10.dp))
            }
            InfoRow(MegaIcons.Info, if (showTemplateInfo) strings.version else templateName, LocalPlatformHooks.current.versionName, style)
            if (showTemplateInfo) {
                Spacer(Modifier.height(10.dp))
                InfoRow(MegaIcons.Bolt, strings.builtWith, "", style)
            }
            Spacer(Modifier.height(14.dp))
            var resetCenter by remember { mutableStateOf(Offset.Unspecified) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(style.itemShape)
                    .border(1.dp, style.accent.copy(alpha = 0.6f), style.itemShape)
                    .onRootCenter { resetCenter = it }
                    .bouncyClickable { actions.resetSettings(resetCenter) }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MegaIcons.Refresh, contentDescription = null, tint = style.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.resetSettings, style = style.rowTitle, color = style.accent)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(text: String, style: SettingsStyle, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    Text(
        text = if (style.uppercaseTitles) language.upper(text) else text,
        style = style.sectionTitle,
        color = style.secondary,
        modifier = modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun EffectCard(
    item: RevealStyle,
    selected: Boolean,
    isSignature: Boolean,
    name: String,
    signatureLabel: String,
    style: SettingsStyle,
    onClick: () -> Unit,
) {
    val ring by animateFloatAsState(if (selected) 1f else 0f, spring(0.6f, 500f), label = "effectRing")
    Column(Modifier.width(112.dp).bouncyClickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(176.dp)
                .graphicsLayer {
                    val s = 0.95f + 0.05f * ring
                    scaleX = s
                    scaleY = s
                }
                .border((2.5f * ring).dp, style.accent.copy(alpha = ring), style.previewShape)
                .padding(4.dp)
                .clip(style.previewShape),
        ) {
            RevealPreview(
                style = item,
                light = style.previewLight,
                dark = style.previewDark,
                accent = style.accent,
                modifier = Modifier.matchParentSize(),
            )
            if (isSignature) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(MegaIcons.Star, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(signatureLabel, color = Color.White, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
        val color by animateColorAsState(if (selected) style.accent else style.content, label = "effectName")
        Text(
            name,
            style = style.rowTitle.copy(fontSize = 14.sp),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp),
        )
    }
}

@Composable
private fun LanguageRow(
    flag: String,
    title: String,
    subtitle: String?,
    selected: Boolean,
    style: SettingsStyle,
    onClick: (Offset) -> Unit,
) {
    var center by remember { mutableStateOf(Offset.Unspecified) }
    val background by animateColorAsState(
        if (selected) style.accent.copy(alpha = 0.16f) else Color.Transparent,
        label = "languageRow",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(style.itemShape)
            .background(background)
            .onRootCenter { center = it }
            .bouncyClickable(pressedScale = 0.97f) { onClick(center) }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(style.track),
            contentAlignment = Alignment.Center,
        ) {
            Text(flag, fontSize = 19.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = style.rowTitle, color = style.content, maxLines = 1)
            if (subtitle != null) Text(subtitle, style = style.rowHint, color = style.secondary, maxLines = 1)
        }
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(spring(0.45f, 600f)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(style.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MegaIcons.Check, contentDescription = null, tint = style.onAccent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, onClick: (Offset) -> Unit) {
    val ring by animateFloatAsState(if (selected) 1f else 0f, spring(0.5f, 420f), label = "swatch")
    var center by remember { mutableStateOf(Offset.Unspecified) }
    Box(
        Modifier
            .size(44.dp)
            .onRootCenter { center = it }
            .bouncyClickable { onClick(center) }
            .drawBehind {
                val r = size.minDimension / 2f
                drawCircle(color, radius = r * (0.74f - 0.1f * ring))
                if (ring > 0f) {
                    drawCircle(color.copy(alpha = ring), radius = r - 1.5.dp.toPx(), style = Stroke(2.dp.toPx()))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (ring > 0.01f) {
            Icon(
                MegaIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp).graphicsLayer {
                    scaleX = ring
                    scaleY = ring
                },
            )
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    hint: String,
    checked: Boolean,
    style: SettingsStyle,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, style)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = style.rowTitle, color = style.content)
            Text(hint, style = style.rowHint, color = style.secondary)
        }
        MegaSwitch(checked = checked, onCheckedChange = onChange, accent = style.accent, track = style.track)
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, value: String, style: SettingsStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, style)
        Text(
            title,
            style = style.rowTitle,
            color = style.content,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        if (value.isNotEmpty()) Text(value, style = style.rowHint, color = style.secondary)
    }
}

@Composable
private fun IconBadge(icon: ImageVector, style: SettingsStyle) {
    Box(
        Modifier.size(38.dp).clip(style.itemShape).background(style.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = style.accent, modifier = Modifier.size(20.dp))
    }
}
