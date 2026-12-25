package com.sada.note.funpay

import android.content.Context
import com.sada.note.data.today
import org.json.JSONObject
import org.jsoup.nodes.Element
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Dates are stored per authenticated seller and offer ID, not by editable offer title. */
data class LotDates(val created: String = "", val firstSeen: String = "")
data class LotSale(
    val orderId: String, val offerId: Long?, val title: String, val paidDate: String,
    val observedDate: String, val refunded: Boolean = false, val linkChecked: Boolean = false,
)
data class LotHistory(val lots: Map<Long, LotDates> = emptyMap(), val sales: List<LotSale> = emptyList()) {
    fun lastSale(id: Long): LotSale? = sales.filter { !it.refunded && it.offerId == id }
        .maxByOrNull { it.paidDate.ifBlank { it.observedDate } }
}

internal fun offerIdFromUrl(raw: String): Long? {
    val url = runCatching { URI(raw) }.getOrNull() ?: return null
    if (url.host != null && (!url.host.equals("funpay.com", true) || url.scheme != "https")) return null
    val parameter = when (url.path?.trimEnd('/')) {
        "/lots/offerEdit" -> "offer"
        "/lots/offer" -> "id"
        else -> return null
    }
    return url.rawQuery.orEmpty().split('&').firstOrNull { it.substringBefore('=') == parameter }
        ?.substringAfter('=')?.toLongOrNull()?.takeIf { it > 0 }
}

/** Interpret only explicit dates; relative dates are resolved at the time they are fetched. */
internal fun funPayDay(raw: String, now: LocalDate = LocalDate.now()): String {
    val value = raw.trim()
    if (value.isBlank()) return ""
    if (value.matches(Regex("[0-9]{10}|[0-9]{13}"))) {
        return runCatching {
            val millis = value.toLong() * if (value.length == 10) 1000L else 1L
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                .takeIf { !it.isAfter(now) && it.year >= 2000 }?.toString().orEmpty()
        }.getOrDefault("")
    }
    runCatching { Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate().toString() }.getOrNull()?.let { return it }
    val iso = Regex("""\b\d{4}-\d{2}-\d{2}\b""").find(value)?.value
    if (iso != null) return runCatching { LocalDate.parse(iso).toString() }.getOrDefault("")
    val numeric = Regex("""\b\d{1,2}[.]\d{1,2}[.]\d{4}\b""").find(value)?.value
    if (numeric != null) return runCatching { LocalDate.parse(numeric, DateTimeFormatter.ofPattern("d.M.uuuu")).toString() }.getOrDefault("")
    val low = value.lowercase(Locale.ROOT)
    if (low.startsWith("сегодня") || low.startsWith("today")) return now.toString()
    if (low.startsWith("вчера") || low.startsWith("yesterday")) return now.minusDays(1).toString()
    val months = listOf("января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря")
    val english = listOf("january","february","march","april","may","june","july","august","september","october","november","december")
    val m = Regex("""\b(\d{1,2})\s+([\p{L}]+)(?:\s+(\d{4}))?""").find(low) ?: return ""
    val month = (months.indexOf(m.groupValues[2]).takeIf { it >= 0 } ?: english.indexOf(m.groupValues[2])) + 1
    if (month <= 0) return ""
    return runCatching {
        val year = m.groupValues[3].toIntOrNull()
        var date = LocalDate.of(year ?: now.year, month, m.groupValues[1].toInt())
        if (year == null && date.isAfter(now)) date = date.minusYears(1)
        date.takeIf { !it.isAfter(now) }?.toString().orEmpty()
    }.getOrDefault("")
}

internal fun explicitCreatedDate(element: Element): String {
    val raw = element.attr("data-created-at").ifBlank {
        element.selectFirst("time[itemprop=dateCreated]")?.attr("datetime").orEmpty()
    }
    return funPayDay(raw)
}

/** A private local timeline, independent of changing lot lists. */
internal class LotTimeline(ctx: Context, sellerId: Long) {
    private val prefs = ctx.getSharedPreferences("lot_timeline_$sellerId", Context.MODE_PRIVATE)
    companion object { private val guard = Any() }

    private fun readLot(id: Long): LotDates {
        val json = runCatching { JSONObject(prefs.getString("lot_$id", "{}").orEmpty()) }.getOrDefault(JSONObject())
        return LotDates(json.optString("created"), json.optString("firstSeen"))
    }
    fun recordLot(id: Long, confirmedCreated: String = ""): Unit = synchronized(guard) {
        if (id <= 0) return@synchronized
        val old = readLot(id)
        val value = LotDates(old.created.ifBlank { confirmedCreated }, old.firstSeen.ifBlank { today() })
        if (value != old) prefs.edit().putString("lot_$id", JSONObject()
            .put("created", value.created).put("firstSeen", value.firstSeen).toString()).apply()
    }
    fun recordSale(sale: LotSale): Unit = synchronized(guard) {
        val old = readSale(sale.orderId)
        val value = sale.copy(
            offerId = sale.offerId ?: old?.offerId,
            paidDate = sale.paidDate.ifBlank { old?.paidDate.orEmpty() },
            observedDate = old?.observedDate ?: sale.observedDate,
            title = sale.title.ifBlank { old?.title.orEmpty() },
            linkChecked = sale.linkChecked || old?.linkChecked == true || sale.offerId != null,
        )
        if (value != old) prefs.edit().putString("sale_${sale.orderId}", JSONObject()
            .put("offerId", value.offerId ?: 0L).put("title", value.title)
            .put("paidDate", value.paidDate).put("observedDate", value.observedDate)
            .put("refunded", value.refunded).put("linkChecked", value.linkChecked).toString()).apply()
    }
    private fun readSale(id: String): LotSale? = runCatching {
        val json = JSONObject(prefs.getString("sale_$id", null) ?: return null)
        LotSale(id, json.optLong("offerId").takeIf { it > 0 }, json.optString("title"),
            json.optString("paidDate"), json.optString("observedDate"), json.optBoolean("refunded"), json.optBoolean("linkChecked"))
    }.getOrNull()
    fun snapshot(): LotHistory = synchronized(guard) {
        val keys = prefs.all.keys
        LotHistory(
            keys.filter { it.startsWith("lot_") }.mapNotNull { it.removePrefix("lot_").toLongOrNull() }
                .associateWith { readLot(it) },
            keys.filter { it.startsWith("sale_") }.mapNotNull { readSale(it.removePrefix("sale_")) }
                .sortedByDescending { it.paidDate.ifBlank { it.observedDate } },
        )
    }
}
