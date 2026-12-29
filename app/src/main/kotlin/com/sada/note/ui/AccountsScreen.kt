package com.sada.note.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.LocalSyncReminders
import com.sada.note.data.Account
import com.sada.note.data.Describe
import com.sada.note.data.Link
import com.sada.note.data.LocalStore
import com.sada.note.data.Status
import com.sada.note.data.money
import com.sada.note.data.showDay
import com.sada.note.data.today
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.delay

fun linkIcon(link: Link) = when (link) {
    Link.Phone -> CinemaIcons.Phone
    Link.Mail -> CinemaIcons.Mail
    Link.Social -> CinemaIcons.Social
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    contentPadding: PaddingValues,
    onOpen: (String) -> Unit,
    go:(Int)->Unit,newLot:()->Unit,
) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var phoneF by rememberSaveable { mutableStateOf(0) }  // 0 any, 1 with a bound number, 2 without
    var sort by rememberSaveable { mutableStateOf(0) }    // 0 as stored, 1 newest, 2 oldest, 3 price down, 4 price up
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var dashboard by rememberSaveable { mutableStateOf(false) }
    val all = store.accounts
    val q = query.trim().lowercase()
    val rows = all
        .filter { filter == null || it.status.key == filter }
        .filter { phoneF == 0 || (phoneF == 1) == it.phone }
        .filter {
            q.isEmpty() || listOf(it.name(s.acc), it.mailLogin, it.uid, it.phoneNum, it.num.toString(), it.sp.joinToString(" "), it.lp.joinToString(" "))
                .joinToString(" ").lowercase().contains(q)
        }
        .let { list ->
            when (sort) {
                1 -> list.sortedWith(compareByDescending<Account> { it.dBuy }.thenByDescending { it.num })
                2 -> list.sortedWith(compareBy<Account> { it.dBuy.ifEmpty { "9999" } }.thenBy { it.num })
                3 -> list.sortedByDescending { it.price }
                4 -> list.sortedBy { it.price }
                else -> list
            }
        }
    val readyCount = all.count { it.isReady(store.waitDays) }

    // Below the status bar, so the sticky filters stop right under it.
    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).entrance(0),verticalAlignment=Alignment.CenterVertically){
                Text("Sada Note",style=Cinema.type.headline,color=c.text,modifier=Modifier.weight(1f))
                IconCircle(if(dashboard) CinemaIcons.Close else CinemaIcons.Chart,"Сводка и настройки",{dashboard=!dashboard},size=44.dp,tint=if(dashboard)c.accent else c.textSecondary)
                Spacer(Modifier.width(8.dp))
                IconCircle(CinemaIcons.Plus,"Добавить аккаунт",newLot,size=44.dp,tint=c.accent)
            }
        }
        item(key = "summary") { Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){SalesHome(go,dashboard)} }
        if (readyCount > 0) {
            item(key = "ready") {
                ReadyBanner(readyCount, Modifier.animateItem().padding(horizontal = 16.dp)) { filter = Status.Wait.key }
            }
        }
        if (all.isNotEmpty()) {
            stickyHeader(key = "chips") {
                val options = listOf<Pair<String?, String>>(null to s.all) + Status.entries.map { it.key to s.chip(it) }
                LazyRow(
                    Modifier
                        .fillMaxWidth()
                        .background(c.background)
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(options, key = { it.first ?: "all" }) { (key, label) ->
                        val count = if (key == null) all.size else all.count { it.status.key == key }
                        FilterChip(
                            label = "$label · $count",
                            selected = filter == key,
                            onClick = { filter = key },
                            dot = key?.let { statusColor(Status.of(it)) },
                        )
                    }
                }
            }
        }
        if (all.isNotEmpty()) {
            // Search and the extra filters: bound number and sorting by date or price.
            item(key = "search") {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                    SadaField(query,{query=it},Modifier.weight(1f),placeholder="Поиск аккаунта",
                        trailing=if(query.isNotEmpty()){{IconCircle(CinemaIcons.Close,"Очистить",{query=""},size=38.dp)}}else null)
                    Spacer(Modifier.width(8.dp))
                    IconCircle(CinemaIcons.Swap,"Фильтры и сортировка",{filtersOpen=!filtersOpen},
                        size=44.dp,tint=if(filtersOpen || phoneF!=0 || sort!=0)c.accent else c.textSecondary)
                }
            }
            if(filtersOpen) item(key="filters2"){
                FlowRow(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    MiniAction("Сбросить",null,false){phoneF=0;sort=0;filter=null;query="";filtersOpen=false}
                    FilterChip(s.fPhoneYes, phoneF == 1, { phoneF = if (phoneF == 1) 0 else 1 })
                    FilterChip(s.fPhoneNo, phoneF == 2, { phoneF = if (phoneF == 2) 0 else 2 })
                    listOf(s.fSortNew,s.fSortOld,s.fPriceDown,s.fPriceUp).forEachIndexed { i,label ->
                        FilterChip(label,sort==i+1,{sort=if(sort==i+1)0 else i+1})
                    }
                }
            }
        }
        if (rows.isEmpty()) {
            item(key = "empty") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 40.dp, vertical = 40.dp)
                        .entrance(3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(CinemaIcons.Gamepad, null, tint = c.accent, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    EmptyText(if (all.isEmpty()) s.empty else s.noneInFilter)
                }
            }
        } else {
            items(rows, key = { it.id }) { account ->
                AccountCard(
                    account,
                    onClick = { onOpen(account.id) },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                )
            }
        }
    }
}

