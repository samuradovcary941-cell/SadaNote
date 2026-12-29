package com.sada.note.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.funpay.ChatItem
import com.sada.note.funpay.FpAccount
import com.sada.note.funpay.fpText
import com.sada.note.funpay.FunPayService
import com.sada.note.funpay.LocalFunPay
import com.sada.note.funpay.UnauthorizedException
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.LocalLock
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.launch

/** FunPay: sign-in with golden_key, background work, raising lots and Telegram. Chats have their own tab. */
@Composable
fun FunPayScreen(contentPadding: PaddingValues, onOpenSite: () -> Unit,jump:Int,consume:()->Unit) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text("FunPay", style = t.headline, color = c.text, modifier = Modifier.padding(start = 4.dp).entrance(0))
        if (!fp.connected) {
            ConnectCard(Modifier.entrance(1))
        } else {
            Fold("Профили",CinemaIcons.Store,fp.username){
                AccountsCard(onOpenSite, Modifier.entrance(1))
            }
            var panel by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
            LaunchedEffect(jump){if(jump>=0){panel=jump;consume()}}
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                val tabs=listOf("Поднятие" to CinemaIcons.Upload,"Уведомления" to CinemaIcons.Bell,
                    "Автоответы" to CinemaIcons.Chat,"Telegram" to CinemaIcons.Send)
                repeat(2){r->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        repeat(2){col->
                            val i=r*2+col
                            val active=panel==i
                            val ink=if(active)c.onAccent else c.text
                            Row(Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                                .background(if(active)c.accent else c.surfaceHigh)
                                .bouncyClickable { panel=i }.padding(horizontal=10.dp,vertical=12.dp),
                                verticalAlignment=Alignment.CenterVertically){
                                Icon(tabs[i].second,null,tint=if(active)ink else c.accent,modifier=Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(tabs[i].first,style=t.label,color=ink)
                            }
                        }
                    }
                }
            }
            when (panel) {
                0 -> {
                    RaiseCard(Modifier.entrance(2))
                    Fold("Фоновая работа",CinemaIcons.Bell,if(fp.serviceOn)"Вкл." else "Выкл."){
                        BackgroundCard(Modifier.entrance(3))
                    }
                }
                1 -> SmartAlertsCard(fp.activeId)
                2 -> {
                    Fold("Автоответчик",CinemaIcons.Chat){
                        AwayReplyCard(fp.activeId)
                    }
                    Fold("Инвентарь и расписание",CinemaIcons.Calendar){ AwayOptions(fp.activeId) }
                    Fold("Шаблоны",CinemaIcons.Pencil){ ReplyEditor(fp.activeId) }
                }
                else -> TelegramCard(Modifier.entrance(2))
            }
        }
    }
}

/** Russian error text from the module, with the bad-key case signing out. */
private fun Throwable.text() = fpText()

@Composable
private fun ConnectCard(modifier: Modifier) {
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type

    SurfaceCard(modifier) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(CinemaIcons.Lock, null, tint = c.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(s.fpConnectTitle, style = t.section, color = c.text)
        Text(s.fpConnectHint, style = t.body, color = c.textSecondary, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(16.dp))
        KeyForm(onDone = {})
    }
}

/** golden_key field with the sign-in button; used for the first account and for every added one. */
@Composable
private fun KeyForm(onDone: () -> Unit) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Column {
        SadaField(key, { key = it; error = "" }, label = "golden_key", keyboardType = KeyboardType.Password, secret = true, error = error.isNotEmpty())
        if (error.isNotEmpty()) Text(error, style = t.label, color = c.danger, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        Spacer(Modifier.height(14.dp))
        AccentButton(if (busy) s.fpLoggingIn else s.fpLogin, CinemaIcons.Check, {
            if (busy || key.isBlank()) return@AccentButton
            busy = true
            scope.launch {
                runCatching { fp.login(key) }
                    .onSuccess {
                        haptics.confirm()
                        key = ""
                        onDone()
                    }
                    .onFailure { error = it.text() }
                busy = false
            }
        }, Modifier.fillMaxWidth())
    }
}

