package com.sada.note.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sada.note.data.LocalStore
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.Biometric
import com.sada.note.security.LocalLock
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.launch

@Composable
fun SettingsTab(contentPadding: PaddingValues, onOpenSettings: () -> Unit, onOpenDictionary: () -> Unit, onOpenBackup: () -> Unit) {
    val store = LocalStore.current
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val pin = store.pin
    var askOff by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(s.tabSettings, style = t.headline, color = c.text, modifier = Modifier.padding(start = 4.dp).entrance(0))

        SectionTitle(s.appearance, Modifier.padding(top = 4.dp).entrance(4))
        SurfaceCard(Modifier.entrance(4), padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            ActionRow(CinemaIcons.Settings, s.appearance, hint = s.appearanceHint, chevron = true, onClick = onOpenSettings)
        }

        // ---- Backup -------------------------------------------------------------------------------
        SectionTitle(s.bkTitle, Modifier.padding(top = 4.dp).entrance(1))
        SurfaceCard(Modifier.entrance(1), padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            val last = if (store.lastBackup == 0L) s.bkNever else java.text.DateFormat.getDateInstance(
                java.text.DateFormat.MEDIUM,
                com.megatransition.core.i18n.LocalAppLanguage.current.locale,
            ).format(java.util.Date(store.lastBackup))
            ActionRow(
                CinemaIcons.Download,
                s.fpBackupRow,
                hint = s.bkLast + last,
                tint = c.text,
                chevron = true,
                badge = store.backupOverdue,
                onClick = onOpenBackup,
            )
        }

        // ---- Money and waiting period ---------------------------------------------------------
        SectionTitle(s.calcTitle, Modifier.padding(top = 4.dp).entrance(1))
        SurfaceCard(Modifier.entrance(1)) {
            val m = store.money
            SettingRow(s.rateLbl, null) {
                Text("1 $ =", style = t.body, color = c.textSecondary)
                Spacer(Modifier.width(8.dp))
                NumberInput(m.rate, { it > 0 }, { store.updateMoney(m.copy(rate = it)) })
                Spacer(Modifier.width(8.dp))
                Text("TMT", style = t.body, color = c.textSecondary)
            }
            SettingRow(s.feeLbl, s.feeHint) {
                NumberInput(m.fee, { it >= 0 && it < 100 }, { store.updateMoney(store.money.copy(fee = it)) }, width = 62)
                Text(" % +", style = t.body, color = c.textSecondary, modifier = Modifier.padding(horizontal = 6.dp))
                NumberInput(m.fix, { it >= 0 }, { store.updateMoney(store.money.copy(fix = it)) }, width = 62)
                Text(" $", style = t.body, color = c.textSecondary)
            }
            SettingRow(s.waitDef, s.waitHint) {
                NumberInput(store.waitDays.toDouble(), { it >= 1 && it <= 60 && it % 1.0 == 0.0 }, { store.updateWaitDays(it.toInt()) }, integer = true)
            }
        }

        // ---- Descriptions ---------------------------------------------------------------------
        SectionTitle(s.descTitle, Modifier.padding(top = 4.dp).entrance(2))
        GeminiSettings()
        SurfaceCard(Modifier.entrance(2), padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            ActionRow(CinemaIcons.Translate, s.dictBtn, hint = s.dictHint + " · " + store.dict.size, chevron = true, onClick = onOpenDictionary)
        }

        // ---- Sign-in protection ---------------------------------------------------------------
        SectionTitle(s.protect, Modifier.padding(top = 4.dp).entrance(3))
        SurfaceCard(Modifier.entrance(3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val tint by animateColorAsState(if (store.locked) c.sold else c.textTertiary, label = "pinTint")
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(CinemaIcons.Lock, null, tint = tint, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            store.deviceLock -> s.dvLock
                            pin != null -> s.pinOn
                            else -> s.pinOff
                        },
                        style = t.title,
                        color = c.text,
                    )
                    Text(s.protectHint, style = t.caption, color = c.textSecondary)
                }
            }
            Spacer(Modifier.height(16.dp))
            // The phone's own lock (fingerprint / PIN / pattern) or the app PIN: one or the other.
            SwitchRow(CinemaIcons.Shield, s.dvLock, s.dvLockHint, checked = store.deviceLock) {
                if (store.deviceLock) {
                    store.changeDeviceLock(false)
                } else if (context.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceSecure != true) {
                    toast(context, s.dvNoSecure)
                } else {
                    haptics.confirm()
                    store.changeDeviceLock(true)
                }
            }
            if (store.deviceLock) {
                // nothing else to set up
            } else if (pin == null) {
                Spacer(Modifier.height(6.dp))
                AccentButton(s.newPin, CinemaIcons.Lock, { lock.startSetPin() }, Modifier.fillMaxWidth())
            } else {
                ActionRow(CinemaIcons.Pencil, s.chgPin) { lock.startSetPin() }
                SwitchRow(CinemaIcons.Fingerprint, s.bio, s.bioHint, checked = pin.bio) {
                    if (pin.bio) {
                        store.changePin(pin.copy(bio = false))
                    } else if (!Biometric.available(context)) {
                        toast(context, s.noBio)
                    } else {
                        scope.launch {
                            lock.external = true
                            val ok = Biometric.authenticate(context, s.bioReason, s.cancel)
                            lock.external = false
                            if (ok) {
                                haptics.confirm()
                                store.pin?.let { store.changePin(it.copy(bio = true)) }
                            } else {
                                toast(context, s.bioFail)
                            }
                        }
                    }
                }
                ActionRow(CinemaIcons.Close, s.offPin, tint = c.danger) { askOff = true }
            }
        }


    }

    if (askOff) {
        ConfirmDialog(
            title = s.offQ,
            confirm = s.offPin,
            cancel = s.cancel,
            danger = true,
            onDismiss = { askOff = false },
            onConfirm = {
                askOff = false
                store.changePin(null)
            },
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    hint: String? = null,
    tint: Color = Cinema.colors.text,
    chevron: Boolean = false,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    val c = Cinema.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            if (badge) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(9.dp).background(c.danger, CircleShape))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Cinema.type.title.copy(fontSize = Cinema.type.body.fontSize), color = tint)
            if (hint != null) Text(hint, style = Cinema.type.caption, color = c.textSecondary)
        }
        if (chevron) {
            Icon(
                CinemaIcons.Chevron,
                null,
                tint = c.textTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { scaleX = if (rtl) -1f else 1f },
            )
        }
    }
}

/** Setting with a title and hint on the left, its inputs on the right. */
@Composable
private fun SettingRow(title: String, hint: String?, inputs: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Cinema.type.title.copy(fontSize = Cinema.type.body.fontSize), color = Cinema.colors.text)
            if (hint != null) Text(hint, style = Cinema.type.caption, color = Cinema.colors.textSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { inputs() }
    }
}

/** Number box that saves as soon as the value is valid and shows the saved value again on reset. */
@Composable
private fun NumberInput(value: Double, valid: (Double) -> Boolean, onValid: (Double) -> Unit, width: Int = 70, integer: Boolean = false) {
    var text by remember { mutableStateOf(com.sada.note.data.money(value)) }
    androidx.compose.runtime.LaunchedEffect(value) {
        if (com.sada.note.data.parseAmount(text) != value) text = com.sada.note.data.money(value)
    }
    SadaField(
        text,
        { v ->
            text = v.filter { it.isDigit() || (!integer && (it == '.' || it == ',')) }.take(6)
            val d = text.replace(',', '.').toDoubleOrNull()
            if (d != null && valid(d)) onValid(d)
        },
        Modifier.width(width.dp),
        keyboardType = if (integer) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Decimal,
    )
}
