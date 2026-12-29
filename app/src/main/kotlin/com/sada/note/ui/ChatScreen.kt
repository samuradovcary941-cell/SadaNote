package com.sada.note.ui
import kotlinx.coroutines.sync.withLock
import com.sada.note.funpay.AwayReply
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.LocalSyncReminders
import com.sada.note.data.Account
import com.sada.note.data.Describe
import com.sada.note.data.LocalStore
import com.sada.note.data.Store
import com.sada.note.data.Status
import com.sada.note.data.today
import com.sada.note.funpay.ChatContext
import com.sada.note.funpay.LocalFunPay
import com.sada.note.funpay.fpText
import com.sada.note.funpay.Msg
import com.sada.note.funpay.UnauthorizedException
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.ui.bouncyClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ready answers from the module; buyers write in Russian, so they stay Russian. */
private val TEMPLATES = listOf(
    "Здравствуйте! Аккаунт в наличии.",
    "Сейчас отправлю данные для входа.",
    "Подтвердите, пожалуйста, заказ после проверки.",
    "Спасибо за покупку! Оставьте отзыв.",
)

/** One FunPay dialog: history (refreshed every 10 s), quick replies and the linked account. */
@Composable
fun ChatScreen(chatId: String, chatName: String, onBack: () -> Unit, onOpenAccount: (String) -> Unit) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val core = LocalCoreStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val listState = rememberLazyListState()
    val ctx = LocalContext.current
    val profile = fp.activeId
    var messages by remember(chatId) { mutableStateOf<List<Msg>?>(null) }
    var error by remember(chatId) { mutableStateOf("") }
    var text by remember(chatId) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val store = LocalStore.current
    var product by remember(chatId) { mutableStateOf<ChatContext?>(null) }
    var productError by remember(chatId) { mutableStateOf("") }

    /** Which product the buyer means; the label is also kept for the chat list. */
    suspend fun loadProduct() {
        runCatching { fp.ready().fetchChatContext(chatId) }
            .onSuccess { cx ->
                product = cx
                productError = ""
                val label = cx.orders.firstOrNull { it.title.isNotBlank() }?.title ?: cx.viewing?.title.orEmpty()
                if (label.isNotEmpty()) store.setChatLot(chatId, label)
            }
            .onFailure { e ->
                if (e is UnauthorizedException) fp.logout()
                productError = e.fpText()
            }
    }

    suspend fun load() {
        runCatching { fp.ready().fetchHistory(chatId) }
            .onSuccess {
                error = ""
                if (it.any { m -> m.mine }) AwayReply.gate(profile,chatId).withLock {
                    if(com.sada.note.funpay.InventoryReply.manual(com.sada.note.funpay.Desk(ctx,profile),chatId,it)) AwayReply.markHandled(ctx,profile,chatId)
                }
                if (it != messages) messages = it
                it.lastOrNull()?.let { m ->
                    if (m.mine || (m.authorId ?: 0L) > 0L)
                        com.sada.note.funpay.Waiting.update(ctx, profile, chatId, !m.mine)
                }
            }
            .onFailure { e ->
                if (e is UnauthorizedException) fp.logout()
                error = e.fpText()
            }
    }
    // Read the product once the dialog is loaded and again whenever a new message arrives.
    val lastKey = messages?.lastOrNull()?.text.orEmpty().hashCode()
    LaunchedEffect(chatId, messages != null, lastKey) {
        if (messages != null) loadProduct()
    }
    LaunchedEffect(chatId) {
        while (true) {
            load()
            delay(10_000)
        }
    }
    LaunchedEffect(messages?.size) {
        val n = messages?.size ?: 0
        if (n > 0) listState.animateScrollToItem(n - 1)
    }

    fun send() {
        val msg = text.trim()
        if (msg.isEmpty() || sending) return
        sending = true
        scope.launch {
            runCatching {
                AwayReply.gate(profile,chatId).withLock {
                    fp.ready(profile).sendMessage(chatId, msg)
                    AwayReply.markHandled(ctx,profile,chatId)
                }
            }
                .onSuccess {
                    haptics.confirm()
                    com.sada.note.funpay.Waiting.update(ctx, profile, chatId, false)
                    if (text.trim() == msg) text = ""
                    load()
                }
                .onFailure { e ->
                    if (e is UnauthorizedException) fp.logout()
                    note = e.fpText()
                }
            sending = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        var panel by remember(profile,chatId){mutableStateOf(0)}
        val linkedAccount = store.links[chatId]?.let(store::account)
        val keyboard=androidx.compose.ui.platform.LocalFocusManager.current
        fun showPanel(which:Int){keyboard.clearFocus();panel=which}
        // Top bar
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(CinemaIcons.Back, core.back, onBack, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f).bouncyClickable{showPanel(1)},verticalAlignment=Alignment.CenterVertically){
                BuyerAvatar(chatName.ifBlank { chatId }, fp.chats?.find { it.id==chatId }?.avatar.orEmpty(),true)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)){
                    Text(chatName.ifBlank { chatId },style=t.title,color=c.text,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(linkedAccount?.let{"Аккаунт №"+it.num+" · Заказы"} ?: "Покупатель и заказы",
                        style=t.caption,color=c.textSecondary,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Icon(CinemaIcons.Chevron,"Покупатель и заказы",tint=c.textSecondary,modifier=Modifier.size(17.dp))
            }
            if (fp.botReady) {
                IconCircle(CinemaIcons.Send, s.fpToTg, {
                    val last = messages?.lastOrNull { !it.mine } ?: return@IconCircle
                    scope.launch {
                        runCatching { fp.sendToTelegram("${chatName.ifBlank { chatId }}: ${last.text}") }
                            .onSuccess { note = s.fpTgSent }
                            .onFailure { note = it.fpText() }
                    }
                }, size = 44.dp, tint = c.textSecondary)
            }
        }
        if(panel==1) SadaDialog("Покупатель",{panel=0},content={
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                ProductCard(chatId,product,productError,Modifier.fillMaxWidth())
                LinkedAccount(chatId,{panel=0;onOpenAccount(it)},Modifier.fillMaxWidth())
                BuyerPanel(desk(profile),chatId,chatName,product,messages.orEmpty(),linkedAccount?.price){text=it;panel=0}
            }
        }){SoftButton("Закрыть",null,{panel=0},Modifier.fillMaxWidth())}

        // Messages
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val list = messages
            when {
                list == null && error.isEmpty() -> CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.align(Alignment.Center).size(28.dp))
                list.isNullOrEmpty() -> EmptyText(error.ifEmpty { s.chEmpty }, Modifier.align(Alignment.Center).padding(32.dp))
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(list.size) { i -> Bubble(list[i], showAuthor = !list[i].mine && (i == 0 || list[i - 1].author != list[i].author)) }
                }
            }
        }
        if (note.isNotEmpty() || (error.isNotEmpty() && !messages.isNullOrEmpty())) {
            Text(note.ifEmpty { error }, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }

        if(panel==2) SadaDialog("Ответы",{panel=0},content={
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        val incoming = messages?.lastOrNull()?.takeIf { !it.mine && it.text.isNotBlank() && (it.authorId ?: 0L) > 0L }
        if (incoming != null && !sending) {
            val raw=remember(profile){ ctx.getSharedPreferences("ideas",0).getString(profile,"[]")!! }
            val ideas = remember(incoming.text,raw,chatName) { suggestions(raw,incoming.text,chatName) }
            Column(Modifier.padding(horizontal = 10.dp).fillMaxWidth().animateContentSize()
                .clip(RoundedCornerShape(18.dp)).background(c.accent.copy(alpha = 0.10f))
                .padding(horizontal = 14.dp, vertical = 10.dp)) {
                InventorySuggestions(profile,chatId,linkedAccount,messages.orEmpty(),{panel=0;onOpenAccount(it)},{text=it;panel=0},{load()})
                Text("Варианты ответа", style = t.label, color = c.accent)
                ideas.forEach { idea ->
                    Text(idea, style = t.body, color = c.text,
                        modifier = Modifier.fillMaxWidth().bouncyClickable(pressedScale = 0.98f) {
                            text = idea; panel=0
                            note = ""
                        }.padding(vertical = 6.dp))
                }
            }
        }
        val quick = buildList<Pair<String, String>> {
            linkedAccount?.takeIf { it.mailLogin.isNotBlank() }?.let {
                add(s.chCreds to "Данные для входа:\nПочта: ${it.mailLogin}\nПароль: ${it.mailPass}")
            }
            TEMPLATES.forEach { add(it to it) }
        }
        Small("Быстрые ответы")
        quick.forEach{(label,body)->
            Text(label,style=t.body,color=c.text,modifier=Modifier.fillMaxWidth().bouncyClickable {
                text=body;note="";panel=0
            }.padding(vertical=10.dp))
        }
        BuyerPanel(desk(profile),chatId,chatName,product,messages.orEmpty(),linkedAccount?.price){text=it;panel=0}
            }
        }){SoftButton("Закрыть",null,{panel=0},Modifier.fillMaxWidth())}
        if(panel==3) SadaDialog("Действия",{panel=0},content={
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState())){
                ChatTools(desk(profile),chatId,messages?.lastOrNull{!it.mine && (it.authorId ?: 0L)>0L}?.text.orEmpty(),text,{text=it;panel=0},{load();panel=0})
            }
        }){SoftButton("Закрыть",null,{panel=0},Modifier.fillMaxWidth())}
        Row(Modifier.padding(start=8.dp,end=12.dp,top=5.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
            IconCircle(CinemaIcons.Plus,"Действия",{showPanel(3)},size=42.dp,tint=c.textSecondary)
            IconCircle(CinemaIcons.Bolt,"Ответы",{showPanel(2)},size=42.dp,tint=c.accent)
            Spacer(Modifier.width(6.dp))
            SadaField(text, { text = it; note = "" }, Modifier.weight(1f).heightIn(max=120.dp), placeholder = s.chMessage, singleLine = false)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(46.dp)
                    .bouncyClickable(pressedScale = 0.85f, onClick = ::send)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (text.isBlank()) c.surfaceHigh else c.accent),
                contentAlignment = Alignment.Center,
            ) {
                if (sending) {
                    CircularProgressIndicator(color = c.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(CinemaIcons.Send, s.fpSend, tint = if (text.isBlank()) c.textTertiary else c.onAccent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun Bubble(m: Msg, showAuthor: Boolean) {
    val c = Cinema.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (m.mine) 16.dp else 4.dp,
                        bottomEnd = if (m.mine) 4.dp else 16.dp,
                    ),
                )
                .background(if (m.mine) c.accent.copy(alpha=.21f) else c.surfaceHigh)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (showAuthor && m.author.isNotEmpty()) {
                Text(m.author, style = Cinema.type.label.copy(fontSize = 12.sp), color = c.accent)
            }
            Text(m.text, style = Cinema.type.body.copy(fontSize = 15.sp), color = c.text)
        }
    }
}

