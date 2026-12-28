package com.sada.note.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import com.sada.note.theme.Cinema
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sada.note.funpay.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun BulkPriceDialog(accountId: String, accountName: String, allLots: List<MyLot>, byGame:Boolean = false,
                             onClose: () -> Unit, onApplied: () -> Unit) {
    fun MyLot.gameLabel() = game.ifBlank { section.ifBlank { "Раздел #$nodeId" } }
    fun MyLot.sectionLabel() = "$section · #$nodeId"
    val games=allLots.map { it.gameLabel() }.distinct().sorted()
    var game by remember(accountId) { mutableStateOf(games.singleOrNull().orEmpty()) }
    val every="Все разделы"
    var section by remember(game) { mutableStateOf(every) }
    val group=allLots.filter { it.gameLabel()==game }
    val lots=(if(!byGame) allLots else group.filter { section==every || it.sectionLabel()==section }).distinctBy { it.offerId }
    val fp = LocalFunPay.current
    val d=desk(accountId)
    val money=com.sada.note.data.LocalStore.current.money
    var mode by remember{mutableStateOf("Сейчас")}
    var floor by remember{mutableStateOf("")}
    var term by remember{mutableStateOf("7")}
    var cost by remember{mutableStateOf("")}
    val later=mode=="По возрасту"
    val timed=mode=="Скидка"
    val scope = rememberCoroutineScope()
    var delta by remember { mutableStateOf("-5") }
    var percent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<List<PriceChange>>(emptyList()) }
    var lines by remember { mutableStateOf<List<String>>(emptyList()) }
    var prepared by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    var processed by remember { mutableIntStateOf(0) }
    var saved by remember { mutableIntStateOf(0) }
    var stop by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(prepared, finished) { scroll.scrollTo(0) }

    fun prepare() {
        if (busy || lots.isEmpty()) return
        processed = 0; stop = false
        val amount = priceNumber(delta)
        if (amount == null || amount.signum() == 0) {
            lines = listOf("Введите ненулевое изменение, например -5 или +5.")
            return
        }
        val minimum=priceNumber(floor)
        if ((floor.isNotBlank() || later) && (minimum==null || minimum.signum()<=0)) {
            lines=listOf("Задайте положительный минимум в USD");return
        }
        if ((later || timed) && ((term.toIntOrNull() ?: 0) !in 1..365 || amount.signum()>=0)){
            lines=listOf("Нужно снижение и срок от 1 до 365");return
        }
        busy = true; lines = emptyList(); preview = emptyList(); prepared = false
        scope.launch {
            try {
                val worker = BulkPrices(fp.ready(accountId))
                for (lot in lots.distinctBy { it.offerId }) {
                    if (stop) break
                    try {
                        val c=worker.preview(lot,amount,percent)
                        if(minimum!=null && (c.currency!="$" || c.after<minimum)) error("Ниже минимума или не USD")
                        if(d.entries().any{it.optLong("id")==lot.offerId && it.optLong("until")>0} || d.p.contains("rule:"+lot.offerId)) error("Уже есть скидка или правило")
                        preview=preview+c
                    }
                    catch (e: CancellationException) { throw e }
                    catch (e: UnauthorizedException) { throw e }
                    catch (e: Exception) { lines = lines + "${lot.title.take(50)}: ${e.fpText()}" }
                    processed++
                    delay(300)
                }
                prepared = !stop
                if (stop) { preview = emptyList(); lines = emptyList() }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { lines = lines + e.fpText() }
            finally { busy = false }
        }
    }
    fun apply() {
        if (busy || !prepared) return
        processed = 0; stop = false; busy = true
        scope.launch {
            try {
                val worker = BulkPrices(fp.ready(accountId))
                for (change in preview) {
                    if (stop) break
                    try {
                        if(later){
                            val l=change.lot
                            val rule=org.json.JSONObject().put("id",l.offerId).put("node",l.nodeId).put("title",l.title)
                                .put("old",change.before.toPlainString()).put("new",change.after.toPlainString()).put("days",term.toInt())
                            d.set("rule:"+l.offerId,rule.toString())
                            d.event("Снижение запланировано #"+l.offerId)
                        }else{
                            worker.apply(change)
                            d.record(change,if(timed) System.currentTimeMillis()+term.toLong()*3600000L else 0L)
                        }
                        saved++
                        lines = lines + "✓ ${change.lot.title.take(50)}: ${change.after} ${change.currency}"
                    } catch (e: CancellationException) { throw e }
                    catch (e: UnauthorizedException) { throw e }
                    catch (e: Exception) { lines = lines + "✗ ${change.lot.title.take(50)}: ${e.fpText()}" }
                    processed++
                    delay(1200)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { lines = lines + e.fpText() }
            finally { busy = false; finished = true }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) { if (finished) onApplied() else onClose() } },
        containerColor = Cinema.colors.surface,
        titleContentColor = Cinema.colors.text,
        textContentColor = Cinema.colors.text,
        title = { Text(when {
            finished -> "Сохранено $saved из ${preview.size}"
            busy -> (if (prepared) "Сохранение" else "Проверка") + " · $processed / " + (if (prepared) preview.size else lots.size)
            prepared -> "Проверка цен"
            else -> "Изменить цены"
        }, style = Cinema.type.section) },
        text = {
            Column(Modifier.heightIn(max = 450.dp).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$accountName · лотов: ${lots.size}")
                if (byGame) {
                    if (!prepared && !busy && !finished) {
                        SelectField("Игра",game,games,{game=it; lines=emptyList()})
                        if (game.isNotEmpty()) SelectField("Раздел",section,
                            listOf(every)+group.map { it.sectionLabel() }.distinct().sorted(),{section=it;lines=emptyList()})
                    } else Text("$game · $section")
                }
                if (!prepared && !busy && !finished) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("-10", "-5", "+5", "+10").forEach { value ->
                            FilterChip(value + if (percent) "%" else " $", delta == value, { delta = value })
                        }
                    }
                    SelectField("Когда",mode,listOf("Сейчас","Скидка","По возрасту"),{mode=it})
                    if(later || timed){
                        SadaField(term,{term=it},label=if(later)"Дней без продажи от создания или обнаружения" else "Срок скидки, часов")
                        Small("Нужен фоновый режим. Проверка раз в 5 минут. При остановке возврат или снижение задержится.")
                    }
                    SadaField(floor,{floor=it},label=if(later)"Минимум USD" else "Минимум USD · необязательно")
                    SadaField(cost,{cost=it},label="Закупка каждого в TMT · для расчёта")
                    SadaField(delta, { delta = it }, label = "Изменение (+ / −)")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip("USD", !percent, { percent = false })
                        FilterChip("%", percent, { percent = true })
                    }
                    Text(if (percent) "Процент рассчитывается от цены каждого лота." else "Лоты в других валютах будут пропущены.",
                        style = Cinema.type.caption, color = Cinema.colors.textSecondary)
                }
                if (busy && stop) Text("Завершаем текущий лот…")
                if (finished) Text("Без подтверждения: ${processed - saved} · Не обработано: ${preview.size - processed}")
                if (prepared && !busy && !finished) Text("К изменению: ${preview.size} · Пропущено: ${lots.size - preview.size}")
                if(prepared) Head(when {later->"Один раз через $term дн. от создания или обнаружения";timed->"Скидка на $term ч.";else->"Сразу"})
                if (!finished) preview.forEach { p ->
                    if(p.currency=="$"){
                        val net=p.after.toDouble()*(1-money.fee/100)-money.fix
                        val buy=priceNumber(cost)?.toDouble()
                        Small(if(buy==null)"После комиссии: "+com.sada.note.data.money(net)+" $" else "Прибыль: "+com.sada.note.data.money(net-buy/money.rate)+" $")
                    }
                    Text("#${p.lot.offerId} · ${p.lot.title.take(70)}", style = Cinema.type.caption, color = Cinema.colors.textSecondary)
                    Text("${p.before} → ${p.after} ${p.currency}", style = Cinema.type.title, color = Cinema.colors.text)
                }
                lines.forEach { Text(it) }
                if (prepared && !finished) Text("Будет изменено: ${preview.size}. Проверьте цены перед сохранением.")
            }
        },
        confirmButton = {
            if (!busy) {
                when {
                    finished -> TextButton(onClick = onApplied) { Text("Готово") }
                    prepared && preview.isNotEmpty() -> TextButton(onClick = ::apply) { Text("Подтвердить") }
                    !prepared -> TextButton(onClick = ::prepare, enabled=lots.isNotEmpty()) { Text("Предпросмотр") }
                }
            }
        },
        dismissButton = {
            when {
                busy -> TextButton(onClick = { stop = true }, enabled = !stop) { Text("Остановить") }
                prepared && !finished -> TextButton(onClick = {
                    prepared = false; preview = emptyList(); lines = emptyList()
                }) { Text("Изменить") }
                !finished -> TextButton(onClick = onClose) { Text("Отмена") }
                else -> Unit
            }
        },
    )
}
