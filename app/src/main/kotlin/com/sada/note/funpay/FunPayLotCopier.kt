package com.sada.note.funpay

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import org.json.JSONObject
import org.jsoup.Jsoup

/*
 * Copying lots from the main FunPay account to twinks.
 * Reading your own lots (/lots/<node>/trade → a.tc-item, /lots/offerEdit?offer=<id>) follows
 * FunPayCardinal but has not been tried on a live account, so nothing is published without the
 * publisher's own form check first, and every step reports what happened.
 */

/** One of the seller's own lots as listed on its section page. */
/** [game] is the category (e.g. "PUBG Mobile"), [section] the lot section inside it. */
data class MyLot(val offerId: Long, val nodeId: Long, val section: String, val title: String, val price: String, val game: String = "", val stock: Int? = null)

/** A lot read from its edit form: everything needed to publish the same lot on another account. */
class LotSource(
    val offerId: Long,
    val nodeId: Long,
    val summary: String,
    val description: String,
    val paymentMsg: String,
    val price: String,
    val amount: String,
    val active: Boolean,
    val autoDelivery: Boolean,
    /** Auto-delivery goods, one per line of the "secrets" field. */
    val goods: List<String>,
    val imageUrls: List<String>,
    /** Other visible form fields (lot parameters, English texts…), carried over as they are. */
    val carry: Map<String, String>,
    val currency: String?,
)

/** What to copy: the lot and which of its goods (null = all of them). */
data class CopyItem(val lot: MyLot, val goods: List<String>?)

data class CopyTarget(val id: String, val name: String, val client: FunPayClient)

/** One line of the result list: [ok] true = done, false = failed, null = skipped / info. */
data class CopyLine(val text: String, val ok: Boolean?)

class FunPayLotCopier(private val client: FunPayClient) {

    companion object {
        private const val BASE = FunPayClient.BASE
        private val OFFER_RE = Regex("""offer=(\d+)""")
        // Fields the publisher or the target account's own form fill in; they are never carried over.
        private val SKIP = setOf(
            "offer_id", "node_id", "csrf_token", "price", "amount", "active", "auto_delivery", "secrets",
            "fields[summary][ru]", "fields[desc][ru]", "fields[payment_msg][ru]", "fields[images]",
        )
    }

    /** All lots of the account, section by section. */
    suspend fun myLots(): List<MyLot> = withContext(Dispatchers.IO) {
        val out = ArrayList<MyLot>()
        for (sec in client.mySections()) {
            client.lock.withLock {
                val (code, html) = client.getPage("$BASE/lots/${sec.nodeId}/trade")
                if (code != 200) return@withLock
                val section = sec.name
                for (a in Jsoup.parse(html, BASE).select("a.tc-item")) {
                    val offer = OFFER_RE.find(a.attr("href"))?.groupValues?.get(1)?.toLongOrNull()
                        ?: a.attr("data-offer").toLongOrNull()
                        ?: continue
                    client.lotTimeline?.recordLot(offer, explicitCreatedDate(a))
                    out += MyLot(
                        offer, sec.nodeId, section,
                        a.selectFirst(".tc-desc-text")?.text()?.trim().orEmpty(),
                        a.selectFirst(".tc-price")?.text()?.trim().orEmpty(),
                        sec.gameName,
                        a.selectFirst(".tc-amount")?.text()?.replace(Regex("\\s+"), "")?.toIntOrNull(),
                    )
                }
            }
            delay(300)
        }
        out
    }