/** "Ready to list: N" — accounts whose waiting period is over. Tapping shows the waiting ones. */
@Composable
private fun ReadyBanner(count: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = Cinema.colors
    val s = LocalSadaStrings.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(c.accent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(s.readyN + count, style = Cinema.type.button.copy(fontSize = 15.sp), color = c.onAccent, modifier = Modifier.weight(1f))
        Icon(CinemaIcons.Chevron, null, tint = c.onAccent, modifier = Modifier.size(18.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f })
    }
}

@Composable
internal fun SummaryCard(onFunPay: () -> Unit, modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val accounts = store.accounts
    val m = store.money
    val sold = accounts.filter { it.status == Status.Sold }
    val stock = accounts.filter { it.status != Status.Sold }
    val profit = sold.sumOf { m.profit(it) }
    val muted = Color(0xFFCCD8F8)
    val heroShape = RoundedCornerShape(22.dp)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(heroShape)
                .background(Brush.linearGradient(listOf(Color(0xFF254971), Color(0xFF11283E))))
                .padding(20.dp),
        ) {
            Text(s.profit + " · за всё время", style = t.label, color = muted)
            Spacer(Modifier.height(5.dp))
            Text(
                "${money(profit)} $",
                style = t.display.copy(fontSize = 36.sp, lineHeight = 42.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (profit < 0) Color(0xFFFFB5AD) else Color.White,
            )
            SalesWeek(sold)
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("1 $ = ${money(m.rate)} TMT\n${s.fee}: ${money(m.fee)} % + ${money(m.fix)} $",
                    style = t.caption, color = muted, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.15f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .bouncyClickable(pressedScale = 0.94f, onClick = onFunPay)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(CinemaIcons.External, s.funpayHint, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("FunPay", style = t.button.copy(fontSize = 13.sp), color = Color.White)
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashboardMetric(s.stock, stock.size.toString(), "${money(stock.sumOf { it.cost })} TMT",
                CinemaIcons.Gamepad, c.accent, Modifier.weight(1f).fillMaxHeight())
            DashboardMetric(s.soldN, sold.size.toString(), null,
                CinemaIcons.Check, c.sold, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun DashboardMetric(label: String, value: String, detail: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier) {
    val c = Cinema.colors
    val t = Cinema.type
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(c.surface).border(1.dp, c.divider, shape).padding(15.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = t.caption, color = c.textSecondary, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
            }
        }
        Text(value, style = t.headline, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (detail != null) Text(detail, style = t.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One account: artwork with a status stripe, prices, profit and quick actions. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AccountCard(account: Account, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val haptics = rememberHaptics()
    val toaster = LocalToaster.current
    val syncReminders = LocalSyncReminders.current
    val ready = account.isReady(store.waitDays)
    val color = if (ready) c.accent else statusColor(account.status)
    val profit = store.money.profit(account)
    // Extra info (date, days left) uses the short status name so it fits on one line.
    val extra = account.status == Status.Wait && !ready && account.hasTimer
    val statusText = buildString {
        append(if (ready) s.ready else if (extra) s.chip(account.status) else s.status(account.status))
        if (account.status == Status.Wait && !ready && account.hasTimer) {
            append(" · " + s.wLeft.replace("{n}", account.daysLeft(store.waitDays).toString()))
        }
    }

    fun advance() {
        val next = when (account.status) {
            Status.Wait -> account.copy(status = Status.Listed)
            Status.Listed -> account.copy(status = Status.Sold, dSold = today())
            Status.Sold -> return
        }
        haptics.confirm()
        store.upsert(next)
        syncReminders(false)
        toaster.show(s.stDone) {
            store.upsert(account)
            syncReminders(false)
        }
    }

    var details by rememberSaveable(account.id){mutableStateOf(false)}
    if(!details){
        Row(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface)
            .bouncyClickable(pressedScale=0.99f,onClick=onClick).padding(start=10.dp,end=4.dp,top=10.dp,bottom=10.dp),
            verticalAlignment=Alignment.CenterVertically){
            AccountArt(account,Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))){}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Text(account.name(s.acc),style=t.label,color=c.text,maxLines=1,overflow=TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(statusText,style=t.caption,color=color,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            if(!Privacy.hidden && account.price>0){
                Spacer(Modifier.width(6.dp))
                Text(money(account.price)+" $",style=t.label,color=c.text,maxLines=1)
            }
            IconCircle(CinemaIcons.Chevron,"Подробнее",{details=true},size=40.dp,tint=c.textSecondary)
        }
        return
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 132.dp)
            .bouncyClickable(pressedScale = 0.98f) {
                haptics.tick()
                onClick()
            }
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.divider, RoundedCornerShape(18.dp))
            .padding(8.dp),
    ) {
        AccountArt(account, Modifier.width(68.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp))) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(color),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        account.name(s.acc),
                        style = t.title.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(statusText, style = t.label.copy(fontSize = 11.sp), color = color,
                        modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(color.copy(alpha = 0.13f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Link.entries.forEach { link ->
                        val on = account.has(link)
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (on) c.text else c.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(linkIcon(link), s.link(link), tint = if (on) c.surface else c.textTertiary, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
            val dateLabels = buildList {
                if (account.dCreated.isNotBlank()) add("Добавлен: " + showDay(account.dCreated))
                if (account.dListed.isNotBlank()) add("Выставлен: " + showDay(account.dListed))
                if (account.status == Status.Sold && account.dSold.isNotBlank()) add("Продан: " + showDay(account.dSold))
            }
            if (dateLabels.isNotEmpty()) {
                Text(dateLabels.joinToString(" · "), style = t.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = c.textSecondary, modifier = Modifier.padding(top = 5.dp))
            }
            Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
            if(!Privacy.hidden) Row(verticalAlignment = Alignment.Bottom) {
                Price(s.buy, "${money(account.cost)} TMT")
                Spacer(Modifier.width(10.dp))
                Price(s.sell, "${money(account.price)} $")
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.profit, style = t.caption.copy(fontSize = 11.sp), color = c.textSecondary)
                    Text(
                        (if (profit > 0) "+" else "") + money(profit) + " $",
                        style = t.title.copy(fontSize = 15.sp),
                        color = if (profit < 0) c.danger else c.sold,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (account.status != Status.Sold) {
                    MiniAction(if (account.status == Status.Wait) s.qList else s.qSold, null, primary = true, onClick = ::advance)
                }
                CopyMini(s.qShort) { Describe.short(account, store) }
                CopyMini(s.qLong) { Describe.long(account, store) }
                MiniAction("Свернуть",null,false){details=false}
            }
        }
    }
}

/** Copy chip on a card: the icon becomes a check for a second. */
@Composable
private fun CopyMini(label: String, text: () -> String) {
    val context = LocalContext.current
    var done by remember { mutableIntStateOf(0) }
    LaunchedEffect(done) {
        if (done > 0) {
            delay(1000)
            done = 0
        }
    }
    MiniAction(label, if (done > 0) CinemaIcons.Check else CinemaIcons.Copy, primary = false) {
        val v = text()
        if (v.isNotEmpty()) {
            copyToClipboard(context, v)
            done++
        }
    }
}

@Composable
private fun Price(label: String, value: String) {
    Column {
        Text(label, style = Cinema.type.caption.copy(fontSize = 11.sp), color = Cinema.colors.textSecondary)
        Text(value, style = Cinema.type.title.copy(fontSize = 15.sp), color = Cinema.colors.text, maxLines = 1)
    }
}
