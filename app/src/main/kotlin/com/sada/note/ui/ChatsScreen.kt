package com.sada.note.ui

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
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()

    var unreadOnly by remember(fp.activeId) { mutableStateOf(false) }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    IconCircle(CinemaIcons.Refresh, null, { scope.launch { fp.refreshChats() } }, size = 44.dp, tint = c.textSecondary)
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
            val filtered = list.filter { chat ->
                (!unreadOnly || chat.unread) && (search.isBlank() || chat.name.contains(search.trim(), true) ||
                    chat.text.contains(search.trim(), true))
            }.sortedByDescending { it.unread }
            item(key = "inbox_filters") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(c.accent.copy(alpha = 0.20f), c.surfaceHigh)))
                        .padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(fp.username.ifBlank { "FunPay" }, color = c.textSecondary, style = t.label)
                            Text(if (fp.unread == 0) "Всё прочитано" else "Непрочитанные", color = c.text, style = t.title)
                        }
                        Text(fp.unread.toString(), color = c.accent, style = t.headline.copy(fontSize = 30.sp))
                    }
                    SadaField(search, { search = it }, placeholder = "Имя или последнее сообщение")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip("Все · ${list.size}", !unreadOnly, { unreadOnly = false })
                        FilterChip("Непрочитанные · ${fp.unread}", unreadOnly, { unreadOnly = true })
                    }
                }
            }
            if (filtered.isEmpty()) item(key = "empty_search") { EmptyText(s.noneInFilter, Modifier.padding(20.dp)) }
            items(filtered, key = { it.id }) { chat ->
                ChatListRow(chat, Modifier.animateItem().padding(horizontal = 16.dp)) { onOpenChat(chat.id, chat.name) }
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
    val name = chat.name.ifBlank { chat.id }

    Row(
        modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.98f) {
                haptics.tick()
                onClick()
            }
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, if (chat.unread) c.accent.copy(alpha = 0.55f) else c.divider, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Initial in a circle; accent when there is something unread.
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (chat.unread) c.accent.copy(alpha = 0.15f) else c.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.take(1).uppercase(),
                style = t.title,
                color = if (chat.unread) c.accent else c.textSecondary,
            )
        }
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
                style = t.caption.copy(fontSize = 13.sp),
                color = if (chat.unread) c.text else c.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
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
