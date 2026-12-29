package com.sada.note.ui

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.data.LocalStore
import com.sada.note.funpay.ChatItem
import com.sada.note.funpay.LocalFunPay
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Chats tab (the module's first page): FunPay dialogs with the account linked to each,
 * refreshed every 20 s while the tab is open. A dialog opens [ChatScreen].
 */
@Composable
fun ChatsScreen(contentPadding: PaddingValues, onOpenChat: (String, String) -> Unit, onConnect: () -> Unit) {
    val fp = LocalFunPay.current
    val d=desk(fp.activeId)
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()

    var inbox by remember(fp.activeId) { mutableStateOf(0) }
    var search by remember(fp.activeId) { mutableStateOf("") }

    LaunchedEffect(fp.connected, fp.activeId) {
        while (fp.connected) {
            fp.refreshChats()
            delay(20_000)
        }
    }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "title") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp)
                    .entrance(0),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.fpChats, style = t.headline, color = c.text)
                    if (fp.connected && fp.username.isNotEmpty()) {
                        Text(fp.username, style = t.caption, color = c.textSecondary)
                    }
                }
                if (fp.connected) {
                    if (fp.chatsBusy) {
                        CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    IconCircle(CinemaIcons.Refresh, "Обновить чаты", { scope.launch { fp.refreshChats() } }, size = 44.dp, tint = c.textSecondary)
                }
            }
        }

        // Several FunPay accounts: one tap switches the whole list.
        if (fp.connected && fp.accounts.size > 1) {
            item(key = "accounts") {
                if (fp.accounts.size <= 3) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        fp.accounts.forEach { acc ->
                            FilterChip(acc.name, fp.activeId == acc.id, { fp.switchTo(acc.id) })
                        }
                    }
                } else {
                    // Many accounts: the current one, a tap opens the whole list.
                    var open by remember { mutableStateOf(false) }
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(fp.username + if (open) " ▴" else " ▾", true, { open = !open })
                        if (open) {
                            fp.accounts.filter { it.id != fp.activeId }.forEach { acc ->
                                FilterChip(acc.name, false, { fp.switchTo(acc.id); open = false })
                            }
                        }
                    }
                }
            }
        }

        if (!fp.connected) {
            item(key = "login") {
                SurfaceCard(Modifier.padding(horizontal = 16.dp).entrance(1)) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(CinemaIcons.Chat, null, tint = c.accent, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(s.chNeedLogin, style = t.body, color = c.textSecondary)
                    Spacer(Modifier.height(16.dp))
                    AccentButton(s.chGoConnect, CinemaIcons.Store, onConnect, Modifier.fillMaxWidth())
                }
            }
            return@LazyColumn
        }

        if (fp.chatsError.isNotEmpty()) {
            item(key = "error") {
                Text(fp.chatsError, style = t.label, color = c.danger, modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        val list = fp.chats
        if (list == null) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                }
            }
        } else if (list.isEmpty() && fp.chatsError.isEmpty()) {
            item(key = "empty") { EmptyText(s.fpNoChats, Modifier.fillMaxWidth().padding(40.dp)) }
        } else {
            val waiting=d.ctx.getSharedPreferences("waiting_"+d.id,0)
            val pending=list.filter { waiting.getLong("since_"+it.id,0L)>0L }.map { it.id }.toSet()
            val filtered = list.filter { chat ->
                (inbox==0 || (inbox==1 && chat.unread) || (inbox==2 && chat.id in pending)) && (search.isBlank() || chat.name.contains(search.trim(), true) ||
                    chat.text.contains(search.trim(), true))
            }.sortedByDescending { it.unread }
            item(key = "inbox_filters") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SadaField(search, { search = it }, placeholder = "Имя или последнее сообщение",
                        trailing=if(search.isEmpty()) null else { { IconCircle(CinemaIcons.Close,"Очистить",{search=""},size=40.dp) } })
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip("Все · ${list.size}", inbox==0, { inbox=0 })
                        FilterChip("Ждут · ${pending.size}", inbox==2, { inbox=2 })
                        FilterChip("Новые · ${fp.unread}", inbox==1, { inbox=1 })
                    }
                }
            }
            if (filtered.isEmpty()) item(key = "empty_search") { EmptyText(s.noneInFilter, Modifier.padding(20.dp)) }
            items(filtered.sortedByDescending{d.on("pin"+it.id)}, key = { it.id }) { chat ->
                ChatListRow(chat, Modifier.animateItem()) { onOpenChat(chat.id, chat.name) }
            }
        }
    }
}

@Composable
private fun ChatListRow(chat: ChatItem, modifier: Modifier, onClick: () -> Unit) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val haptics = rememberHaptics()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val linked = store.links[chat.id]?.let(store::account)
    val d=desk(LocalFunPay.current.activeId)
    val since=d.ctx.getSharedPreferences("waiting_"+d.id,0).getLong("since_"+chat.id,0)
    var now by remember{mutableStateOf(System.currentTimeMillis())}
    LaunchedEffect(since){while(since>0){delay(30000);now=System.currentTimeMillis()}}
    var actions by remember(chat.id){mutableStateOf(false)}
    if(actions) Row(Modifier.fillMaxWidth(),horizontalArrangement=androidx.compose.foundation.layout.Arrangement.SpaceEvenly){
        MiniAction(if(d.on("pin"+chat.id))"Открепить" else "Закрепить",null,true){d.flag("pin"+chat.id,!d.on("pin"+chat.id));actions=false}
        MiniAction(if(d.on("mute"+chat.id))"Вкл. автоответ" else "Без автоответа",null,false){d.flag("mute"+chat.id,!d.on("mute"+chat.id));actions=false}
        MiniAction("×",null,false){actions=false}
    }
    val name = (if(d.on("pin"+chat.id)) "★ " else "") + chat.name.ifBlank { chat.id }

    Row(
        modifier
            .fillMaxWidth()
            .pointerInput(chat.id){
                var dx=0f
                detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
                    if(kotlin.math.abs(dx)>48.dp.toPx()) actions=if(rtl) dx>0 else dx<0
                }){change,x->change.consume(); dx+=x}
            }
            .bouncyClickable(pressedScale = 0.98f) {
                haptics.tick()
                onClick()
            }
            .background(if(chat.unread) c.accent.copy(alpha=.065f) else c.background)
            .padding(horizontal=14.dp, vertical=9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BuyerAvatar(name,chat.avatar)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = t.title.copy(fontSize = 15.sp, fontWeight = if (chat.unread) FontWeight.ExtraBold else FontWeight.SemiBold),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (chat.unread) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(c.accent))
                }
            }
            Text(
                chat.text,
                style = t.caption.copy(fontSize = 14.sp),
                color = if (chat.unread) c.text else c.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            if(since>0) Small("Ожидает "+((now-since)/60000).coerceAtLeast(0)+" мин")
            val lot = store.chatLots[chat.id]
            if (!lot.isNullOrEmpty()) {
                Text(
                    "📦 " + lot,
                    style = t.caption,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (linked != null) {
                Text(
                    "↳ " + linked.name(s.acc) + " · " + s.chip(linked.status),
                    style = t.caption,
                    color = statusColor(linked.status),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            CinemaIcons.Chevron,
            null,
            tint = c.textTertiary,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { scaleX = if (rtl) -1f else 1f },
        )
    }
}