/** The account this buyer is about: status buttons, or a picker to link one. */
@Composable
private fun LinkedAccount(chatId: String, onOpenAccount: (String) -> Unit, modifier: Modifier) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val toaster = LocalToaster.current
    val sync = LocalSyncReminders.current
    val haptics = rememberHaptics()
    var picking by remember { mutableStateOf(false) }
    val inventoryDesk=desk(LocalFunPay.current.activeId)
    val account = store.links[chatId]?.let(store::account)

    if (account == null) {
        Row(
            modifier
                .fillMaxWidth()
                .bouncyClickable(pressedScale = 0.97f) { picking = true }
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, c.textTertiary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(CinemaIcons.Plus, null, tint = c.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(s.chLink, style = t.label, color = c.text)
        }
    } else {
        fun setStatus(st: Status) {
            if (st == account.status) return
            haptics.confirm()
            store.upsert(account.copy(status = st, dSold = if (st == Status.Sold) account.dSold.ifEmpty { today() } else account.dSold))
            sync(false)
            toaster.show(s.stDone) {
                store.upsert(account)
                sync(false)
            }
        }
        Row(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccountArt(
                account,
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .bouncyClickable { onOpenAccount(account.id) },
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).bouncyClickable(pressedScale = 0.98f) { onOpenAccount(account.id) }) {
                Text(account.name(s.acc), style = t.title.copy(fontSize = 15.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.status(account.status), style = t.caption, color = statusColor(account.status), maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (account.status == Status.Wait) MiniAction(s.qList, null, primary = false) { setStatus(Status.Listed) }
                if (account.status != Status.Sold) MiniAction(s.qSold, null, primary = true) { setStatus(Status.Sold) }
                MiniAction(s.chChange, null, primary = false) { picking = true }
            }
        }
    }

    if (picking) {
        // Unsold accounts first.
        val options = store.accounts.sortedBy { it.status == Status.Sold }
        SadaDialog(title = s.chLink, onDismiss = { picking = false }, content = {
            Spacer(Modifier.height(10.dp))
            if (options.isEmpty()) Text(s.chNoAccounts, style = t.body, color = c.textSecondary)
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(options, key = { it.id }) { a ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (a.id == account?.id) c.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .bouncyClickable(pressedScale = 0.98f) {
                                inventoryDesk.set("stockAccount:$chatId","");store.link(chatId, a.id)
                                picking = false
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AccountArt(a, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name(s.acc), style = t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.chip(a.status), style = t.caption, color = statusColor(a.status))
                        }
                    }
                }
            }
        }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (account != null) {
                    SoftButton(s.chUnlink, null, {
                        inventoryDesk.set("stockAccount:$chatId","");store.link(chatId, null)
                        picking = false
                    }, Modifier.weight(1f), tint = c.danger)
                }
                SoftButton(s.cancel, null, { picking = false }, Modifier.weight(1f))
            }
        }
    }
}

