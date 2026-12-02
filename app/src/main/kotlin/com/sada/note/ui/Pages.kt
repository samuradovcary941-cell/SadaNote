package com.sada.note.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import com.sada.note.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.sada.note.glass.backdropSource
import com.sada.note.glass.drawGlassRim
import com.sada.note.glass.drawGlassSheen
import com.sada.note.glass.drawSoftShadow
import com.sada.note.glass.rememberBackdrop
import com.sada.note.glass.rememberGlassRenderer
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.sada.note.theme.CinemaAccents
import com.sada.note.theme.cinemaColors
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.i18n.AppLanguage
import com.megatransition.core.i18n.LocalAppLanguage
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.ui.MockPalette
import com.megatransition.core.ui.entrance
import com.megatransition.core.ui.settings.MegaSettingsContent
import com.megatransition.core.ui.settings.SettingsStyle

/** The shared settings experience, styled for Cinema, under a glass back button. */
@Composable
fun SadaSettingsScreen(onBack: () -> Unit) {
    val c = Cinema.colors
    val t = Cinema.type
    val s = LocalSadaStrings.current
    val core = LocalCoreStrings.current
    val backdrop = rememberBackdrop()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val style = remember(c, t) {
        val light = cinemaColors(false, c.accent)
        val dark = cinemaColors(true, c.accent)
        SettingsStyle(
            card = { modifier, content ->
                Column(
                    modifier
                        .fillMaxWidth()
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    content = content,
                )
            },
            sectionTitle = t.overline,
            rowTitle = t.title.copy(fontSize = 15.sp),
            rowHint = t.caption,
            content = c.text,
            secondary = c.textSecondary,
            accent = c.accent,
            onAccent = c.onAccent,
            track = c.surfaceHigh,
            itemShape = RoundedCornerShape(14.dp),
            previewShape = RoundedCornerShape(16.dp),
            previewLight = MockPalette(light.background, light.surfaceHigh, light.surface, light.text, light.accent, Color(0xFFFF8E7A)),
            previewDark = MockPalette(dark.background, dark.surface, dark.surfaceHigh, dark.text, dark.accent, Color(0xFFB9A4FF)),
            uppercaseTitles = true,
        )
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(c.background),
        ) {
            MegaSettingsContent(
                style = style,
                templateName = "Sada Note",
                languages = listOf(AppLanguage.Russian, AppLanguage.Turkmen, AppLanguage.Turkish, AppLanguage.English),
                showTemplateInfo = false,
                showTransitions = false,
                accents = CinemaAccents,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = top + 68.dp, bottom = bottom + 32.dp),
                header = {
                    Column(Modifier.entrance(0).padding(bottom = 4.dp)) {
                        Text(core.settings, style = t.display, color = c.text)
                        Text(s.settingsSubtitle, style = t.body, color = c.textSecondary)
                    }
                },
            )
        }
        GlassBackButton(backdrop, core.back, onBack, Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp))
    }
}

/**
 * Intro: the wordmark lies on a dark stage and a drop of liquid glass sweeps across it,
 * magnifying each letter as it passes. Then the drop swells into the Lens transition.
 */
@Composable
fun IntroScreen(onFinished: (Offset) -> Unit) {
    val c = Cinema.colors
    val s = LocalSadaStrings.current
    val language = LocalAppLanguage.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val backdrop = rememberBackdrop()
    val glass = rememberGlassRenderer()
    val sweep = remember { Animatable(0f) }
    val appear = remember { Animatable(0f) }
    var nodeInWindow by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // Vertical center of the "SADA NOTE" wordmark, in the intro's own coordinates.
    var wordY by remember { mutableStateOf(Float.NaN) }
    var finished by remember { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)

    fun done() {
        if (finished) return
        finished = true
        val r = bounds
        val lensX = lerp(-0.15f, 1.15f, sweep.value)
        finish(if (r == Rect.Zero) Offset.Unspecified else Offset(r.left + r.width * lensX.coerceIn(0.1f, 0.9f), if (wordY.isNaN()) r.center.y else r.top + wordY))
    }

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(if (reduceMotion) 200 else 700, easing = FastOutSlowInEasing))
        if (!reduceMotion) sweep.animateTo(0.62f, tween(1500, easing = FastOutSlowInEasing))
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                nodeInWindow = it.positionInWindow()
                bounds = it.boundsInRoot()
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { done() },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(c.background)
                .background(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.22f), Color.Transparent), radius = with(density) { 420.dp.toPx() })),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.splash_icon), null, Modifier.size(132.dp))
                Text(
                    "SADA NOTE",
                    modifier = Modifier.onGloballyPositioned { wordY = it.boundsInRoot().center.y - bounds.top },
                    style = Cinema.type.display.copy(fontSize = 40.sp, letterSpacing = 9.sp),
                    color = c.text,
                )
                Spacer(Modifier.height(8.dp))
                Text(language.upper(s.tagline), style = Cinema.type.overline.copy(letterSpacing = 3.sp), color = c.textSecondary, textAlign = TextAlign.Center)
            }
        }
        // The glass drop.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val a = appear.value
                    if (a <= 0f) return@drawBehind
                    val w = 168.dp.toPx() * (0.6f + 0.4f * a)
                    val h = 92.dp.toPx() * (0.6f + 0.4f * a)
                    val cx = size.width * lerp(-0.15f, 1.15f, sweep.value)
                    // The glass drop rides exactly over the wordmark.
                    val cy = if (wordY.isNaN()) size.height / 2f else wordY
                    val rect = Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
                    val r = h / 2f
                    drawSoftShadow(rect, r, 12.dp.toPx(), c.shadow * a * 0.6f, offsetY = 4.dp.toPx())
                    with(glass) {
                        lens(backdrop, nodeInWindow, rect, r, minOf(w, h) * 0.36f, 1.35f, a, 0.8f, alpha = a)
                    }
                    drawGlassSheen(rect, r, 0.14f * a)
                    drawGlassRim(rect, r, 1.5.dp.toPx(), 0.95f * a, 0.3f * a)
                },
        )
        Text(
            s.tapToSkip,
            style = Cinema.type.caption,
            color = c.textTertiary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        )
    }
}
