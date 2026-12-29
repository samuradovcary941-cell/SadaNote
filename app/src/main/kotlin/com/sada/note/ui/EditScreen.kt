package com.sada.note.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.sada.note.LocalSyncReminders
import com.sada.note.data.Account
import com.sada.note.data.Describe
import com.sada.note.data.Images
import com.sada.note.data.Link
import com.sada.note.data.LocalStore
import com.sada.note.data.Status
import com.sada.note.data.Store
import com.sada.note.data.Translate
import com.sada.note.data.money
import com.sada.note.data.parseAmount
import com.sada.note.data.parseDay
import com.sada.note.data.showDay
import com.sada.note.data.today
import com.sada.note.glass.GlassSupport
import com.sada.note.glass.backdropSource
import com.sada.note.glass.rememberBackdrop
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.LocalLock
import com.sada.note.theme.Cinema
import com.megatransition.core.app.MegaBackHandler
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Everything the editor can change. Numbers stay text while typing. */
@Immutable
private data class Form(
    val status: Status,
    val phone: Boolean,
    val mail: Boolean,
    val social: Boolean,
    val mailLogin: String,
    val mailPass: String,
    val phoneNum: String,
    val wd: String,
    val dWait: String,
    val dBuy: String,
    val dSold: String,
    val cost: String,
    val price: String,
    val img: String,
    val dot: String,
    val sp: List<String>,
    val lp: List<String>,
    val uid: String,
    val nw: String,
    val nc: String,
    val nl: String,
    val ot: String,
    val lvl: String,
    val rank: String,
    val myth: String,
    val wpn: String,
    val kc: String,
    val car: String,
) {
    fun has(link: Link) = when (link) {
        Link.Phone -> phone
        Link.Mail -> mail
        Link.Social -> social
    }

    fun toggle(link: Link) = when (link) {
        Link.Phone -> copy(phone = !phone)
        Link.Mail -> copy(mail = !mail)
        Link.Social -> copy(social = !social)
    }

    /** The account as it would be saved (same rules as the web app's save handler). */
    fun toAccount(base: Account, waitDays: Int): Account = base.copy(
        status = status,
        phone = phone,
        mail = mail,
        social = social,
        mailLogin = mailLogin.trim(),
        mailPass = mailPass,
        phoneNum = phoneNum.trim(),
        dWait = dWait.ifEmpty { if (status == Status.Wait) dBuy.ifEmpty { today() } else "" },
        wd = maxOf(1, wd.trim().toIntOrNull() ?: waitDays),
        dBuy = dBuy,
        dSold = if (status == Status.Sold) dSold.ifEmpty { today() } else "",
        cost = parseAmount(cost),
        price = parseAmount(price),
        img = img,
        dot = dot,
        sp = sp,
        lp = lp,
        uid = uid.trim(),
        nw = nw.trim(),
        nc = nc.trim(),
        nl = nl.trim(),
        ot = ot.trim(),
        lvl = lvl.trim(),
        rank = rank,
        myth = myth,
        wpn = wpn,
        kc = kc,
        car = car,
    )

    companion object {
        fun of(a: Account?, store: Store): Form = Form(
            status = a?.status ?: Status.Wait,
            phone = a?.phone == true,
            mail = a?.mail == true,
            social = a?.social == true,
            mailLogin = a?.mailLogin.orEmpty(),
            mailPass = a?.mailPass.orEmpty(),
            phoneNum = a?.phoneNum.orEmpty(),
            wd = ((a?.wd ?: 0).takeIf { it > 0 } ?: store.waitDays).toString(),
            dWait = a?.dWait ?: today(),
            dBuy = a?.dBuy ?: today(),
            dSold = a?.dSold.orEmpty(),
            cost = a?.cost?.takeIf { it != 0.0 }?.let(::money).orEmpty(),
            price = a?.price?.takeIf { it != 0.0 }?.let(::money).orEmpty(),
            img = a?.img.orEmpty(),
            dot = a?.dot?.ifEmpty { null } ?: store.dot,
            sp = a?.sp.orEmpty(),
            lp = a?.lp.orEmpty(),
            uid = a?.uid.orEmpty(),
            nw = a?.nw.orEmpty(),
            nc = a?.nc.orEmpty(),
            nl = a?.nl.orEmpty(),
            ot = a?.ot?.ifEmpty { null } ?: "Продажа",
            lvl = a?.lvl.orEmpty(),
            rank = a?.rank.orEmpty(),
            myth = a?.myth.orEmpty(),
            wpn = a?.wpn.orEmpty(),
            kc = a?.kc.orEmpty(),
            car = a?.car.orEmpty(),
        )
    }
}

private fun isAmountChar(ch: Char) = ch.isDigit() || ch == '.' || ch == ','

/** Description-tab state that must survive switching between tabs. */
@androidx.compose.runtime.Stable
private class DescState {
    var enOn by mutableStateOf(false)
    var translating by mutableStateOf(false)
    var trError by mutableStateOf(false)
    var botImages by mutableStateOf<List<Uri>>(emptyList())
    var botAuto by mutableStateOf(true)
    var botActive by mutableStateOf(true)
    var botMsg by mutableStateOf("")

    // FunPay publishing
    var fpPrice by mutableStateOf<String?>(null)
    val fpExtra = androidx.compose.runtime.mutableStateMapOf<String, String>()
    var fpReport by mutableStateOf<com.sada.note.funpay.PublishReport?>(null)
    var fpBusy by mutableStateOf(false)
    var fpLines by mutableStateOf<List<Pair<String, Boolean?>>>(emptyList())
    var fpUrl by mutableStateOf<String?>(null)
    var fpAsk by mutableStateOf<String?>(null)
}