/**
 * The product the buyer is writing about. Closed it is one line with the product name; a tap opens the lot,
 * the orders and the link to your account.
 */
@Composable
private fun ProductCard(chatId: String, cx: ChatContext?, error: String, modifier: Modifier) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val inventoryDesk=desk(LocalFunPay.current.activeId)
    val context = LocalContext.current
    var open by remember(chatId) { mutableStateOf(false) }
    val suggestion = remember(cx, store.accounts, store.dict) { cx?.let { suggestAccount(it, store) } }
    val first = cx?.orders?.firstOrNull { it.title.isNotBlank() }?.title ?: cx?.viewing?.title
    val summary = when {
        cx == null -> error.ifEmpty { "…" }
        first != null -> first
        else -> s.chNoProduct
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .animateContentSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .bouncyClickable(pressedScale = 0.99f) { open = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "📦 " + summary,
                style = t.caption,
                color = if (cx == null && error.isNotEmpty()) c.danger else c.text,
                maxLines = if (open) 3 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                CinemaIcons.Chevron, null, tint = c.textSecondary,
                modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (open) 270f else 90f },
            )
        }
        if (open && cx != null) {
            Text(s.chProduct, style = t.label, color = c.textSecondary)
            cx.viewing?.let { v -> ProductLine("👁 " + s.chViewing, v.title, v.url) { openUrl(context, it) } }
            cx.orders.forEach { o ->
                ProductLine("🧾 " + s.chOrderN + " #" + o.id, o.title.ifBlank { "—" }, o.url) { openUrl(context, it) }
            }
        }
        if (suggestion != null && store.links[chatId] != suggestion.id) {
            MiniAction(s.chSuggest + ": " + suggestion.name(s.acc), null, primary = true) { inventoryDesk.set("stockAccount:$chatId","");store.link(chatId, suggestion.id) }
        }
    }
}