    /** Reads the lot's edit form. */
    suspend fun load(offerId: Long): LotSource = withContext(Dispatchers.IO) {
        client.lock.withLock {
            val (code, html) = client.getPage("$BASE/lots/offerEdit?offer=$offerId")
            if (code == 404) throw FunPayException("Лот $offerId не найден")
            if (code != 200) throw FunPayException("offerEdit: HTTP $code")
            val doc = Jsoup.parse(html, BASE)
            val form = doc.selectFirst("form.form-offer-editor")
                ?: doc.select("form").firstOrNull { it.selectFirst("[name=node_id]") != null }
                ?: run {
                    if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
                    throw FunPayException("Форма лота $offerId не найдена")
                }
            val pub = FunPayPublisher(client)
            val fields = pub.parseForm(form)
            client.lotTimeline?.recordLot(offerId, explicitCreatedDate(form))
            fun v(name: String) = fields[name]?.value.orEmpty()

            val node = v("node_id").toLongOrNull() ?: throw FunPayException("В форме лота нет раздела (node_id)")
            val goods = v("secrets").lines().map { it.trim() }.filter { it.isNotEmpty() }
            // Pictures: thumbnails next to the fields[images] input (best effort).
            val group = form.selectFirst("[name=\"fields[images]\"]")?.parents()?.firstOrNull { it.hasClass("form-group") }
            val images = group?.select("img[src]")?.map { it.absUrl("src") }?.filter { it.isNotBlank() }?.distinct().orEmpty()
            // Everything else that is visible and filled in.
            val carry = LinkedHashMap<String, String>()
            for (f in fields.values) {
                if (f.type == "hidden" || f.name in SKIP) continue
                if ((f.type == "checkbox" || f.type == "radio") && f.value.isBlank()) continue
                if (f.value.isNotBlank()) carry[f.name] = f.value
            }
            LotSource(
                offerId = offerId,
                nodeId = node,
                summary = v("fields[summary][ru]").trim(),
                description = v("fields[desc][ru]").trim(),
                paymentMsg = v("fields[payment_msg][ru]").trim(),
                price = v("price").trim(),
                amount = v("amount").trim(),
                active = v("active") == "on",
                autoDelivery = v("auto_delivery") == "on",
                goods = goods,
                imageUrls = images,
                carry = carry,
                currency = pub.currencyOf(form),
            )
        }
    }

    /** Deletes one lot (offerSave with deleted=1, as FunPayCardinal does). Irreversible. */
    suspend fun delete(offerId: Long) = withContext(Dispatchers.IO) {
        client.lock.withLock {
            val editUrl = "$BASE/lots/offerEdit?offer=$offerId"
            val (code, _) = client.getPage(editUrl)   // also refreshes the csrf token
            if (code == 404) return@withLock          // already gone
            if (code != 200) throw FunPayException("offerEdit: HTTP $code")
            val body = FormBody.Builder()
                .add("csrf_token", client.csrf.orEmpty())
                .add("offer_id", offerId.toString())
                .add("node_id", "")
                .add("location", "")
                .add("deleted", "1")
                .build()
            val (c2, t2) = client.exec(client.xhr("$BASE/lots/offerSave", editUrl, body))
            if (c2 != 200) throw FunPayException("offerSave: HTTP $c2 ${t2.take(150)}")
            val json = runCatching { JSONObject(t2) }.getOrNull()
            if (json != null && (client.truthy(json.opt("error")) || json.optJSONArray("errors")?.length().let { it != null && it > 0 })) {
                throw FunPayException(t2.take(200))
            }
        }
    }

    /** Downloads the lot's pictures; the ones that cannot be downloaded are skipped. */
    suspend fun images(urls: List<String>): List<LotImage> = withContext(Dispatchers.IO) {
        urls.take(8).mapIndexedNotNull { i, url ->
            runCatching {
                client.lock.withLock {
                    val (code, mime, bytes) = client.fetchBytes(url)
                    if (code != 200 || bytes.isEmpty()) null
                    else LotImage("photo$i." + if (mime.endsWith("png")) "png" else "jpg", mime, bytes)
                }
            }.getOrNull()
        }
    }
}

/** The draft for the twink: the same texts, price and lot parameters, with the chosen goods. */
internal fun LotSource.toDraft(chosenGoods: List<String>, pictures: List<LotImage>): LotDraft {
    val extra = LinkedHashMap(carry)
    val withGoods = autoDelivery && chosenGoods.isNotEmpty()
    if (withGoods) {
        extra["auto_delivery"] = "on"
        extra["secrets"] = chosenGoods.joinToString("\n")
    }
    return LotDraft(
        nodeId = nodeId,
        summary = summary,
        price = price,
        description = description,
        paymentMsg = paymentMsg,
        amount = if (withGoods) chosenGoods.size.toString() else amount,
        active = active,
        images = pictures,
        extra = extra,
    )
}

