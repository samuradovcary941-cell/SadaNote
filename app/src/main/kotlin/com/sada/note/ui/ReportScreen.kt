package com.sada.note.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sada.note.data.Account
import com.sada.note.data.LocalStore
import com.sada.note.data.Money
import com.sada.note.data.Status
import com.sada.note.data.money
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.megatransition.core.ui.entrance
import kotlin.math.abs

/** Totals of a group of sales: revenue, withdrawal fees, purchases (in $) and profit. */
private data class Totals(val n: Int, val rev: Double, val fee: Double, val cost: Double) {
    val profit get() = rev - fee - cost

    companion object {
        fun of(list: List<Account>, m: Money) = Totals(
            n = list.size,
            rev = list.sumOf { it.price },
            fee = list.sumOf { if (it.price != 0.0) it.price * m.fee / 100 + m.fix else 0.0 },
            cost = list.sumOf { it.cost / m.rate },
        )
    }
}

/** Profit by month of sale, newest first, with the overall total on top. */
@Composable
fun ReportScreen(contentPadding: PaddingValues) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val m = store.money
    val sold = store.accounts.filter { it.status == Status.Sold }
    val months = sold.groupBy { if (it.dSold.length >= 7) it.dSold.take(7) else "0" }
        .toSortedMap(compareByDescending { it })
        .map { (k, v) -> k to Totals.of(v, m) }
    val total = Totals.of(sold, m)
    val max = maxOf(1.0, abs(total.profit), months.maxOfOrNull { abs(it.second.profit) } ?: 0.0)

    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Column(Modifier.padding(horizontal = 20.dp).entrance(0)) {
                Text(s.rpTitle, style = t.headline, color = c.text)
                Text(
                    s.rpNote.replace("{f}", money(m.fee)).replace("{x}", money(m.fix)),
                    style = t.caption,
                    color = c.textSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (sold.isEmpty()) {
            item(key = "empty") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(40.dp)
                        .entrance(1),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(CinemaIcons.Chart, null, tint = c.accent, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    EmptyText(s.rpEmpty)
                }
            }
        } else {
            item(key = "total") {
                MonthCard(s.tot, total, max, highlight = true, modifier = Modifier.padding(horizontal = 16.dp).entrance(1))
            }
            items(months, key = { it.first }) { (k, v) ->
                val label = if (k == "0") s.noDate else s.months[k.substring(5, 7).toInt() - 1] + " " + k.take(4)
                MonthCard(label, v, max, highlight = false, modifier = Modifier.padding(horizontal = 16.dp).animateItem())
            }
        }
    }
}

@Composable
private fun MonthCard(label: String, r: Totals, max: Double, highlight: Boolean, modifier: Modifier) {
    val s = LocalSadaStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val neg = r.profit < 0
    val share by animateFloatAsState((abs(r.profit) / max).toFloat().coerceIn(0f, 1f), tween(700), label = "bar")
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlight) c.accent.copy(alpha = 0.12f) else c.surface)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = t.title, color = c.text, modifier = Modifier.weight(1f))
            Text(
                (if (r.profit > 0) "+" else "") + money(r.profit) + " $",
                style = t.title.copy(fontSize = 18.sp),
                color = if (neg) c.danger else c.sold,
            )
        }
        Box(
            Modifier
                .padding(vertical = 10.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(c.surfaceHigh),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(share)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (neg) c.danger else c.sold),
            )
        }
        Text(
            "${s.soldN}: ${r.n} · ${s.rev} ${money(r.rev)} $ · ${s.fee} ${money(r.fee)} $ · ${s.buy} ${money(r.cost)} $",
            style = t.caption,
            color = c.textSecondary,
        )
    }
}
