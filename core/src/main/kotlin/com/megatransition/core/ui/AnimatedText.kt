package com.megatransition.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.megatransition.core.app.LocalReduceMotion
import com.megatransition.core.transition.hash01
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Text that "decodes" itself whenever [text] changes: characters cycle through random glyphs
 * of the target script and lock in from start to end, like a terminal hacking scene.
 */
@Composable
fun ScrambleText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    durationMillis: Int = 720,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    scrambleOnFirstShow: Boolean = false,
) {
    var shown by remember { mutableStateOf(if (scrambleOnFirstShow) "" else text) }
    var previous by remember { mutableStateOf(if (scrambleOnFirstShow) "" else text) }
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(text) {
        if (text == previous) return@LaunchedEffect
        val from = previous
        previous = text
        if (reduceMotion) {
            shown = text
            return@LaunchedEffect
        }
        val pool = glyphPool(text)
        val seed = Random.nextInt()
        val progress = Animatable(0f)
        progress.animateTo(1f, tween(durationMillis, easing = LinearEasing)) {
            shown = scrambleFrame(from, text, value, pool, seed)
        }
        shown = text
    }
    Text(
        text = shown,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
    )
}

private fun scrambleFrame(from: String, to: String, t: Float, pool: String, seed: Int): String {
    val length = (from.length + (to.length - from.length) * min(1f, t * 1.8f)).roundToInt()
    val bucket = (t * 28f).toInt()
    val out = StringBuilder(length)
    for (i in 0 until length) {
        val lockAt = 0.25f + 0.7f * i / max(1, length)
        val target = to.getOrNull(i)
        out.append(
            when {
                target != null && t >= lockAt -> target
                target == ' ' -> ' '
                else -> pool[(hash01(i, bucket, seed) * pool.length).toInt().coerceIn(0, pool.length - 1)]
            },
        )
    }
    return out.toString()
}

private fun glyphPool(text: String): String {
    val symbols = "#%&@$*+=<>/\\?!▓▒░"
    return when {
        text.any { it in 'Ѐ'..'ӿ' } -> "АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЭЮЯ" + symbols
        text.any { it in '؀'..'ۿ' } -> "ابتثجحخدذرزسشصضطظعغفقكلمنهوي"
        text.any { it in '一'..'鿿' } -> "天地玄黄宇宙洪荒日月星辰光影风云山海龙凤梦"
        else -> "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789" + symbols
    }
}

/** Counts up from 0 to [target] when first shown (and animates to any new target). */
@Composable
fun CountUpText(
    target: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    durationMillis: Int = 1400,
    prefix: String = "",
    suffix: String = "",
    format: (Int) -> String = { it.toString() },
) {
    val reduceMotion = LocalReduceMotion.current
    val value = remember { Animatable(if (reduceMotion) target.toFloat() else 0f) }
    LaunchedEffect(target) {
        value.animateTo(target.toFloat(), tween(durationMillis, easing = EaseOutCubic))
    }
    Text(
        text = prefix + format(value.value.roundToInt()) + suffix,
        modifier = modifier,
        color = color,
        style = style.copy(fontFeatureSettings = "tnum"),
    )
}

/** Slot-machine digits: each place value rolls up or down independently. */
@Composable
fun RollingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val digits = value.toString()
    Row(modifier) {
        digits.forEachIndexed { index, digit ->
            // Keyed by place value (units, tens, ...) so the right column rolls.
            key(digits.length - index) {
                AnimatedContent(
                    targetState = digit,
                    transitionSpec = {
                        val up = targetState > initialState
                        (slideInVertically(tween(420)) { if (up) it else -it } + fadeIn(tween(300)))
                            .togetherWith(slideOutVertically(tween(420)) { if (up) -it else it } + fadeOut(tween(220)))
                            .using(SizeTransform(clip = false))
                    },
                    label = "digit",
                ) { d ->
                    Text(d.toString(), color = color, style = style.copy(fontFeatureSettings = "tnum"))
                }
            }
        }
    }
}

/** Cross-fades with a small vertical drift whenever [text] changes. */
@Composable
fun MorphText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(320, delayMillis = 90)) + slideInVertically(tween(420)) { it / 3 })
                .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(300)) { -it / 3 })
                .using(SizeTransform(clip = false))
        },
        label = "morphText",
    ) { value ->
        Text(value, color = color, style = style, maxLines = maxLines, textAlign = textAlign)
    }
}
