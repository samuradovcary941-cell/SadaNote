package com.sada.note.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import com.sada.note.funpay.CopyItem
import com.sada.note.funpay.CopyLine
import com.sada.note.funpay.CopyTarget
import com.sada.note.funpay.FunPayLotCopier
import com.sada.note.funpay.LocalFunPay
import com.sada.note.funpay.LotSource
import com.sada.note.funpay.MyLot
import com.sada.note.funpay.UnauthorizedException
import com.sada.note.funpay.copyLots
import com.sada.note.funpay.deleteLots
import com.sada.note.funpay.fpText
import com.sada.note.glass.GlassNavBarClearance
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import kotlinx.coroutines.launch

/**
 * Tab: manage the lots of one account, grouped by game. Tick a game for the whole category or open it and
 * tick single lots (for auto-delivery lots also single items), then copy them to the other accounts
 * or delete them.
 */
@Composable
fun LotCopyScreen(contentPadding: PaddingValues) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    var sourceId by remember { mutableStateOf(fp.mainId.ifEmpty { fp.activeId }) }
    var off by remember { mutableStateOf(setOf<String>()) }              // copy targets switched off
    var lots by remember { mutableStateOf<List<MyLot>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    var openGames by remember { mutableStateOf(setOf<String>()) }
    var expanded by remember { mutableStateOf<Long?>(null) }
    var detailBusy by remember { mutableStateOf<Long?>(null) }
    val details = remember { mutableStateMapOf<Long, LotSource>() }
    val goodsPick = remember { mutableStateMapOf<Long, Set<Int>>() }     // offer id → chosen item indexes
    var busy by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<List<CopyLine>>(emptyList()) }
    var askCopy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

    val source = fp.accounts.firstOrNull { it.id == sourceId }
    val others = fp.accounts.filter { it.id != sourceId }
    val chosen = others.filter { it.id !in off }

    fun loadLots() {
        val src = source ?: return
        if (loading || busy) return
        loading = true
        error = ""
        scope.launch {
            runCatching { FunPayLotCopier(fp.ready(src.id)).myLots() }
                .onSuccess { list ->
                    lots = list
                    loaded = true
                    picked = emptySet()
                    expanded = null
                    details.clear()
                    goodsPick.clear()
                    val games = list.map { it.game }.distinct()
                    openGames = if (games.size == 1) games.toSet() else emptySet()
                    if (list.isEmpty()) error = s.cpNoLots
                }
                .onFailure {
                    if (it is UnauthorizedException) fp.removeAccount(src.id)
                    error = it.fpText()
                }
            loading = false
        }
    }

    // The list loads by itself when the tab opens and whenever another account is picked.
    LaunchedEffect(sourceId) {
        lots = emptyList(); loaded = false; picked = emptySet(); lines = emptyList(); query = ""
        loadLots()
    }

    fun toggleGoods(lot: MyLot) {
        val src = source ?: return
        if (expanded == lot.offerId) {
            expanded = null
            return
        }
        expanded = lot.offerId
        if (lot.offerId in details || detailBusy != null) return
        detailBusy = lot.offerId
        scope.launch {
            runCatching { FunPayLotCopier(fp.ready(src.id)).load(lot.offerId) }
                .onSuccess {
                    details[lot.offerId] = it
                    goodsPick[lot.offerId] = it.goods.indices.toSet()
                }
                .onFailure { error = it.fpText() }
            detailBusy = null
        }
    }

    fun runCopy() {
        val src = source ?: return
        if (busy || loading) return
        val items = lots.filter { it.offerId in picked }.map { lot ->
            val d = details[lot.offerId]
            val keep = goodsPick[lot.offerId].orEmpty()
            CopyItem(lot, if (d != null) d.goods.filterIndexed { i, _ -> i in keep } else null)
        }
        val targets = chosen
        busy = true
        lines = listOf(CopyLine(s.cpCopying, null))
        scope.launch {
            try {
                val client = fp.ready(src.id)
                val ready = ArrayList<CopyTarget>()
                for (tw in targets) {
                    runCatching { fp.ready(tw.id) }
                        .onSuccess { ready += CopyTarget(tw.id, tw.name, it) }
                        .onFailure { lines = lines + CopyLine("✗ ${tw.name}: ${it.fpText()}", false) }
                }
                copyLots(client, items, ready) { lines = lines + it }
                haptics.confirm()
                lines = lines + CopyLine(s.cpFinished, true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is UnauthorizedException) fp.removeAccount(src.id)
                lines = lines + CopyLine(e.fpText(), false)
            }
            busy = false
        }
    }

    fun runDelete() {
        val src = source ?: return
        if (busy || loading) return
        val victims = lots.filter { it.offerId in picked }
        busy = true
        lines = listOf(CopyLine(s.lcDeleting, null))
        scope.launch {
            try {
                val client = fp.ready(src.id)
                deleteLots(
                    client, victims,
                    onLine = { lines = lines + it },
                    onDeleted = { id ->
                        lots = lots.filter { it.offerId != id }
                        picked = picked - id
                    },
                )
                haptics.confirm()
                lines = lines + CopyLine(s.cpFinished, true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is UnauthorizedException) fp.removeAccount(src.id)
                lines = lines + CopyLine(e.fpText(), false)
            }
            busy = false
        }
    }

    val q = query.trim().lowercase()
    val visible = if (q.isEmpty()) lots else lots.filter { it.title.lowercase().contains(q) || it.game.lowercase().contains(q) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp).entrance(0)) {
                    Text(s.cpTitle, style = t.headline, color = c.text)
                    Text(s.cpHint, style = t.caption, color = c.textSecondary)
                }
            }

            if (source == null) {
                item(key = "need") { EmptyText(s.lcNoAccounts, Modifier.fillMaxWidth().padding(32.dp)) }
                return@LazyColumn
            }

            item(key = "accounts") {
                SurfaceCard(Modifier.animateContentSize(), padding = PaddingValues(14.dp)) {
                    Text(s.lcSource, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fp.accounts.forEach { acc ->
                            FilterChip(
                                acc.name + if (fp.accounts.size > 1) " · " + (if (fp.isMain(acc.id)) s.cpMain else s.cpTwink) else "",
                                acc.id == sourceId,
                                { if (!busy) sourceId = acc.id },
                            )
                        }
                    }
                    if (others.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(s.lcTargets, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            others.forEach { tw ->
                                FilterChip(
                                    tw.name,
                                    tw.id !in off,
                                    { if (!busy) off = if (tw.id in off) off - tw.id else off + tw.id },
                                    icon = if (tw.id !in off) CinemaIcons.Check else null,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SadaField(query, { query = it }, Modifier.weight(1f), placeholder = s.lcSearch)
                        SoftButton(if (loading) s.cpLoading else s.lcRefresh, CinemaIcons.Refresh, ::loadLots)
                    }
                    if (error.isNotEmpty()) Text(error, style = t.label, color = c.danger, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
                }
            }

            if (lines.isNotEmpty()) {
                item(key = "result") {
                    SurfaceCard(Modifier.animateContentSize(), padding = PaddingValues(14.dp)) {
                        lines.forEach { l ->
                            Text(
                                l.text,
                                style = t.label,
                                color = when (l.ok) {
                                    true -> c.sold
                                    false -> c.danger
                                    null -> c.textSecondary
                                },
                                modifier = Modifier.padding(vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (visible.isNotEmpty()) {
                item(key = "pickbar") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            s.cpSelectedN.replace("{n}", picked.size.toString()) + " / " + lots.size,
                            style = t.label, color = c.textSecondary,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                        )
                        SoftButton(s.cpAll, null, { picked = picked + visible.map { it.offerId } })
                        SoftButton(s.cpNone, null, { picked = emptySet() })
                    }
                }
            }

            // Categories (games): tick the box to take the whole category, tap the name to open it.
            visible.groupBy { it.game }.forEach { (game, glots) ->
                item(key = "game_$game") {
                    val ids = glots.map { it.offerId }
                    val all = ids.all { it in picked }
                    val count = ids.count { it in picked }
                    val isOpen = game in openGames || q.isNotEmpty()
                    Row(
                        Modifier
                            .animateContentSize()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (count > 0) c.accent.copy(alpha = 0.14f) else c.surfaceHigh)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.bouncyClickable(pressedScale = 0.9f) {
                                if (!busy) picked = if (all) picked - ids.toSet() else picked + ids
                            },
                        ) { PickBox(all) }
                        Row(
                            Modifier
                                .weight(1f)
                                .bouncyClickable(pressedScale = 0.98f) { openGames = if (game in openGames) openGames - game else openGames + game }
                                .padding(start = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                game.ifBlank { "—" },
                                style = t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text("$count/${ids.size}", style = t.label, color = c.textSecondary)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isOpen) "▾" else "▸", style = t.title, color = c.textSecondary)
                        }
                    }
                }
                if (game in openGames || q.isNotEmpty()) items(glots, key = { it.offerId }) { lot ->
                    val on = lot.offerId in picked
                    val open = expanded == lot.offerId
                    Column(
                        Modifier
                            .animateContentSize()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .padding(14.dp),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .bouncyClickable(pressedScale = 0.98f) {
                                    if (!busy) picked = if (on) picked - lot.offerId else picked + lot.offerId
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PickBox(on)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(lot.title.ifBlank { "#${lot.offerId}" }, style = t.title.copy(fontSize = t.body.fontSize), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(lot.price, lot.section).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = t.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (on) {
                            Spacer(Modifier.height(8.dp))
                            SoftButton(if (detailBusy == lot.offerId) s.cpLoading else s.cpGoodsShow, null, { toggleGoods(lot) }, Modifier.fillMaxWidth())
                        }
                        val d = details[lot.offerId]
                        if (on && open && d != null) {
                            Spacer(Modifier.height(8.dp))
                            if (d.goods.isEmpty()) {
                                Text(s.cpGoodsNone, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp))
                            } else {
                                val keep = goodsPick[lot.offerId].orEmpty()
                                Text(
                                    s.cpGoodsCount.replace("{n}", keep.size.toString()).replace("{m}", d.goods.size.toString()),
                                    style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                                )
                                d.goods.forEachIndexed { i, g ->
                                    val gOn = i in keep
                                    Row(
                                        Modifier
                                            .padding(vertical = 2.dp)
                                            .fillMaxWidth()
                                            .bouncyClickable(pressedScale = 0.98f) {
                                                if (!busy) goodsPick[lot.offerId] = if (gOn) keep - i else keep + i
                                            }
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (gOn) c.accent.copy(alpha = 0.10f) else c.surfaceHigh)
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PickBox(gOn, 20)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            g.take(30) + if (g.length > 30) "…" else "",
                                            style = t.caption, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Action bar: appears as soon as something is ticked.
        if (picked.isNotEmpty() && source != null) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = GlassNavBarClearance),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (busy) {
                    SoftButton(s.cpCopying, null, {}, Modifier.fillMaxWidth())
                } else {
                    AccentButton(
                        s.cpCopy + " (${picked.size})",
                        CinemaIcons.Upload,
                        {
                            when {
                                others.isEmpty() -> lines = listOf(CopyLine(s.lcNoTargets, false))
                                chosen.isEmpty() -> lines = listOf(CopyLine(s.cpPickTwink, false))
                                else -> askCopy = true
                            }
                        },
                        Modifier.weight(1f),
                    )
                    SoftButton(
                        s.lcDelete,
                        CinemaIcons.Trash,
                        { askDelete = true },
                        tint = c.danger,
                        background = c.danger.copy(alpha = 0.14f),
                    )
                }
            }
        }
    }

    if (askCopy) {
        ConfirmDialog(
            title = s.cpCopyQ.replace("{n}", picked.size.toString()).replace("{m}", chosen.size.toString()),
            message = s.cpCopyHint,
            confirm = s.cpCopy,
            cancel = s.cancel,
            onDismiss = { askCopy = false },
            onConfirm = {
                askCopy = false
                runCopy()
            },
        )
    }
    if (askDelete) {
        val games = lots.filter { it.offerId in picked }.map { it.game.ifBlank { "—" } }.distinct()
        ConfirmDialog(
            title = s.lcDeleteQ.replace("{n}", picked.size.toString()),
            message = s.lcDeleteWarn.replace("{a}", source?.name.orEmpty()) +
                if (games.isNotEmpty()) "\n" + games.take(6).joinToString(", ") + if (games.size > 6) "…" else "" else "",
            confirm = s.lcDelete,
            cancel = s.cancel,
            danger = true,
            onDismiss = { askDelete = false },
            onConfirm = {
                askDelete = false
                runDelete()
            },
        )
    }
}

/** Round-cornered tick box. */
@Composable
internal fun PickBox(checked: Boolean, sizeDp: Int = 24) {
    val c = Cinema.colors
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) c.accent else c.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(CinemaIcons.Check, null, tint = c.onAccent, modifier = Modifier.size((sizeDp - 8).dp))
    }
}

/** "Main" / "Twink" status label. */
@Composable
internal fun RoleBadge(main: Boolean, modifier: Modifier = Modifier) {
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    Text(
        if (main) s.cpMain else s.cpTwink,
        style = Cinema.type.caption,
        color = if (main) c.accent else c.textSecondary,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (main) c.accent.copy(alpha = 0.18f) else c.surfaceHigh)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