@Composable
private fun ProductLine(label: String, title: String, url: String, onOpen: (String) -> Unit) {
    val c = Cinema.colors
    val t = Cinema.type
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (url.isNotEmpty()) Modifier.bouncyClickable(pressedScale = 0.98f) { onOpen(url) } else Modifier),
    ) {
        Text(label, style = t.caption, color = c.textSecondary)
        Text(title, style = t.body.copy(fontSize = 14.sp), color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Your account whose description equals the lot text on FunPay; only when exactly one fits. */
private fun suggestAccount(cx: ChatContext, store: Store): Account? {
    val titles = (cx.orders.map { it.title } + listOfNotNull(cx.viewing?.title)).filter { it.isNotBlank() }
    for (title in titles) {
        val key = lotKey(title)
        if (key.isEmpty()) continue
        val hits = store.accounts.filter { a ->
            listOf(Describe.short(a, store), Describe.short(a, store, true)).any { sameLot(key, lotKey(it)) }
        }
        val pick = hits.filter { it.status != Status.Sold }.ifEmpty { hits }
        if (pick.size == 1) return pick[0]
    }
    return null
}

private fun lotKey(text: String) = text.lowercase().filter { it.isLetterOrDigit() }

private fun sameLot(a: String, b: String) =
    a == b || (minOf(a.length, b.length) >= 20 && (a.startsWith(b) || b.startsWith(a)))
