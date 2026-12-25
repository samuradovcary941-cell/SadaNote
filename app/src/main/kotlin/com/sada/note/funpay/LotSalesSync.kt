package com.sada.note.funpay

import com.sada.note.data.today
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

/** Read-only sales scan. Existing FunPay layout is unofficial, so require an actual offer ID. */
internal suspend fun FunPayClient.syncLotSales() = withContext(Dispatchers.IO) {
    val history = lotTimeline ?: return@withContext
    val old = history.snapshot().sales.associateBy { it.orderId }
    val orders = lock.withLock {
        val (code, html) = getPage("${FunPayClient.BASE}/orders/trade")
        if (code != 200) throw FunPayException("Продажи: HTTP $code")
        val doc = Jsoup.parse(html, FunPayClient.BASE)
        if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
        val path = Regex("""(?:https://funpay[.]com)?/orders/([A-Za-z0-9]{3,32})/?""")
        doc.select("a.tc-item[href]").mapNotNull { row ->
            // This page is a seller's order list. Do not interpret arbitrary a.tc-item links.
            val id = path.matchEntire(row.attr("href").substringBefore('?'))?.groupValues?.get(1)
                ?: return@mapNotNull null
            if (row.selectFirst(".tc-order") == null) return@mapNotNull null
            val status = row.selectFirst(".tc-status")?.text()?.trim()?.lowercase().orEmpty()
            val refunded = row.hasClass("warning") || status in setOf("возврат", "возвращено", "refunded")
            val paid = row.hasClass("info") || status in setOf("оплачен", "закрыт", "paid", "closed", "completed")
            if (!paid && !refunded) return@mapNotNull null
            val dateElement = row.selectFirst(".tc-date-time")
            val date = funPayDay(dateElement?.selectFirst("time[datetime]")?.attr("datetime")
                ?.takeIf { it.isNotBlank() } ?: dateElement?.text().orEmpty())
            val offer = row.attr("data-offer-id").toLongOrNull()?.takeIf { it > 0 }
                ?: old[id]?.offerId
            LotSale(id, offer, row.selectFirst(".order-desc div, .order-desc")?.text().orEmpty(), date, today(), refunded)
        }.distinctBy { it.orderId }.take(30)
    }
    for (order in orders) history.recordSale(order)
    // Resolve at most 10 newly encountered orders per scan. Never correlate by title.
    for (order in orders.filter { it.offerId == null && !it.refunded && old[it.orderId]?.linkChecked != true }.take(10)) {
        try {
            val (checked, offer) = lock.withLock {
                val (status, html) = getPage("${FunPayClient.BASE}/orders/${order.orderId}/")
                if (status != 200) return@withLock false to null
                val doc = Jsoup.parse(html, FunPayClient.BASE)
                if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
                val seller = doc.selectFirst("ul.nav.navbar-nav.navbar-right.logged li.active a")
                if (seller?.text()?.trim() !in setOf("Продажи", "Sales", "Продажі")) return@withLock false to null
                val links = doc.select(".param-item").filter { param ->
                    val heading = param.selectFirst("h5")?.text()?.trim()?.lowercase().orEmpty()
                    heading in setOf("краткое описание", "short description", "короткий опис", "лот", "offer")
                }.flatMap { param -> param.select("a[href]").mapNotNull { offerIdFromUrl(it.absUrl("href")) } }
                    .distinct()
                true to links.singleOrNull()
            }
            if (checked) history.recordSale(order.copy(offerId = offer, linkChecked = true))
        } catch (e: CancellationException) { throw e }
        catch (e: UnauthorizedException) { throw e }
        catch (_: Exception) { /* Keep the unlinked order in history. */ }
        delay(250)
    }
}