/**
 * Copies [items] from [source] to every twink. Per lot and twink: skip when the twink already has a lot
 * with the same title in that section, check the twink's form (required fields, currency), then publish.
 * Nothing is published on a twink whose currency differs from the main account's.
 */
suspend fun copyLots(
    source: FunPayClient,
    items: List<CopyItem>,
    targets: List<CopyTarget>,
    onLine: (CopyLine) -> Unit,
) {
    val reader = FunPayLotCopier(source)
    val loaded = HashMap<Long, LotSource>()
    val pictures = HashMap<Long, List<LotImage>>()

    for (t in targets) {
        onLine(CopyLine("→ ${t.name}", null))
        val existing = runCatching { FunPayLotCopier(t.client).myLots() }.getOrDefault(emptyList()).toMutableList()
        val publisher = FunPayPublisher(t.client)
        for (item in items) {
            val name = item.lot.title.ifBlank { "#${item.lot.offerId}" }
            try {
                val src = loaded[item.lot.offerId] ?: reader.load(item.lot.offerId).also { loaded[item.lot.offerId] = it }
                if (existing.any { it.nodeId == src.nodeId && it.title.trim().equals(src.summary, ignoreCase = true) }) {
                    onLine(CopyLine("= $name: уже есть на этом аккаунте", null))
                    continue
                }
                val goods = item.goods ?: src.goods
                if (src.autoDelivery && goods.isEmpty()) {
                    onLine(CopyLine("= $name: не выбрано ни одного товара", null))
                    continue
                }
                val pics = pictures[item.lot.offerId] ?: reader.images(src.imageUrls).also { pictures[item.lot.offerId] = it }
                val draft = src.toDraft(goods, pics)

                val check = publisher.check(draft)
                val cur = check.currency
                if (cur != null && src.currency != null && cur != src.currency) {
                    onLine(CopyLine("✗ $name: валюта аккаунта ($cur) не совпадает с основным (${src.currency}), цена не копируется", false))
                    continue
                }
                if (check.missing.isNotEmpty()) {
                    onLine(CopyLine("✗ $name: заполните поля: " + check.missing.joinToString(", "), false))
                    continue
                }
                val r = publisher.publish(draft)
                val extras = buildList {
                    if (src.imageUrls.isNotEmpty() && pics.size < src.imageUrls.size) add("картинки: ${pics.size} из ${src.imageUrls.size}")
                    if (r.notInForm.isNotEmpty()) add("нет в форме: " + r.notInForm.joinToString(", "))
                }
                onLine(
                    CopyLine(
                        (if (r.published) "✓ " else "✗ ") + name +
                            (if (src.autoDelivery) " · товаров: ${goods.size}" else "") +
                            (if (extras.isEmpty()) "" else " (" + extras.joinToString("; ") + ")"),
                        r.published,
                    ),
                )
                if (r.published) existing += MyLot(0, src.nodeId, "", src.summary, src.price)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnauthorizedException) {
                onLine(CopyLine("✗ ${t.name}: golden_key недействителен", false))
                break
            } catch (e: Exception) {
                onLine(CopyLine("✗ $name: ${e.fpText()}", false))
            }
            delay(1500)
        }
    }
}

/** Deletes [lots] one by one; [onDeleted] is called for every lot that is gone. */
suspend fun deleteLots(
    client: FunPayClient,
    lots: List<MyLot>,
    onLine: (CopyLine) -> Unit,
    onDeleted: (Long) -> Unit,
) {
    val worker = FunPayLotCopier(client)
    for (lot in lots) {
        val name = lot.title.ifBlank { "#${lot.offerId}" }
        try {
            worker.delete(lot.offerId)
            onDeleted(lot.offerId)
            onLine(CopyLine("✓ $name", true))
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnauthorizedException) {
            onLine(CopyLine("✗ golden_key недействителен", false)); break
        } catch (e: Exception) {
            onLine(CopyLine("✗ $name: ${e.fpText()}", false))
        }
        delay(1200)
    }
}