/** Add (accountId == null) or edit an account: Main, Description and Extra tabs. */
@Composable
fun EditScreen(accountId: String?, onClose: () -> Unit) {
    val store = LocalStore.current
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val core = LocalCoreStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val backdrop = rememberBackdrop()
    val syncReminders = LocalSyncReminders.current

    val original = remember(accountId) { accountId?.let { store.account(it) } }
    val base = remember(accountId) { original ?: Account(id = System.currentTimeMillis().toString()) }
    val initial = remember(accountId) { Form.of(original, store) }
    // The waiting start the account had, restored when "waiting" is chosen again.
    val wait0 = remember(accountId) { if (original?.status == Status.Wait) original.dWait else "" }
    var form by remember(accountId) { mutableStateOf(initial) }
    var tab by remember(accountId) { mutableIntStateOf(0) }
    var sIn by remember(accountId) { mutableStateOf("") }
    var lIn by remember(accountId) { mutableStateOf("") }
    var askDelete by remember { mutableStateOf(false) }
    var askDiscard by remember { mutableStateOf(false) }
    val desc = remember(accountId) { DescState() }

    val account = form.toAccount(base, store.waitDays)
    val dirty = form != initial || sIn.isNotBlank() || lIn.isNotBlank()

    /** Typed-but-not-added properties count too, like the web app. */
    fun commitPending() {
        var f = form
        if (sIn.isNotBlank()) f = f.copy(sp = f.sp + sIn.trim())
        if (lIn.isNotBlank()) f = f.copy(lp = f.lp + lIn.trim())
        form = f
        sIn = ""
        lIn = ""
    }

    fun leave() {
        if (dirty) askDiscard = true else onClose()
    }
    MegaBackHandler(enabled = dirty && !lock.visible) { askDiscard = true }

    fun save() {
        commitPending()
        haptics.confirm()
        store.upsert(form.toAccount(base, store.waitDays))
        syncReminders(true)
        onClose()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = Images.shrink(context, uri)
                if (data != null) form = form.copy(img = data) else toast(context, s.photoFail)
            }
        }
    }
    fun pickPhoto() {
        lock.external = true
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(c.background)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(Modifier.fillMaxWidth().padding(start=72.dp,end=16.dp,top=top+8.dp,bottom=12.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (original == null && form.mailLogin.isBlank()) s.newAccount else account.name(s.acc),
                        style=t.title,color=c.text,maxLines=1,overflow=TextOverflow.Ellipsis)
                    val p=store.money.profit(account)
                    Text(if(Privacy.hidden) "•••• $" else s.profit+" · "+money(p)+" $",style=t.caption,
                        color=if(p<0 && !Privacy.hidden)c.danger else c.sold)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(52.dp).bouncyClickable { pickPhoto() }) {
                    AccountArt(account,Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp)))
                    Icon(CinemaIcons.Camera,s.pick,tint=c.onAccent,modifier=Modifier.align(Alignment.BottomEnd)
                        .size(23.dp).clip(CircleShape).background(c.accent).padding(4.dp))
                }
            }
            // ---- Tabs -----------------------------------------------------------------------
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceHigh)
                    .padding(4.dp)
                    .entrance(2, key = accountId),
            ) {
                listOf(s.tab1, s.tab2, if(s.tab1=="Основное") "Цена и даты" else s.tab3).forEachIndexed { i, label ->
                    val on = tab == i
                    val bg by animateFloatAsState(if (on) 1f else 0f, tween(200), label = "tabBg")
                    Text(
                        label,
                        style = t.label.copy(fontSize = 13.sp),
                        color = if (on) c.onAccent else c.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.accent.copy(alpha = bg))
                            .bouncyClickable(pressedScale = 0.95f) {
                                haptics.tick()
                                tab = i
                            }
                            .padding(vertical = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                label = "editorTabs",
            ) { page ->
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (page) {
                        0 -> {
                            if(form.img.isNotEmpty()) SoftButton(s.removePhoto,CinemaIcons.Close,{form=form.copy(img="")},Modifier.fillMaxWidth())
                            MainTab(form, { form = it }, wait0)
                            if(original!=null) AccessReview(account,!dirty)
                        }
                        1 -> DescriptionTab(
                            form = form,
                            onForm = { form = it },
                            account = account,
                            accountId = accountId,
                            sIn = sIn,
                            onSIn = { sIn = it },
                            lIn = lIn,
                            onLIn = { lIn = it },
                            commitPending = ::commitPending,
                            st = desc,
                            onPublished = {
                                // The lot is on FunPay: mark the account as listed and keep it saved.
                                form = form.copy(status = Status.Listed)
                                store.upsert(form.toAccount(base, store.waitDays))
                                syncReminders(false)
                            },
                        )
                        else -> ExtraTab(form) { form = it }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(100.dp))
        }

        // ---- Fixed actions --------------------------------------------------------------
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, c.background, c.background)))
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (original != null) {
                IconCircle(CinemaIcons.Trash, s.del, { askDelete = true }, size=46.dp, tint=c.danger)
            }
            AccentButton(s.save, CinemaIcons.Check, ::save, Modifier.weight(1f))
        }
        GlassBackButton(backdrop, core.back, ::leave, Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp))
    }

    if (askDiscard) {
        ConfirmDialog(
            title = s.discardQ,
            confirm = s.discard,
            cancel = s.cancel,
            danger = true,
            onDismiss = { askDiscard = false },
            onConfirm = {
                askDiscard = false
                onClose()
            },
        )
    }
    if (askDelete) {
        ConfirmDialog(
            title = s.delQ,
            confirm = s.del,
            cancel = s.cancel,
            danger = true,
            onDismiss = { askDelete = false },
            onConfirm = {
                askDelete = false
                haptics.confirm()
                accountId?.let(store::delete)
                syncReminders(false)
                onClose()
            },
        )
    }
}

