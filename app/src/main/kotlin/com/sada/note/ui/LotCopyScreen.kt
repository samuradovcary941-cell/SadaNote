package com.sada.note.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.data.showDay
import com.sada.note.data.parseDay
import java.time.temporal.ChronoUnit
import com.sada.note.funpay.LotHistory
import com.sada.note.funpay.LotTimeline
import com.sada.note.funpay.syncLotSales
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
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
    var chooseGame by remember(sourceId) { mutableStateOf(false) }
    var askPrices by remember { mutableStateOf(false) }
    var timeline by remember { mutableStateOf<LotTimeline?>(null) }
    var history by remember { mutableStateOf(LotHistory()) }
    var showHistory by remember { mutableStateOf(false) }
    var shownSales by remember { mutableStateOf(10) }
    var historyError by remember { mutableStateOf("") }

    val source = fp.accounts.firstOrNull { it.id == sourceId }
    val others = fp.accounts.filter { it.id != sourceId }
    val chosen = others.filter { it.id !in off }

    fun loadLots() {
        val src = source ?: return
        if (loading || busy) return
        loading = true
        error = ""
        scope.launch {
            runCatching {
                val client = fp.ready(src.id)
                val found = FunPayLotCopier(client).myLots()
                timeline = client.lotTimeline
                history = timeline?.snapshot() ?: LotHistory()
                try {
                    client.syncLotSales()
                    historyError = ""
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { historyError = "Даты продаж: " + e.fpText() }
                history = timeline?.snapshot() ?: LotHistory()
                found
            }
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
        timeline = null; history = LotHistory(); showHistory = false; shownSales = 10; historyError = ""
        loadLots()
    }
    // Refresh the UI from the background service's local records without additional network calls.
    LaunchedEffect(timeline) {
        while (timeline != null) {
            history = timeline?.snapshot() ?: LotHistory()
            delay(15_000)
        }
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
    var onlyPicked by remember(sourceId) { mutableStateOf(false) }
    var order by remember(sourceId) { mutableIntStateOf(0) }
    val duplicates=remember(lots){lots.filter{it.title.isNotBlank()}.groupBy{it.nodeId to it.title.trim().lowercase()}.values.filter{it.size>1}.flatten().map{it.offerId}.toSet()}
    val matches = lots.filter { lot ->
        (!onlyPicked || lot.offerId in picked) && (q.isEmpty() ||
            listOf(lot.title, lot.game, lot.section, lot.offerId.toString()).any { it.contains(q, true) })
    }
    val visible = when (order) {
        3 -> matches.filter{it.offerId in duplicates}
        1 -> matches.sortedBy { it.stock ?: Int.MAX_VALUE }
        2 -> matches.sortedByDescending { history.lots[it.offerId]?.created.orEmpty() }
        else -> matches
    }
    val hiddenCount = picked.size - visible.count { it.offerId in picked }
    LaunchedEffect(picked.isEmpty()) { if (picked.isEmpty()) onlyPicked = false }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 138.dp,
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

            item(key = "prices") {
                Column {
                    AccentButton(when {
                        loading -> "Изменить цены · загрузка…"
                        busy -> "Идёт обработка лотов…"
                        lots.isEmpty() -> "Загрузить лоты"
                        else -> "Изменить цены по игре"
                    }, CinemaIcons.Swap, {
                        if (!busy && !loading) {
                            if (lots.isEmpty()) loadLots() else chooseGame = true
                        }
                    }, Modifier.fillMaxWidth())
                    Text(source.name + " · " + if (lots.isEmpty()) "Сначала загрузите лоты" else "Игра или раздел · изменить на сумму или %",
                        style=t.caption, color=c.textSecondary, modifier=Modifier.padding(top=4.dp))
                }
            }
            item(key="desk"){PriceDesk(source.id,lots.filter{it.offerId in picked && hiddenCount==0 && !busy && !loading},::loadLots)}
            item(key = "accounts") {
                SurfaceCard(Modifier.animateContentSize(), padding = PaddingValues(14.dp)) {
                    Text(s.lcSource, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fp.accounts.forEach { acc ->
                            FilterChip(
                                acc.name + if (fp.accounts.size > 1) " · " + (if (fp.isMain(acc.id)) s.cpMain else s.cpTwink) else "",
                                acc.id == sourceId,
                                { if (!busy && !loading) sourceId = acc.id },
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

            if (historyError.isNotBlank() || history.sales.isNotEmpty()) {
                item(key = "sales_history") {
                    SurfaceCard(padding = PaddingValues(14.dp)) {
                        SoftButton("История продаж (${history.sales.count { !it.refunded }})", null,
                            { showHistory = !showHistory }, Modifier.fillMaxWidth())
                        if (historyError.isNotBlank()) Text(historyError, color = c.danger, style = t.caption)
                        if (showHistory) {
                            history.sales.take(shownSales).forEach { sale ->
                                Spacer(Modifier.height(12.dp))
                                Text(sale.title.ifBlank { "Заказ #${sale.orderId}" }, style = t.title.copy(fontSize = 13.sp),
                                    color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val label = if (sale.refunded) "Возврат" else if (sale.paidDate.isNotBlank()) "Заказ" else "Обнаружена оплата"
                                Text("$label: " + showDay(sale.paidDate.ifBlank { sale.observedDate }) +
                                    " · #" + sale.orderId + (sale.offerId?.let { " · лот #$it" } ?: " · без привязки к лоту"),
                                    style = t.caption.copy(fontSize = 11.sp), color = c.textSecondary)
                            }
                            if (shownSales < history.sales.size) SoftButton("Ещё", null, { shownSales += 10 }, Modifier.fillMaxWidth())
                        }
                    }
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

            item(key = "filters") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip("Все", order == 0 && !onlyPicked, { order = 0; onlyPicked = false; query = "" })
                    FilterChip("Мало товара", order == 1, { order = 1 })
                    FilterChip("Дубли · "+duplicates.size,order==3,{order=if(order==3)0 else 3})
                    FilterChip("Сначала новые", order == 2, { order = 2 })
                    if (picked.isNotEmpty()) FilterChip("Выбрано · ${picked.size}", onlyPicked, {
                        onlyPicked = !onlyPicked; query = ""
                    })
                }
            }
            if (visible.isEmpty() && lots.isNotEmpty()) item(key = "no_matches") {
                EmptyText(s.noneInFilter, Modifier.fillMaxWidth().padding(20.dp))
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
                    val isOpen = game in openGames || q.isNotEmpty() || onlyPicked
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
                if (game in openGames || q.isNotEmpty() || onlyPicked) items(glots, key = { it.offerId }) { lot ->
                    val on = lot.offerId in picked
                    val open = expanded == lot.offerId
                    Column(
                        Modifier
                            .animateContentSize()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .border(1.dp, if (on) c.accent.copy(alpha = 0.6f) else c.divider, RoundedCornerShape(18.dp))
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
                                    listOfNotNull(lot.price, lot.section, lot.stock?.let { "Остаток: $it" }).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = t.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                val dates = history.lots[lot.offerId]
                                val sale = history.lastSale(lot.offerId)
                                val created = when {
                                    !dates?.created.isNullOrBlank() -> "Создан: " + showDay(dates!!.created)
                                    !dates?.firstSeen.isNullOrBlank() -> "Обнаружен: " + showDay(dates!!.firstSeen)
                                    else -> "Создание: неизвестно"
                                }
                                val since=parseDay(dates?.created.orEmpty()) ?: parseDay(dates?.firstSeen.orEmpty())
                                if(since!=null && sale==null){
                                    val age=ChronoUnit.DAYS.between(since,java.time.LocalDate.now()).coerceAtLeast(0)
                                    Text((if(dates?.created.isNullOrEmpty())"Наблюдаем " else "На продаже ")+age+" дн.",style=t.label,color=if(age>=7)c.danger else c.textSecondary)
                                }
                                val sold = when {
                                    sale == null -> "Продажа: —"
                                    sale.paidDate.isNotBlank() -> "Последний заказ: " + showDay(sale.paidDate)
                                    else -> "Оплата обнаружена: " + showDay(sale.observedDate)
                                }
                                val startDay = parseDay(dates?.created.orEmpty())
                                val endDay = parseDay(sale?.paidDate.orEmpty())
                                val elapsed = if (startDay != null && endDay != null && !endDay.isBefore(startDay))
                                    " · " + ChronoUnit.DAYS.between(startDay, endDay) + " дн." else ""
                                Text("$created · $sold$elapsed", style = t.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                                    color = c.textSecondary, modifier = Modifier.padding(top = 5.dp))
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
            SurfaceCard(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(horizontal = 12.dp).padding(bottom = GlassNavBarClearance), padding = PaddingValues(10.dp)) {
                if (busy || loading) {
                    Text("Обработка…", style = t.label, color = c.textSecondary)
                } else if (hiddenCount > 0) {
                    Text("Скрыто фильтром: $hiddenCount из ${picked.size}", style = t.label, color = c.text)
                    Spacer(Modifier.height(8.dp))
                    SoftButton("Показать выбранные", null, { query = ""; onlyPicked = true }, Modifier.fillMaxWidth())
                } else {
                    AccentButton("Изменить цены · ${picked.size}", null, { askPrices = true }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (others.isNotEmpty()) SoftButton(s.cpCopy, null, {
                            if (chosen.isEmpty()) lines = listOf(CopyLine(s.cpPickTwink, false)) else askCopy = true
                        }, Modifier.weight(1f))
                        IconCircle(CinemaIcons.Trash, s.lcDelete, { askDelete = true }, tint = c.danger)
                        IconCircle(CinemaIcons.Close, s.cpNone, { picked = emptySet() })
                    }
                }
            }
        }
    }

    if (chooseGame && source != null) {
        BulkPriceDialog(source.id, source.name, lots, byGame=true,
            onClose = { chooseGame=false },
            onApplied = { chooseGame=false; loadLots() })
    }
    if (askPrices && source != null) {
        BulkPriceDialog(source.id, source.name, lots.filter { it.offerId in picked },
            onClose = { askPrices = false },
            onApplied = { askPrices = false; loadLots() })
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