/** All FunPay accounts: tap one to make it the active one, add another with its own golden_key. */
@Composable
private fun AccountsCard(onOpenSite: () -> Unit, modifier: Modifier) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    var askRemove by remember { mutableStateOf<FpAccount?>(null) }
    var adding by remember { mutableStateOf(false) }
    SurfaceCard(modifier.animateContentSize()) {
        Text(s.fpAccList, style = t.title, color = c.text)
        Spacer(Modifier.height(10.dp))
        fp.accounts.forEach { acc ->
            val on = acc.id == fp.activeId
            Row(
                Modifier
                    .padding(vertical = 4.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) c.accent.copy(alpha = 0.14f) else c.surfaceHigh)
                    .pointerInput(acc.id) {
                        detectTapGestures(
                            onTap = { fp.switchTo(acc.id) },
                            onLongPress = { askRemove = acc },   // removing needs a deliberate long press
                        )
                    }
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (on) c.accent else c.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(acc.name.take(1).uppercase().ifEmpty { "F" }, style = t.title, color = if (on) c.onAccent else c.textSecondary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(acc.name, style = t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (on) c.sold else c.textTertiary))
                        Spacer(Modifier.width(6.dp))
                        Text(if (on) s.fpCurrent else s.fpConnected, style = t.caption, color = c.textSecondary)
                        if (on) NextRaiseInline()
                    }
                }
                if (fp.accounts.size > 1) {
                    Spacer(Modifier.width(8.dp))
                    // Tapping the status makes this account the main one; all others are twinks.
                    RoleBadge(fp.isMain(acc.id), Modifier.bouncyClickable(pressedScale = 0.92f) { fp.setMain(acc.id) })
                }
            }
        }
        if (fp.accounts.isNotEmpty()) Text(s.fpHoldDel, style = t.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
        if (fp.accounts.size > 1) Text(s.cpRoleHint, style = t.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(s.fpOpenSite, null, onOpenSite, Modifier.weight(1f))
            AccentButton(s.fpAddAcc, CinemaIcons.Plus, { adding = !adding }, Modifier.weight(1f))
        }
        if (adding) {
            Spacer(Modifier.height(14.dp))
            Text(s.fpConnectHint, style = t.caption, color = c.textSecondary)
            Spacer(Modifier.height(12.dp))
            KeyForm(onDone = { adding = false })
        }
    }
    askRemove?.let { acc ->
        ConfirmDialog(
            title = s.fpLogoutQ,
            message = acc.name,
            confirm = s.fpLogout,
            cancel = s.cancel,
            danger = true,
            onDismiss = { askRemove = null },
            onConfirm = {
                askRemove = null
                fp.removeAccount(acc.id)
            },
        )
    }
}

@Composable
private fun BackgroundCard(modifier: Modifier) {
    val fp = LocalFunPay.current
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val running by FunPayService.running.collectAsState()
    val status by FunPayService.status.collectAsState()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        lock.external = false
        fp.changeService(true) // runs either way; without the permission there are just no pop-ups
    }
    val power = context.getSystemService(PowerManager::class.java)
    var ignoring by remember { mutableStateOf(power?.isIgnoringBatteryOptimizations(context.packageName) == true) }
    LaunchedEffect(running) { ignoring = power?.isIgnoringBatteryOptimizations(context.packageName) == true }

    SurfaceCard(modifier) {
        SwitchRow(CinemaIcons.Bell, s.fpBgTitle, s.fpBgHint, checked = fp.serviceOn) {
            if (fp.serviceOn) {
                fp.changeService(false)
            } else if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                lock.external = true
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                fp.changeService(true)
            }
        }
        SwitchRow(CinemaIcons.Upload, s.fpAutoRaise, s.fpAutoRaiseHint, checked = fp.autoRaise) { fp.changeAutoRaise(!fp.autoRaise) }
        SwitchRow(CinemaIcons.Eye, s.fpOnline, s.fpOnlineHint, checked = fp.keepOnline) { fp.changeOnline(!fp.keepOnline) }
        val line = if (fp.serviceOn && running) status else if (!fp.serviceOn) s.fpStatusOff else status
        if (line.isNotEmpty()) {
            Row(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceHigh)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (fp.serviceOn && running) c.sold else c.textTertiary))
                Spacer(Modifier.width(10.dp))
                Text(line, style = t.caption, color = c.textSecondary)
            }
        }
        if (fp.serviceOn && !ignoring) {
            Spacer(Modifier.height(4.dp))
            SwitchRowLink(s.fpBattery, s.fpBatteryHint) {
                lock.external = true
                runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    .onFailure { lock.external = false }
            }
        }
    }
}

