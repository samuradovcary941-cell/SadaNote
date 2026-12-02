package com.sada.note.ui

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sada.note.R
import com.sada.note.data.LocalStore
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.Biometric
import com.sada.note.security.LocalLock
import com.sada.note.security.LockMode
import com.sada.note.security.LockTitle
import com.sada.note.theme.Cinema
import com.megatransition.core.app.MegaBackHandler
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable

/** PIN pad: unlocking the app, or choosing a new PIN (twice). */
@Composable
fun LockScreen() {
    val lock = LocalLock.current
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val shake = remember { Animatable(0f) }
    val mode = lock.mode ?: return
    val bioReady = mode == LockMode.Unlock && store.pin?.bio == true && Biometric.available(context)

    MegaBackHandler(enabled = true) {
        if (mode == LockMode.Unlock || mode == LockMode.Device) (context as? Activity)?.moveTaskToBack(true) else lock.cancel()
    }

    if (mode == LockMode.Device) {
        DeviceLock()
        return
    }

    LaunchedEffect(lock.bioRequests) {
        if (lock.bioRequests == lock.bioHandled) return@LaunchedEffect
        lock.bioHandled = lock.bioRequests
        if (!bioReady) return@LaunchedEffect
        lock.external = true
        val ok = Biometric.authenticate(context, s.bioReason, "PIN")
        lock.external = false
        if (ok) lock.unlocked()
    }
    LaunchedEffect(lock.shakes) {
        if (lock.shakes == 0) return@LaunchedEffect
        haptics.confirm()
        shake.snapTo(0f)
        shake.animateTo(1f, tween(420))
        shake.snapTo(0f)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .background(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.18f), Color.Transparent), radius = with(density) { 460.dp.toPx() }))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF142038)),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.splash_icon), null, Modifier.size(68.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                when (lock.title) {
                    LockTitle.Enter -> s.enterPin
                    LockTitle.Make -> s.makePin
                    LockTitle.Repeat -> s.repPin
                    LockTitle.Mismatch -> s.mism
                },
                style = t.section,
                color = c.text,
                textAlign = TextAlign.Center,
            )
            Text(
                if (lock.wrong) s.wrong else "",
                style = t.label,
                color = c.danger,
                modifier = Modifier.padding(top = 6.dp).height(18.dp),
            )
            Row(
                Modifier
                    .padding(top = 10.dp, bottom = 30.dp)
                    .graphicsLayer {
                        val p = shake.value
                        translationX = if (p == 0f) 0f else kotlin.math.sin(p * 6f * Math.PI.toFloat()) * (1f - p) * 14.dp.toPx()
                    },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                repeat(4) { i ->
                    val on = i < lock.entered
                    val fill by animateColorAsState(
                        when {
                            lock.wrong -> c.danger
                            on -> c.accent
                            else -> Color.Transparent
                        },
                        spring(stiffness = 900f),
                        label = "dot",
                    )
                    Box(
                        Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(fill)
                            .border(2.dp, if (on) c.accent else if (lock.wrong) c.danger else c.textSecondary, CircleShape),
                    )
                }
            }
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    row.forEach { k ->
                        when (k) {
                            "bio" -> if (bioReady) {
                                PadKey(icon = CinemaIcons.Fingerprint, description = s.bioBtn) { lock.requestBio() }
                            } else {
                                Spacer(Modifier.size(74.dp))
                            }
                            "del" -> PadKey(icon = CinemaIcons.Backspace, description = null, quiet = true) {
                                haptics.tick()
                                lock.backspace()
                            }
                            else -> PadKey(label = k) {
                                haptics.tick()
                                if (lock.digit(k[0])) toast(context, s.saved)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (mode != LockMode.Unlock) {
                Text(
                    s.cancel,
                    style = t.button,
                    color = c.accent,
                    modifier = Modifier
                        .bouncyClickable { lock.cancel() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            } else if (bioReady) {
                Text(
                    s.bioBtn,
                    style = t.button,
                    color = c.accent,
                    modifier = Modifier
                        .bouncyClickable { lock.requestBio() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            } else {
                Spacer(Modifier.height(38.dp))
            }
        }
    }
}

@Composable
private fun PadKey(label: String? = null, icon: ImageVector? = null, description: String? = null, quiet: Boolean = false, onClick: () -> Unit) {
    val c = Cinema.colors
    Box(
        Modifier
            .size(74.dp)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .clip(CircleShape)
            .background(if (quiet) Color.Transparent else c.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) Text(label, style = Cinema.type.headline, color = c.text)
        if (icon != null) Icon(icon, description, tint = c.text, modifier = Modifier.size(28.dp))
    }
}

/** Unlock with the phone's own screen lock (the module's KeyguardManager sign-in). */
@Composable
private fun DeviceLock() {
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val density = LocalDensity.current
    val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
    val confirm = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        lock.external = false
        if (result.resultCode == Activity.RESULT_OK) lock.unlocked()
    }
    fun ask() {
        // If the phone lock was removed meanwhile, there is nothing to confirm.
        if (keyguard?.isDeviceSecure != true) {
            lock.unlocked()
            return
        }
        @Suppress("DEPRECATION")
        val intent = keyguard.createConfirmDeviceCredentialIntent("Sada Note", s.dvReason) ?: return lock.unlocked()
        lock.external = true
        runCatching { confirm.launch(intent) }.onFailure { lock.external = false }
    }
    LaunchedEffect(lock.bioRequests) {
        if (lock.bioRequests == lock.bioHandled) return@LaunchedEffect
        lock.bioHandled = lock.bioRequests
        ask()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .background(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.18f), Color.Transparent), radius = with(density) { 460.dp.toPx() }))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(
                Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF142038)),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.splash_icon), null, Modifier.size(68.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(s.dvReason, style = t.section, color = c.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            AccentButton(s.dvUnlock, CinemaIcons.Fingerprint, ::ask)
        }
    }
}
