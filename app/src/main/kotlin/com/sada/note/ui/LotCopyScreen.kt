package com.sada.note.ui

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.sada.note.glass.GlassNavBarClearance
import com.sada.note.funpay.fpText
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import kotlinx.coroutines.launch

/**
 * Tab: copy lots from the main FunPay account to twinks: pick the twinks, load the main account's lots,
 * tick the lots (and, for lots with auto delivery, the items) and push them.
 */
@Composable
fun LotCopyScreen(contentPadding: PaddingValues) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    val main = fp.main
    val twinks = fp.twinks
    var off by remember { mutableStateOf(setOf<String>()) }            // twinks switched off
    var lots by remember { mutableStateOf<List<MyLot>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    var expanded by remember { mutableStateOf<Long?>(null) }
    var detailBusy by remember { mutableStateOf<Long?>(null) }
    val details = remember { mutableStateMapOf<Long, LotSource>() }
    val goodsPick = remember { mutableStateMapOf<Long, Set<Int>>() }   // offer id → chosen item indexes
    var busy by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<List<CopyLine>>(emptyList()) }
    var ask by remember { mutableStateOf(false) }

    val chosen = twinks.filter { it.id !in off }

    fun loadLots() {
        val m = main ?: return
        if (loading || busy) return
        loading = true
        error = ""
        lines = emptyList()
        scope.launch {
            runCatching { FunPayLotCopier(fp.ready(m.id)).myLots() }
                .onSuccess {
                    lots = it
                    picked = emptySet()
                    expanded = null
                    details.clear()
                    goodsPick.clear()
                    if (it.isEmpty()) error = s.cpNoLots
                }
                .onFailure {
                    if (it is UnauthorizedException) fp.removeAccount(m.id)
                    error = it.fpText()
                }
            loading = false
        }
    }

    fun toggleGoods(lot: MyLot) {
        val m = main ?: return
        if (expanded == lot.offerId) {
            expanded = null
            return
        }
        expanded = lot.offerId
        if (lot.offerId in details || detailBusy != null) return
        detailBusy = lot.offerId
        scope.launch {
            runCatching { FunPayLotCopier(fp.ready(m.id)).load(lot.offerId) }
                .onSuccess {
                    details[lot.offerId] = it
                    goodsPick[lot.offerId] = it.goods.indices.toSet()
                }
                .onFailure { error = it.fpText() }
            detailBusy = null
        }
    }

    fun runCopy() {
        val m = main ?: return
        if (busy || loading) return
        val items = lots.orEmpty().filter { it.offerId in picked }.map { lot ->
            val d = details[lot.offerId]
            val keep = goodsPick[lot.offerId].orEmpty()
            CopyItem(lot, if (d != null) d.goods.filterIndexed { i, _ -> i in keep } else null)
        }
        val targets = chosen
        busy = true
        lines = listOf(CopyLine(s.cpCopying, null))
        scope.launch {
            try {
                val source = fp.ready(m.id)
                val ready = ArrayList<CopyTarget>()
                for (tw in targets) {
                    runCatching { fp.ready(tw.id) }
                        .onSuccess { ready += CopyTarget(tw.id, tw.name, it) }
                        .onFailure { lines = lines + CopyLine("✗ ${tw.name}: ${it.fpText()}", false) }
                }
                copyLots(source, items, ready) { lines = lines + it }
                haptics.confirm()
                lines = lines + CopyLine(s.cpFinished, true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is UnauthorizedException) fp.removeAccount(m.id)
                lines = lines + CopyLine(e.fpText(), false)
            }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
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

            if (main == null || twinks.isEmpty()) {
                item(key = "need") { EmptyText(s.cpNeedTwo, Modifier.fillMaxWidth().padding(32.dp)) }
                return@LazyColumn
            }

            item(key = "accounts") {
                SurfaceCard(Modifier.animateContentSize()) {
                    Text(s.cpFrom, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(main.name, style = t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        RoleBadge(true)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(s.cpTo, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                    twinks.forEach { tw ->
                        val on = tw.id !in off
                        Row(
                            Modifier
                                .padding(vertical = 3.dp)
                                .fillMaxWidth()
                                .bouncyClickable(pressedScale = 0.98f) { if (!busy) off = if (on) off + tw.id else off - tw.id }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (on) c.accent.copy(alpha = 0.14f) else c.surfaceHigh)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PickBox(on)
                            Spacer(Modifier.width(12.dp))
                            Text(tw.name, style = t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            RoleBadge(false)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    AccentButton(if (loading) s.cpLoading else s.cpLoad, CinemaIcons.Refresh, ::loadLots, Modifier.fillMaxWidth())
                    if (error.isNotEmpty()) Text(error, style = t.label, color = c.danger, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
                }
            }

            if (lines.isNotEmpty()) {
                item(key = "result") {
                    SurfaceCard(Modifier.animateContentSize()) {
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

            val list = lots.orEmpty()
            if (list.isNotEmpty()) {
                item(key = "pickbar") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            s.cpSelectedN.replace("{n}", picked.size.toString()),
                            style = t.label, color = c.textSecondary,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                        )
                        SoftButton(s.cpAll, null, { picked = list.map { it.offerId }.toSet() })
                        SoftButton(s.cpNone, null, { picked = emptySet() })
                    }
                }
            }
            items(list, key = { it.offerId }) { lot ->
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

        if (picked.isNotEmpty() && main != null) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = GlassNavBarClearance),
            ) {
                AccentButton(
                    if (busy) s.cpCopying else s.cpCopy + " (${picked.size})",
                    CinemaIcons.Upload,
                    {
                        when {
                            busy -> {}
                            chosen.isEmpty() -> lines = listOf(CopyLine(s.cpPickTwink, false))
                            else -> ask = true
                        }
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (ask) {
        ConfirmDialog(
            title = s.cpCopyQ.replace("{n}", picked.size.toString()).replace("{m}", chosen.size.toString()),
            message = s.cpCopyHint,
            confirm = s.cpCopy,
            cancel = s.cancel,
            onDismiss = { ask = false },
            onConfirm = {
                ask = false
                runCopy()
            },
        )
    }
}

/** Round-cornered tick box. */
@Composable
private fun PickBox(checked: Boolean, sizeDp: Int = 24) {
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