/** A tappable row that leads to a system screen. */
@Composable
private fun SwitchRowLink(title: String, hint: String, onClick: () -> Unit) {
    val c = Cinema.colors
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
                .background(c.danger.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(CinemaIcons.Bolt, null, tint = c.danger, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Cinema.type.title.copy(fontSize = Cinema.type.body.fontSize), color = c.text)
            Text(hint, style = Cinema.type.caption, color = c.textSecondary)
        }
        Icon(CinemaIcons.Chevron, null, tint = c.textTertiary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RaiseCard(modifier: Modifier) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var busy by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<List<Pair<String, Color?>>>(emptyList()) }

    fun raise(force: Boolean) {
        if (busy) return
        busy = true
        lines = listOf(s.fpRaising to null)
        scope.launch {
            runCatching { fp.ready().raiseAll(force) }
                .onSuccess { r ->
                    haptics.confirm()
                    fp.recordRaise(fp.activeId, r)
                    lines = buildList {
                        if (r.noLots) add(s.fpNoLots to null)
                        r.raised.forEach { add("✓ " + s.fpRaised + it to c.sold) }
                        r.waiting.forEach { (name, sec) ->
                            add("… " + s.fpWait.replace("{name}", name).replace("{m}", ((sec + 59) / 60).toString()) to null)
                        }
                        r.errors.forEach { (name, msg) -> add("✗ $name: $msg" to c.danger) }
                    }
                }
                .onFailure { e ->
                    if (e is UnauthorizedException) fp.logout()
                    lines = listOf(e.text() to c.danger)
                }
            busy = false
        }
    }

    SurfaceCard(modifier) {
        Text(s.fpRaiseTitle + if (fp.accounts.size > 1) " · " + fp.username else "", style = t.title, color = c.text)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentButton(s.fpRaise, CinemaIcons.Upload, { raise(false) }, Modifier.weight(1f))
            SoftButton(s.fpForce, null, { raise(true) }, Modifier.weight(1f))
        }
        lines.forEach { (text, color) ->
            Text(text, style = t.label, color = color ?: c.textSecondary, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
        RaiseTimers()
    }
}

/** Live countdown per category until FunPay allows the next raise. */
@Composable
private fun RaiseTimers() {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    if (fp.raiseUntil.isEmpty()) return
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }
    Text(s.rtNext, style = t.label, color = c.textSecondary, modifier = Modifier.padding(top = 14.dp, start = 4.dp, bottom = 4.dp))
    fp.raiseUntil.entries.sortedBy { it.value }.forEach { (name, until) ->
        val left = ((until - now) / 1000).coerceAtLeast(0)
        Row(
            Modifier
                .padding(top = 2.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = t.label, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                if (left == 0L) s.rtReady else "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60),
                style = t.title.copy(fontSize = 14.sp),
                color = if (left == 0L) c.sold else c.accent,
            )
        }
    }
}

@Composable
private fun TelegramCard(modifier: Modifier) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(!fp.botReady) }
    var token by remember { mutableStateOf("") }
    var chat by remember { mutableStateOf("") }

    SurfaceCard(modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.fpTgTitle, style = t.title, color = c.text)
                if (fp.botReady && !editing) Text(s.fpTgOn, style = t.caption, color = c.sold)
            }
            if (fp.botReady && !editing) IconCircle(CinemaIcons.Pencil, null, { editing = true }, size = 40.dp, tint = c.textSecondary)
        }
        if (editing) {
            Text(s.fpTgHint, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(12.dp))
            SadaField(token, { token = it }, label = s.fpTgToken, keyboardType = KeyboardType.Password, secret = true)
            Spacer(Modifier.height(10.dp))
            SadaField(chat, { chat = it.trim() }, label = s.fpTgChat, keyboardType = KeyboardType.Number)
            Spacer(Modifier.height(12.dp))
            AccentButton(s.save, CinemaIcons.Check, {
                if (token.isBlank() || chat.isBlank()) return@AccentButton
                scope.launch {
                    fp.saveBot(token, chat)
                    token = ""
                    chat = ""
                    editing = false
                }
            }, Modifier.fillMaxWidth())
        }
    }
}

/** Opens a lot or page on funpay.com in the browser. */
fun openUrl(context: android.content.Context, url: String, onBefore: () -> Unit = {}) {
    onBefore()
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** " · ⏱ 12:34": time to the nearest next raise of the active account, shown beside its name. */
@Composable
private fun NextRaiseInline() {
    val fp = LocalFunPay.current
    val c = Cinema.colors
    val t = Cinema.type
    if (fp.raiseUntil.isEmpty()) return
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val left = ((fp.raiseUntil.values.min() - now) / 1000).coerceAtLeast(0)
    val text = if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left % 3600 / 60, left % 60) else "%d:%02d".format(left / 60, left % 60)
    Text(" · ⏱ $text", style = t.caption, color = c.accent)
}
