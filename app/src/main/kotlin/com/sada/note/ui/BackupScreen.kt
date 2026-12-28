package com.sada.note.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import com.sada.note.glass.backdropSource
import com.sada.note.glass.rememberBackdrop
import com.megatransition.core.i18n.LocalCoreStrings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.sada.note.data.BackupCrypto
import com.sada.note.data.LocalStore
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.LocalLock
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.LocalAppLanguage
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(contentPadding: PaddingValues) {
    val store = LocalStore.current
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val syncReminders = com.sada.note.LocalSyncReminders.current

    var askExport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<BackupCrypto.Payload?>(null) }
    var working by remember { mutableStateOf(false) }

    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
                }
                if (text == null) toast(context, s.bkBad) else importText = text
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.padding(horizontal = 4.dp).entrance(0)) {
            Text(s.bkTitle, style = t.headline, color = c.text)
        }
        // Hero card with the vault art.
        Column(
            Modifier
                .fillMaxWidth()
                .entrance(1)
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VaultTools()
            VaultArt()
            Spacer(Modifier.height(16.dp))
            Text(s.bkHint, style = t.body, color = c.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            val last = if (store.lastBackup == 0L) {
                s.bkNever
            } else {
                DateFormat.getDateInstance(DateFormat.MEDIUM, language.locale).format(Date(store.lastBackup))
            }
            Text(s.bkLast + last, style = t.label, color = c.text)
            Text("${s.bkAccounts}: ${store.accounts.size}", style = t.caption, color = c.textTertiary)
        }
        AnimatedVisibility(store.backupOverdue) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.danger.copy(alpha = 0.12f))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).background(c.danger, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(s.bkOverdue, style = t.label, color = c.danger)
            }
        }
        AccentButton(
            s.bkExport,
            CinemaIcons.Download,
            {
                haptics.tick()
                if (store.accounts.isEmpty()) toast(context, s.bkEmpty) else askExport = true
            },
            Modifier.fillMaxWidth().entrance(2),
        )
        SoftButton(
            s.bkImport,
            CinemaIcons.Upload,
            {
                lock.external = true
                opener.launch(arrayOf("*/*"))
            },
            Modifier.fillMaxWidth().entrance(3),
        )
    }

    if (askExport) {
        NewPasswordDialog(
            onDismiss = { askExport = false },
            onConfirm = { password ->
                askExport = false
                working = true
                scope.launch {
                    val accounts = store.accounts
                    val money = store.money
                    val dict = store.dict
                    val uri = runCatching {
                        withContext(Dispatchers.Default) {
                            writeBackup(context, BackupCrypto.encrypt(accounts, money, dict, password))
                        }
                    }.getOrNull()
                    working = false
                    if (uri != null) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        lock.external = true
                        runCatching { context.startActivity(Intent.createChooser(send, s.bkShareTitle)) }
                            .onSuccess { store.markBackedUp() }
                            .onFailure { lock.external = false }
                    }
                }
            },
        )
    }

    importText?.let { text ->
        PasswordDialog(
            title = s.bkAsk,
            onDismiss = { importText = null },
            onConfirm = { password ->
                importText = null
                working = true
                scope.launch {
                    val result = runCatching { withContext(Dispatchers.Default) { BackupCrypto.decrypt(text, password) } }
                    working = false
                    result.onSuccess { pending = it }.onFailure { toast(context, s.bkBad) }
                }
            },
        )
    }

    pending?.let { payload ->
        ConfirmDialog(
            title = s.bkQ.replace("{n}", payload.accounts.size.toString()),
            confirm = s.yes,
            cancel = s.cancel,
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                store.restore(payload)
                syncReminders(true)
                haptics.confirm()
                toast(context, s.bkOk)
            },
        )
    }

    if (working) WorkingDialog()
}

private fun writeBackup(context: Context, text: String): Uri {
    val dir = File(context.cacheDir, "backups").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val name = "pubg-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) + ".json"
    val file = File(dir, name)
    file.writeText(text)
    return FileProvider.getUriForFile(context, context.packageName + ".files", file)
}

@Composable
private fun VaultArt() {
    val c = Cinema.colors
    Box(Modifier.size(width = 84.dp, height = 74.dp)) {
        Box(
            Modifier
                .size(width = 38.dp, height = 14.dp)
                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                .background(c.accent.copy(alpha = 0.55f)),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(c.accent, c.accent.copy(alpha = 0.75f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(CinemaIcons.Shield, null, tint = c.onAccent.copy(alpha = 0.92f), modifier = Modifier.size(32.dp))
        }
    }
}

/** New backup password: twice, at least 4 characters. */
@Composable
internal fun NewPasswordDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val s = LocalSadaStrings.current
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    SadaDialog(
        title = s.bkExport,
        message = s.bkPw,
        onDismiss = onDismiss,
        content = {
            Spacer(Modifier.height(16.dp))
            SadaField(p1, { p1 = it; error = null }, label = s.bkPwLabel, keyboardType = KeyboardType.Password, secret = true, error = error != null)
            Spacer(Modifier.height(10.dp))
            SadaField(p2, { p2 = it; error = null }, label = s.bkPw2, keyboardType = KeyboardType.Password, secret = true, error = error != null)
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = Cinema.type.label, color = Cinema.colors.danger)
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(s.cancel, null, onDismiss, Modifier.weight(1f))
            AccentButton(s.save, null, {
                error = when {
                    p1.length < 4 -> s.bkShort
                    p1 != p2 -> s.bkMism
                    else -> null
                }
                if (error == null) onConfirm(p1)
            }, Modifier.weight(1f))
        }
    }
}

@Composable
fun PasswordDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val s = LocalSadaStrings.current
    var p by remember { mutableStateOf("") }
    SadaDialog(
        title = title,
        onDismiss = onDismiss,
        content = {
            Spacer(Modifier.height(16.dp))
            SadaField(p, { p = it }, label = s.bkPwLabel, keyboardType = KeyboardType.Password, secret = true)
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(s.cancel, null, onDismiss, Modifier.weight(1f))
            AccentButton(s.ok, null, { if (p.isNotEmpty()) onConfirm(p) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WorkingDialog() {
    val c = Cinema.colors
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Box(
            Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = c.accent, trackColor = Color.Transparent, strokeWidth = 3.dp)
        }
    }
}

/** Backup opened from Settings: the same screen with a glass back button. */
@Composable
fun BackupPage(onBack: () -> Unit) {
    val backdrop = rememberBackdrop()
    val core = LocalCoreStrings.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(Cinema.colors.background),
        ) {
            BackupScreen(PaddingValues(top = top + 76.dp, bottom = bottom + 32.dp))
        }
        GlassBackButton(backdrop, core.back, onBack, Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp))
    }
}
