package com.megatransition.core.transition

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

/**
 * Drives full-screen transitions.
 *
 * [play] snapshots the current frame, applies a state change synchronously (theme, language,
 * screen...), and then draws a [RevealEffect] that removes the old frame on top of the already
 * re-rendered new UI. Because the new UI is live underneath, animations inside it keep running.
 */
@Stable
class ScreenTransitionState internal constructor(internal val layer: GraphicsLayer) {
    internal var snapshot: RevealSnapshot? by mutableStateOf(null)
        private set
    internal var effect: RevealEffect by mutableStateOf(FadeEffect)
        private set
    internal var spec: RevealSpec by mutableStateOf(RevealSpec())
        private set
    internal val progress = Animatable(0f)

    val isRunning: Boolean get() = snapshot != null

    suspend fun play(
        effect: RevealEffect,
        spec: RevealSpec = RevealSpec(),
        speed: Float = 1f,
        change: () -> Unit,
    ) {
        // Never stack transitions: a change requested mid-flight is applied directly.
        if (snapshot != null) {
            change()
            return
        }
        val image = try {
            layer.toImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            null
        }
        if (image == null || image.width <= 1 || image.height <= 1) {
            change()
            return
        }
        this.effect = effect
        this.spec = spec
        progress.snapTo(0f)
        snapshot = RevealSnapshot(image)
        try {
            change()
            // Give the new state one frame to compose and draw under the frozen snapshot.
            withFrameNanos { }
            val duration = (effect.durationMillis / speed.coerceAtLeast(0.1f)).roundToInt().coerceAtLeast(1)
            progress.animateTo(1f, tween(duration, easing = LinearEasing))
        } finally {
            snapshot = null
        }
    }
}

@Composable
fun rememberScreenTransitionState(): ScreenTransitionState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { ScreenTransitionState(layer) }
}

/**
 * Hosts [content], keeps a recording of it for snapshots and draws the running transition on top.
 * Place it at the root so the snapshot covers the whole window (including behind system bars).
 */
@Composable
fun ScreenTransitionHost(
    state: ScreenTransitionState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    state.layer.record { this@drawWithContent.drawContent() }
                    drawLayer(state.layer)
                },
        ) {
            content()
        }
        val snapshot = state.snapshot
        if (snapshot != null) {
            Spacer(
                Modifier
                    .fillMaxSize()
                    // Swallow touches while the old frame is still on screen.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                    }
                    .drawBehind {
                        val effect = state.effect
                        with(effect) { drawOutgoing(snapshot, state.progress.value, state.spec) }
                    },
            )
        }
    }
}