// ---- Tab 1: bindings, email, phone, status and waiting period ------------------------------
@Composable
private fun MainTab(form: Form, onForm: (Form) -> Unit, wait0: String) {
    val s = LocalSadaStrings.current
    val store = LocalStore.current
    val c = Cinema.colors
    val t = Cinema.type
    val haptics = rememberHaptics()
    var showPass by remember { mutableStateOf(false) }

    SurfaceCard {
        Label(s.links)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Link.entries.forEach { link ->
                LinkToggle(linkIcon(link), s.link(link), form.has(link), Modifier.weight(1f)) {
                    haptics.tick()
                    onForm(form.toggle(link))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SadaField(form.mailLogin, { onForm(form.copy(mailLogin = it)) }, label = s.mailLogin, keyboardType = KeyboardType.Email, trailing = {
            CopyButton({ form.mailLogin.trim() })
        })
        Spacer(Modifier.height(12.dp))
        SadaField(
            form.mailPass,
            { onForm(form.copy(mailPass = it)) },
            label = s.mailPass,
            keyboardType = KeyboardType.Password,
            secret = !showPass,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconCircle(if (showPass) CinemaIcons.EyeOff else CinemaIcons.Eye, if (showPass) s.hide else s.show, { showPass = !showPass }, size = 50.dp)
                    CopyButton({ form.mailPass }, secret = true)
                }
            },
        )
        AnimatedVisibility(form.phone) {
            Column {
                Spacer(Modifier.height(12.dp))
                SadaField(form.phoneNum, { onForm(form.copy(phoneNum = it)) }, label = s.phoneNum, keyboardType = KeyboardType.Phone, trailing = {
                    CopyButton({ form.phoneNum.trim() })
                })
            }
        }
    }
    SurfaceCard {
        Label(s.status)
        Status.entries.forEach { st ->
            StatusRow(s.status(st), statusColor(st), selected = form.status == st) {
                haptics.tick()
                var f = form.copy(status = st)
                if (st == Status.Sold && f.dSold.isEmpty()) f = f.copy(dSold = today())
                if (st == Status.Wait) f = f.copy(dWait = wait0.ifEmpty { today() }, wd = f.wd.ifEmpty { store.waitDays.toString() })
                onForm(f)
            }
        }
        AnimatedVisibility(form.status == Status.Wait) {
            Column(
                Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceHigh)
                    .padding(12.dp),
            ) {
                Text(s.waitDef, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(3, 7, 14).forEach { d ->
                        val on = form.wd.trim().toIntOrNull() == d
                        Text(
                            d.toString(),
                            style = t.button.copy(fontSize = 15.sp),
                            color = if (on) c.onAccent else c.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .bouncyClickable(pressedScale = 0.92f) { onForm(form.copy(wd = d.toString())) }
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) c.accent else c.surface)
                                .padding(vertical = 12.dp),
                        )
                    }
                    SadaField(
                        form.wd,
                        { v -> onForm(form.copy(wd = v.filter(Char::isDigit).take(2))) },
                        Modifier.width(70.dp),
                        keyboardType = KeyboardType.Number,
                    )
                }
                val from = parseDay(form.dWait.ifEmpty { form.dBuy })
                val n = form.wd.trim().toIntOrNull() ?: 0
                if (from != null && n > 0) {
                    Text(
                        s.wHint.replace("{d}", showDay(from.plusDays(n.toLong()))),
                        style = t.caption,
                        color = c.textSecondary,
                        modifier = Modifier.padding(start = 2.dp, top = 8.dp),
                    )
                }
            }
        }
    }
}

// ---- Tab 2: FunPay lot parameters, descriptions, translation, bot ----------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DescriptionTab(
    form: Form,
    onForm: (Form) -> Unit,
    account: Account,
    accountId: String?,
    sIn: String,
    onSIn: (String) -> Unit,
    lIn: String,
    onLIn: (String) -> Unit,
    commitPending: () -> Unit,
    st: DescState,
    onPublished: () -> Unit,
) {
    val s = LocalSadaStrings.current
    val store = LocalStore.current
    val lock = LocalLock.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val shortRu = Describe.short(account, store)
    val longRu = Describe.long(account, store)
    var section by androidx.compose.runtime.saveable.rememberSaveable(accountId) { mutableIntStateOf(-1) }
    fun toggle(i:Int){ section=if(section==i) -1 else i }
    PhotoLot(account,st.botImages,{st.botImages=it}) { d, review ->
        section=0
        val reviewText = "Фулл обзор ссылка в описании"
        val translations = d.details + d.short + (reviewText to "Full review link in description")
        val selected = form.sp.toMutableList()
        val seen = form.lp.map { itemKey(it) }.toMutableSet()
        val details = form.lp + d.details.keys.filter { seen.add(itemKey(it)) }
        if (selected.isEmpty()) {
            val candidates = (if (review) listOf(reviewText) else emptyList()) + d.short.keys
            for (phrase in candidates.distinct()) {
                val proposed = selected + phrase
                val ru = Describe.short(account.copy(sp = proposed), store)
                val en = Describe.short(account.copy(sp = proposed.map { store.dict[it]?.ifBlank { null } ?: translations[it] ?: it }), store)
                if (maxOf(ru.length,en.length) <= Describe.SHORT_MAX) selected.add(phrase)
            }
        }
        store.putTranslations(translations.filterKeys { (it in selected || it in details) && store.dict[it].isNullOrBlank() })
        val weapons = form.nw.ifBlank { d.nw }
        val level = form.lvl.ifBlank { form.nl.ifBlank { d.lvl } }
        onForm(form.copy(
            sp = selected, lp = details, uid = form.uid.ifBlank { d.uid },
            nw = weapons, nc = form.nc.ifBlank { d.nc }, nl = form.nl.ifBlank { level },
            lvl = level, rank = form.rank.ifBlank { d.rank }, myth = form.myth.ifBlank { d.myth },
            wpn = form.wpn.ifBlank { lotRange(weapons, Describe.WEAPONS) },
            kc = form.kc.ifBlank { d.kc }, car = form.car.ifBlank { d.car }
        ))
        st.enOn = true
    }


    // Lot parameters
    val filled=listOf(form.ot,form.lvl,form.rank,form.myth,form.wpn,form.kc,form.car).count{it.isNotBlank()}
    EditorGroup(s.lotTitle,form.ot+" · "+filled+"/7",section==0,{toggle(0)}) {
        SelectField(s.lotType, form.ot, Describe.OFFER_TYPES, { onForm(form.copy(ot = it)) })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            SadaField(form.lvl,{v->onForm(form.copy(lvl=v.filter(Char::isDigit)))},Modifier.weight(1f),label=s.lotLvl,keyboardType=KeyboardType.Number)
            SelectField(s.lotRank,form.rank,Describe.RANKS,{onForm(form.copy(rank=it))},Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectField(s.lotMyth, form.myth, Describe.MYTHICS, { onForm(form.copy(myth = it)) }, Modifier.weight(1f))
            SelectField(if(s.tab1=="Основное") "Оружие UP" else s.lotWpn, form.wpn, Describe.WEAPONS, { onForm(form.copy(wpn = it)) }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectField(s.lotKc, form.kc, Describe.KILL_CHATS, { onForm(form.copy(kc = it)) }, Modifier.weight(1f))
            SelectField(s.lotCar, form.car, Describe.CARS, { onForm(form.copy(car = it)) }, Modifier.weight(1f))
        }
    }

    // Short description
    EditorGroup(s.short,"${shortRu.length} / ${Describe.SHORT_MAX}",section==1,{toggle(1)}) {
        Label(s.dotLbl)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Describe.DOTS.forEach { d ->
                val on = form.dot == d
                Box(
                    Modifier
                        .size(42.dp)
                        .bouncyClickable(pressedScale = 0.85f) {
                            onForm(form.copy(dot = d))
                            store.updateDot(d)
                        }
                        .clip(CircleShape)
                        .background(if (on) c.accent.copy(alpha = 0.2f) else c.surfaceHigh)
                        .border(2.dp, if (on) c.accent else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(d, fontSize = 20.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        CounterLabel(s.short, shortRu.length, Describe.SHORT_MAX)
        PreviewBox(shortRu)
        PropList(form.sp) { i -> onForm(form.copy(sp = form.sp.filterIndexed { j, _ -> j != i })) }
        Spacer(Modifier.height(10.dp))
        AddProp(sIn, onSIn, s.shPh) {
            if (sIn.isNotBlank()) {
                onForm(form.copy(sp = form.sp + sIn.trim()))
                onSIn("")
            }
        }
        SwitchRow(null, s.sty, null, checked = store.styled) { store.updateStyled(!store.styled) }
    }

    // Long description
    EditorGroup(s.long,"UID · "+form.uid.ifBlank{"—"}+"   ·   "+form.lp.size+" поз.",section==2,{toggle(2)}) {
        CounterLabel(s.long, longRu.length, null)
        SadaField(form.uid, { v -> onForm(form.copy(uid = v.filter(Char::isDigit))) }, label = "UID", keyboardType = KeyboardType.Number)
        Spacer(Modifier.height(10.dp))
        NumRow(s.nW, form.nw) { onForm(form.copy(nw = it)) }
        NumRow(s.nC, form.nc) { onForm(form.copy(nc = it)) }
        NumRow(s.nL, form.nl) { onForm(form.copy(nl = it)) }
        PropList(form.lp) { i -> onForm(form.copy(lp = form.lp.filterIndexed { j, _ -> j != i })) }
        Spacer(Modifier.height(10.dp))
        AddProp(lIn, onLIn, s.lPh) {
            if (lIn.isNotBlank()) {
                onForm(form.copy(lp = form.lp + lIn.trim()))
                onLIn("")
            }
        }
        Spacer(Modifier.height(12.dp))
        PreviewBox(longRu)
    }

    // Translation
    val pending=Describe.untranslated(account,store.dict).size
    EditorGroup("English",if(pending>0)"Без перевода · $pending" else "Перевод и правка",section==3,{ toggle(3); if(pending==0) st.enOn=true }) {
        val missing = Describe.untranslated(account, store.dict).size
        SoftButton(
            if (st.translating) s.trBusy else s.trGo,
            CinemaIcons.Translate,
            {
                if (st.translating) return@SoftButton
                commitPending()
                st.trError = false
                st.translating = true
                scope.launch {
                    val phrases = Describe.untranslated(account.copy(sp = form.sp + listOfNotNull(sIn.trim().ifEmpty { null }), lp = form.lp + listOfNotNull(lIn.trim().ifEmpty { null })), store.dict)
                    val (done, ok) = Translate.all(phrases)
                    store.putTranslations(done)
                    st.translating = false
                    if (ok) st.enOn = true else st.trError = true
                }
            },
            Modifier.fillMaxWidth(),
        )
        val hint = when {
            st.trError -> s.trFail
            st.enOn && missing > 0 -> s.trHint + missing
            else -> ""
        }
        if (hint.isNotEmpty()) {
            Text(hint, style = t.caption, color = if (st.trError) c.danger else c.textSecondary, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
        AnimatedVisibility(st.enOn) {
            Column {
                Spacer(Modifier.height(14.dp))
                val se = Describe.short(account, store, en = true)
                CounterLabel(s.enShort, se.length, Describe.SHORT_MAX)
                PreviewBox(se)
                Spacer(Modifier.height(12.dp))
                Label(s.enLong)
                PreviewBox(Describe.long(account, store, en = true))
            }
        }
        // Every translated phrase can be corrected by hand; the previews above follow at once and the
        // fix is kept in the dictionary for the next account.
        val phrases = (account.sp + account.lp).distinct()
        if ((st.enOn || st.trError) && phrases.isNotEmpty()) {
            // Closed by default so a long description does not make the screen endless; opens by itself
            // when a translation failed and has to be filled in by hand.
            var trOpen by remember(st.trError) { mutableStateOf(st.trError) }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .bouncyClickable(pressedScale = 0.98f) { trOpen = !trOpen }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.trEdit + " (" + phrases.size + ")", style = Cinema.type.label, color = Cinema.colors.textSecondary, modifier = Modifier.weight(1f))
                Icon(
                    CinemaIcons.Chevron, null, tint = Cinema.colors.textSecondary,
                    modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (trOpen) 270f else 90f },
                )
            }
            AnimatedVisibility(trOpen) {
                Column {
                    Spacer(Modifier.height(6.dp))
                    phrases.forEach { ru ->
                        TranslationRow(
                            ru = ru,
                            en = store.dict[ru].orEmpty(),
                            onChange = { store.setTranslation(ru, it) },
                            onRedo = { scope.launch { Translate.one(ru)?.let { store.setTranslation(ru, it) } } },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    EditorGroup("Предпросмотр", "RU / EN · перед публикацией",section==4,{toggle(4)}) {
        var english by remember { mutableStateOf(false) }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            FilterChip("Русский",!english,{english=false})
            FilterChip("English",english,{english=true})
        }
        Spacer(Modifier.height(10.dp))
        if(english && pending>0) Small("Переведите оставшиеся фразы в разделе English · $pending")
        val heading=Describe.short(account,store,english)
        CounterLabel(s.short,heading.length,Describe.SHORT_MAX)
        PreviewBox(heading)
        Spacer(Modifier.height(10.dp))
        Label(s.long)
        PreviewBox(Describe.long(account,store,english))
    }
    SectionTitle("Публикация")
    var publishing by androidx.compose.runtime.saveable.rememberSaveable(accountId){mutableStateOf(false)}
    SurfaceCard(padding=androidx.compose.foundation.layout.PaddingValues(horizontal=14.dp,vertical=2.dp)){
        FoldTitle("Публикация",CinemaIcons.Upload,publishing,"Фото · "+st.botImages.size+"/10"){
            if(!st.fpBusy)publishing=!publishing
        }
    }
    if(publishing || st.fpBusy){
    MarketEstimate(account)
    // Pictures and delivery options: shared by FunPay publishing and the bot
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            st.botImages = uris.take(10)
            st.botMsg = ""
        }
    }
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftButton(s.fpPictures, CinemaIcons.Camera, {
                lock.external = true
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
            Spacer(Modifier.width(12.dp))
            Text(
                if (st.botImages.isEmpty()) s.botNone else s.botSel + st.botImages.size + "/10",
                style = t.caption,
                color = c.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }
        SwitchRow(null, s.fpAutoDelivery, null, checked = st.botAuto) { st.botAuto = !st.botAuto }
        SwitchRow(null, s.fpActive, null, checked = st.botActive) { st.botActive = !st.botActive }
    }

    PublishCard(account, accountId, st, commitPending, onPublished)

    // Send to the bot
    Fold("Экспорт для бота",CinemaIcons.Share){
    SurfaceCard {
        Text(s.botTitle, style = t.title, color = c.text)
        Text(s.botHint, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        AccentButton(s.botSend, CinemaIcons.Send, {
            commitPending()
            val a = account
            if (!(a.price > 0) || a.mailLogin.isEmpty() || a.mailPass.isEmpty()) {
                st.botMsg = s.botFill
                return@AccentButton
            }
            st.botMsg = ""
            val json = Describe.botJson(a.copy(id = accountId.orEmpty()), store, st.botImages.size, st.botAuto, st.botActive)
            val name = "lot-" + a.uid.ifEmpty { "n" + (if (a.num > 0) a.num else System.currentTimeMillis()) } + ".json"
            scope.launch {
                val uris = withContext(Dispatchers.IO) { runCatching { writeShare(context, name, json.toString(2), st.botImages) }.getOrNull() }
                if (uris == null) {
                    toast(context, s.noShare)
                    return@launch
                }
                val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                    clipData = android.content.ClipData.newRawUri(name, uris[0]).also { cd -> uris.drop(1).forEach { cd.addItem(android.content.ClipData.Item(it)) } }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                lock.external = true
                runCatching { context.startActivity(Intent.createChooser(send, s.botSend)) }.onFailure {
                    lock.external = false
                    toast(context, s.noShare)
                }
            }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        SoftButton(s.botJson, CinemaIcons.Copy, {
            commitPending()
            copyToClipboard(context, Describe.botJson(account.copy(id = accountId.orEmpty()), store, st.botImages.size, st.botAuto, st.botActive).toString(2), secret = true)
            st.botMsg = s.botCopied
        }, Modifier.fillMaxWidth())
        if (st.botMsg.isNotEmpty()) {
            Text(st.botMsg, style = t.caption, color = if (st.botMsg == s.botFill) c.danger else c.textSecondary, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
    }
    }
    }
}

/** Copies the JSON and the pictures into the shared cache folder and returns their URIs. */
private fun writeShare(context: Context, name: String, json: String, images: List<Uri>): List<Uri> {
    val dir = File(context.cacheDir, "share").apply {
        deleteRecursively()
        mkdirs()
    }
    val authority = context.packageName + ".files"
    val out = mutableListOf<Uri>()
    File(dir, name).also { it.writeText(json) }.let { out += FileProvider.getUriForFile(context, authority, it) }
    images.forEachIndexed { i, uri ->
        val f = File(dir, "img${i + 1}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input -> f.outputStream().use { input.copyTo(it) } }
        if (f.exists()) out += FileProvider.getUriForFile(context, authority, f)
    }
    return out
}

// ---- Tab 3: prices and dates -------------------------------------------------------------
@Composable
private fun ExtraTab(form: Form, onForm: (Form) -> Unit) {
    val s = LocalSadaStrings.current
    SurfaceCard {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SadaField(form.cost, { onForm(form.copy(cost = it.filter(::isAmountChar))) }, Modifier.weight(1f), label = s.cost, placeholder = "0", keyboardType = KeyboardType.Decimal)
            SadaField(form.price, { onForm(form.copy(price = it.filter(::isAmountChar))) }, Modifier.weight(1f), label = s.price, placeholder = "0", keyboardType = KeyboardType.Decimal)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(s.dBuy, form.dBuy, { onForm(form.copy(dBuy = it)) }, Modifier.weight(1f))
            if (form.status == Status.Sold) {
                DateField(s.dSold, form.dSold, { onForm(form.copy(dSold = it)) }, Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EditorGroup(title:String, detail:String, expanded:Boolean, toggle:()->Unit, content:@Composable ()->Unit) {
    val c=Cinema.colors
    SurfaceCard(padding=androidx.compose.foundation.layout.PaddingValues(horizontal=14.dp,vertical=2.dp)) {
        Row(Modifier.fillMaxWidth().bouncyClickable(pressedScale=0.99f,onClick=toggle).heightIn(min=48.dp),
            verticalAlignment=Alignment.CenterVertically){
            Text(title,style=Cinema.type.label,color=c.text,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(detail,style=Cinema.type.caption,color=c.textSecondary,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.widthIn(max=128.dp))
            Spacer(Modifier.width(6.dp))
            val angle by animateFloatAsState(if(expanded)270f else 90f,tween(180),label="section")
            Icon(CinemaIcons.Chevron,null,tint=c.textSecondary,modifier=Modifier.size(17.dp).graphicsLayer { rotationZ=angle })
        }
        AnimatedVisibility(expanded){
            Column(Modifier.padding(top=6.dp,bottom=12.dp)){content()}
        }
    }
}

// ---- Small building blocks -------------------------------------------------------------------
@Composable
private fun Label(text: String) {
    Text(text, style = Cinema.type.label, color = Cinema.colors.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
}

/** Label with "n/limit" on the right, red when over the limit. */
@Composable
private fun CounterLabel(text: String, count: Int, limit: Int?) {
    val c = Cinema.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, style = Cinema.type.label, color = c.textSecondary, modifier = Modifier.weight(1f))
        val over = limit != null && count > limit
        Text(
            if (limit != null) "$count/$limit" else count.toString(),
            style = Cinema.type.caption.copy(fontWeight = if (over) androidx.compose.ui.text.font.FontWeight.Bold else null),
            color = if (over) c.danger else c.textTertiary,
        )
    }
}

@Composable
private fun PropList(items: List<String>, onRemove: (Int) -> Unit) {
    val c = Cinema.colors
    items.forEachIndexed { i, text ->
        Row(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceHigh)
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = Cinema.type.body.copy(fontSize = 14.sp), color = c.text, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
            Box(
                Modifier
                    .size(42.dp)
                    .bouncyClickable(pressedScale = 0.85f) { onRemove(i) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(CinemaIcons.Close, null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AddProp(value: String, onValue: (String) -> Unit, placeholder: String, onAdd: () -> Unit) {
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    SadaField(
        value,
        onValue,
        label = s.addProp,
        placeholder = placeholder,
        trailing = {
            Box(
                Modifier
                    .size(50.dp)
                    .bouncyClickable(pressedScale = 0.85f, onClick = onAdd)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(CinemaIcons.Plus, s.addProp, tint = c.onAccent, modifier = Modifier.size(22.dp))
            }
        },
        onDone = onAdd,
    )
}

@Composable
private fun NumRow(label: String, value: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Cinema.type.body, color = Cinema.colors.text, modifier = Modifier.weight(1f))
        SadaField(value, { v -> onChange(v.filter(Char::isDigit)) }, Modifier.width(96.dp), keyboardType = KeyboardType.Number)
    }
}

@Composable
private fun StatusRow(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    val c = Cinema.colors
    val ring by animateFloatAsState(if (selected) 1f else 0f, label = "statusRing")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color.copy(alpha = 0.14f) else c.surfaceHigh)
            .border(1.dp, color.copy(alpha = 0.6f * ring), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(12.dp))
        Text(label, style = Cinema.type.title.copy(fontSize = 15.sp), color = if (selected) c.text else c.textSecondary, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = ring))
                .border(2.dp, if (selected) color else c.textTertiary.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(CinemaIcons.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun LinkToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Cinema.colors
    Column(
        modifier
            .bouncyClickable(pressedScale = 0.93f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) c.accent else c.surfaceHigh)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (on) c.onAccent else c.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, style = Cinema.type.label, color = if (on) c.onAccent else c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- Publishing on FunPay ----------------------------------------------------------------------

/** FunPay's lot-form fields for this category (PUBG Mobile accounts: type, level, rank...). */
private fun lotParams(a: Account) = listOf(
    "fields[type]" to a.ot.ifEmpty { "Продажа" },
    "fields[level]" to a.lvl,
    "fields[rank]" to a.rank,
    "fields[myth]" to a.myth,
    "fields[weapon]" to a.wpn,
    "fields[kill]" to a.kc,
    "fields[sport]" to a.car,
)

/**
 * Builds the lot from the account. Category fields, English texts and auto delivery are only
 * sent when the section's form has them ([formNames] from a check), so a wrong guess never
 * reaches FunPay; before the first check they are all listed and the check reports any missing.
 */
private fun buildDraft(
    a: Account,
    store: Store,
    nodeId: Long,
    price: String,
    st: DescState,
    images: List<com.sada.note.funpay.LotImage>,
    formNames: Set<String>?,
): com.sada.note.funpay.LotDraft {
    val extra = LinkedHashMap<String, String>()
    fun opt(k: String, v: String) {
        if (v.isNotBlank() && (formNames == null || k in formNames)) extra[k] = v
    }
    lotParams(a).forEach { (k, v) -> opt(k, v) }
    if (Describe.untranslated(a, store.dict).isEmpty()) {
        opt("fields[summary][en]", Describe.short(a, store, en = true))
        opt("fields[desc][en]", Describe.long(a, store, en = true))
    }
    if (st.botAuto && a.mailLogin.isNotEmpty()) {
        opt("secrets", "Почта: ${a.mailLogin} Пароль: ${a.mailPass}")
        opt("auto_delivery", "on")
    }
    st.fpExtra.forEach { (k, v) -> if (v.isNotBlank()) extra[k] = v }
    return com.sada.note.funpay.LotDraft(
        nodeId = nodeId,
        summary = Describe.short(a, store),
        price = price,
        description = Describe.long(a, store),
        active = st.botActive,
        images = images,
        extra = extra,
    )
}

/** One phrase: the Russian original and its English text, editable, with a button to translate it again. */
@Composable
private fun TranslationRow(ru: String, en: String, onChange: (String) -> Unit, onRedo: () -> Unit) {
    val c = Cinema.colors
    val t = Cinema.type
    Column {
        Text(ru, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        SadaField(
            en,
            onChange,
            placeholder = "…",
            trailing = { IconCircle(CinemaIcons.Refresh, null, onRedo, size = 40.dp, tint = c.textSecondary) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublishCard(account: Account, accountId: String?, st: DescState, commitPending: () -> Unit, onPublished: () -> Unit) {
    val s = LocalSadaStrings.current
    val store = LocalStore.current
    val fp = com.sada.note.funpay.LocalFunPay.current
    val lock = LocalLock.current
    val c = Cinema.colors
    val t = Cinema.type
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var pickSection by remember { mutableStateOf(false) }
    val price = st.fpPrice ?: account.price.takeIf { it > 0 }?.let(::money).orEmpty()
    val report = st.fpReport

    fun fail(e: Throwable) {
        if (e is com.sada.note.funpay.UnauthorizedException) fp.logout()
        st.fpLines = listOf((e.message ?: e.toString()) to false)
    }

    /** Lines that explain a check: missing required fields and keys the form doesn't have. */
    fun describe(r: com.sada.note.funpay.PublishReport): List<Pair<String, Boolean?>> = buildList {
        if (r.missing.isNotEmpty()) add(s.fpMissing + r.missing.joinToString(", ") to false)
        else if (r.dryRun) add(s.fpCheckOk to true)
        if (r.notInForm.isNotEmpty()) add(s.fpNotInForm + r.notInForm.joinToString(", ") to null)

    }

    suspend fun check(): com.sada.note.funpay.PublishReport {
        val pub = com.sada.note.funpay.FunPayPublisher(fp.ready())
        val r = pub.check(buildDraft(account, store, fp.nodeId, price, st, emptyList(), null))
        st.fpReport = r
        return r
    }

    fun runCheck() {
        if (st.fpBusy) return
        commitPending()
        st.fpBusy = true
        st.fpUrl = null
        st.fpLines = listOf(s.fpChecking to null)
        scope.launch {
            runCatching { check() }.onSuccess { st.fpLines = describe(it) }.onFailure(::fail)
            st.fpBusy = false
        }
    }

    fun publishNow() {
        st.fpBusy = true
        st.fpLines = listOf(s.fpPublishing to null)
        scope.launch {
            runCatching {
                val names = st.fpReport?.fields?.map { it.name }?.toSet()
                val images = withContext(Dispatchers.IO) {
                    st.botImages.take(10).map { com.sada.note.funpay.LotImage.fromUri(context, it) }
                }
                com.sada.note.funpay.FunPayPublisher(fp.ready())
                    .publish(buildDraft(account, store, fp.nodeId, price, st, images, names))
            }.onSuccess { r ->
                st.fpReport = r
                if (r.published) {
                    haptics.confirm()
                    st.fpUrl = r.resultUrl
                    st.fpLines = listOf(s.fpPublished to true) + describe(r).filter { it.second == null }
                    onPublished()
                } else {
                    st.fpLines = describe(r)
                }
            }.onFailure(::fail)
            st.fpBusy = false
        }
    }

    /** Publish = check first; stop on missing fields; confirm the currency; then save. */
    fun runPublish() {
        if (st.fpBusy) return
        commitPending()
        st.fpBusy = true
        st.fpUrl = null
        st.fpLines = listOf(s.fpChecking to null)
        scope.launch {
            runCatching { check() }.onSuccess { r ->
                if (r.missing.isNotEmpty()) {
                    st.fpLines = describe(r)
                } else {
                    val cur = r.currency
                    st.fpAsk = if (cur == null) s.fpPriceQ.replace("{p}", price) else s.fpCurrencyQ.replace("{c}", cur).replace("{p}", price)
                    st.fpLines = emptyList()
                }
            }.onFailure(::fail)
            st.fpBusy = false
        }
    }

    SurfaceCard {
        Text(s.fpPublishTitle, style = t.title, color = c.text)
        Text(s.fpPublishHint, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp))
        if (!fp.connected) {
            Text(s.fpNeedLogin, style = t.label, color = c.danger, modifier = Modifier.padding(top = 10.dp))
            return@SurfaceCard
        }
        Spacer(Modifier.height(12.dp))
        // Which FunPay account the lot goes to (when several are added).
        if (fp.accounts.size > 1) {
            Text("FunPay", style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fp.accounts.forEach { acc -> FilterChip(acc.name, fp.activeId == acc.id, { fp.switchTo(acc.id) }) }
            }
            Spacer(Modifier.height(12.dp))
        }
        // Section
        Text(s.fpSection, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .bouncyClickable(pressedScale = 0.98f) { pickSection = true }
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${fp.nodeName} · ${fp.nodeId}", style = t.body, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(CinemaIcons.Chevron, null, tint = c.textTertiary, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 90f })
        }
        Spacer(Modifier.height(12.dp))
        SadaField(
            price,
            { st.fpPrice = it.filter(::isAmountChar) },
            label = s.fpPriceOnFp + (report?.currency?.let { ", $it" } ?: ""),
            keyboardType = KeyboardType.Decimal,
        )
        // Required fields the form has but the app can't fill: chosen right here.
        val missingFields = report?.fields.orEmpty().filter { f ->
            f.required && f.type != "hidden" && report?.payload?.get(f.name).isNullOrBlank() && st.fpExtra[f.name].isNullOrBlank()
        } + report?.fields.orEmpty().filter { it.name in st.fpExtra.keys }
        missingFields.distinctBy { it.name }.forEach { f ->
            Spacer(Modifier.height(12.dp))
            val value = st.fpExtra[f.name].orEmpty()
            if (f.options.isNotEmpty()) {
                val byText = f.options.associate { it.second to it.first }
                SelectField(
                    f.label.ifBlank { f.name },
                    f.options.firstOrNull { it.first == value }?.second.orEmpty(),
                    listOf("") + f.options.map { it.second }.filter { it.isNotBlank() },
                    { txt -> st.fpExtra[f.name] = byText[txt].orEmpty() },
                )
            } else {
                SadaField(value, { st.fpExtra[f.name] = it }, label = f.label.ifBlank { f.name })
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(s.fpCheck, null, ::runCheck, Modifier.weight(1f))
            AccentButton(if (st.fpBusy) "…" else s.fpPublish, CinemaIcons.Store, ::runPublish, Modifier.weight(1f))
        }
        st.fpLines.forEach { (text, ok) ->
            Text(
                text,
                style = t.label,
                color = when (ok) {
                    true -> c.sold
                    false -> c.danger
                    null -> c.textSecondary
                },
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
        st.fpUrl?.let { url ->
            Spacer(Modifier.height(10.dp))
            SoftButton(s.fpOpenLot, CinemaIcons.External, {
                openUrl(context, url) { lock.external = true }
            }, Modifier.fillMaxWidth())
        }
    }

    st.fpAsk?.let { q ->
        ConfirmDialog(
            title = q,
            confirm = s.fpPublish,
            cancel = s.cancel,
            onDismiss = { st.fpAsk = null },
            onConfirm = {
                st.fpAsk = null
                publishNow()
            },
        )
    }
    if (pickSection) SectionDialog { pickSection = false }
}

/** Choose the FunPay section for new lots: from "My sections" or by id. */
@Composable
private fun SectionDialog(onClose: () -> Unit) {
    val s = LocalSadaStrings.current
    val fp = com.sada.note.funpay.LocalFunPay.current
    val c = Cinema.colors
    val t = Cinema.type
    var sections by remember { mutableStateOf<List<com.sada.note.funpay.Section>?>(null) }
    var error by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf(fp.nodeId.toString()) }
    LaunchedEffect(Unit) {
        runCatching { fp.ready().mySections() }
            .onSuccess { sections = it; if (it.isEmpty()) error = s.fpNoSections }
            .onFailure { error = it.message ?: it.toString() }
    }
    SadaDialog(title = s.fpSection, onDismiss = onClose, content = {
        Spacer(Modifier.height(10.dp))
        Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
            // The usual one first: PUBG Mobile accounts.
            val list = listOf(com.sada.note.funpay.Section(com.sada.note.funpay.FunPayHub.DEFAULT_NODE, 123, "PUBG Mobile", "Аккаунты")) +
                sections.orEmpty().filter { it.nodeId != com.sada.note.funpay.FunPayHub.DEFAULT_NODE }
            list.forEach { sec ->
                val on = sec.nodeId == fp.nodeId
                val name = listOf(sec.gameName, sec.name).filter { it.isNotBlank() }.joinToString(" · ")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (on) c.accent.copy(alpha = 0.16f) else Color.Transparent)
                        .bouncyClickable(pressedScale = 0.98f) {
                            fp.changeNode(sec.nodeId, name)
                            onClose()
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$name · ${sec.nodeId}", style = t.body, color = if (on) c.accent else c.text, modifier = Modifier.weight(1f))
                    if (on) Icon(CinemaIcons.Check, null, tint = c.accent, modifier = Modifier.size(18.dp))
                }
            }
            if (sections == null && error.isEmpty()) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.padding(12.dp).size(22.dp))
            }
            if (error.isNotEmpty()) Text(error, style = t.caption, color = c.textSecondary, modifier = Modifier.padding(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        SadaField(manual, { manual = it.filter(Char::isDigit) }, label = s.fpSectionId, keyboardType = KeyboardType.Number)
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(s.cancel, null, onClose, Modifier.weight(1f))
            AccentButton(s.ok, null, {
                manual.toLongOrNull()?.takeIf { it > 0 }?.let { id ->
                    if (id != fp.nodeId) fp.changeNode(id, sections?.firstOrNull { it.nodeId == id }?.let { listOf(it.gameName, it.name).filter(String::isNotBlank).joinToString(" · ") } ?: "FunPay")
                }
                onClose()
            }, Modifier.weight(1f))
        }
    }
}
