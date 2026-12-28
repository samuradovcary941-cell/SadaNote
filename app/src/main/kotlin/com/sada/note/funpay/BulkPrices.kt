package com.sada.note.funpay

import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.FormElement

data class PriceChange(val lot: MyLot, val before: BigDecimal, val after: BigDecimal, val currency: String)

internal fun priceNumber(raw: String): BigDecimal? = raw.trim().replace(',', '.').takeIf { it.length <= 32 && it.matches(Regex("[+-]?[0-9]+([.][0-9]+)?")) }?.toBigDecimalOrNull()
internal fun changedPrice(before: BigDecimal, delta: BigDecimal, percent: Boolean): BigDecimal =
    (if (percent) before * (BigDecimal.ONE + delta.movePointLeft(2)) else before + delta)
        .setScale(2, RoundingMode.HALF_UP)

/** Read the existing offer, never create a copy or re-upload its contents. */
class BulkPrices(private val client: FunPayClient) {
    private fun form(lot: MyLot): Element {
        val (code, html) = client.getPage("${FunPayClient.BASE}/lots/offerEdit?offer=${lot.offerId}")
        if (code != 200) throw FunPayException("offerEdit: HTTP $code")
        val doc = Jsoup.parse(html)
        val f = doc.selectFirst("form.form-offer-editor")
            ?: doc.select("form").firstOrNull { it.selectFirst("[name=offer_id]") != null && it.selectFirst("[name=price]") != null }
            ?: throw FunPayException("Не найдена форма лота")
        val fields = FunPayPublisher(client).parseForm(f)
        if (fields["offer_id"]?.value?.toLongOrNull() != lot.offerId ||
            fields["node_id"]?.value?.toLongOrNull() != lot.nodeId)
            throw FunPayException("Идентификатор лота или раздела не совпадает")
        return f
    }
    suspend fun preview(lot: MyLot, delta: BigDecimal, percent: Boolean): PriceChange =
        withContext(Dispatchers.IO) {
            client.lock.withLock {
                val f = form(lot)
                val publisher = FunPayPublisher(client)
                val currency = publisher.currencyOf(f) ?: throw FunPayException("Валюта неизвестна")
                if (!percent && currency != "$") throw FunPayException("Не USD — изменение в долларах запрещено")
                val before = priceNumber(publisher.parseForm(f)["price"]?.value.orEmpty())
                    ?: throw FunPayException("Цена не распознана")
                val after = changedPrice(before, delta, percent)
                if (before.signum() <= 0 || after.signum() <= 0 || after.compareTo(before) == 0)
                    throw FunPayException("Новая цена должна быть положительной и отличаться от старой")
                PriceChange(lot, before, after, currency)
            }
        }
    suspend fun append(lot:MyLot,suffix:String){
        val probe=preview(lot,java.math.BigDecimal("100"),true)
        apply(probe.copy(after=probe.before),suffix)
    }
    suspend fun apply(change: PriceChange,suffix:String?=null) = withContext(Dispatchers.IO) {
        client.lock.withLock {
            val f = form(change.lot)
            val pub = FunPayPublisher(client)
            val fields = pub.parseForm(f)
            val now = priceNumber(fields["price"]?.value.orEmpty())
            if (now == null || now.compareTo(change.before) != 0 || pub.currencyOf(f) != change.currency)
                throw FunPayException("Цена или валюта изменилась — обновите предпросмотр")
            // Preserve the live edit form, including its hidden fields, delivery and images.
            val formData = (f as? FormElement)?.formData()
                ?: throw FunPayException("Не удалось прочитать поля формы")
            val token = client.csrf?.takeIf { it.isNotBlank() } ?: fields["csrf_token"]?.value.orEmpty()
            if (token.isBlank()) throw FunPayException("Нет CSRF-токена")
            if (formData.count { it.key() == "price" } != 1)
                throw FunPayException("Поле цены отсутствует или неоднозначно")
            val desc="fields[desc][ru]"
            val original=formData.singleOrNull{it.key()==desc}?.value()
            if(suffix!=null) require(!suffix.isBlank() && original!=null && !original.endsWith(suffix)){"Описание не найдено или текст уже добавлен"}
            val editUrl = "${FunPayClient.BASE}/lots/offerEdit?offer=${change.lot.offerId}"
            val body = FormBody.Builder().apply {
                for (field in formData) {
                    if (field.key() !in setOf("price", "csrf_token")) add(field.key(), if(suffix!=null && field.key()==desc) field.value()+"\n"+suffix else field.value())
                }
                add("price", change.after.toPlainString())
                add("csrf_token", token)
            }.build()
            val (code, response) = client.exec(client.xhr("${FunPayClient.BASE}/lots/offerSave", editUrl, body))
            if (code != 200) throw FunPayException("offerSave: HTTP $code")
            val result = runCatching { JSONObject(response) }.getOrNull()
                ?: throw FunPayException("Неожиданный ответ; проверьте цену вручную")
            if (client.truthy(result.opt("error")) || (result.optJSONArray("errors")?.length() ?: 0) > 0)
                throw FunPayException("FunPay отклонил изменение цены")
            val verified=form(change.lot)
            if(suffix!=null) check(verified.selectFirst("[name='fields[desc][ru]']")?.`val`()?.trim()?.endsWith(suffix)==true){"Проверьте описание"}
            val saved = priceNumber(pub.parseForm(verified)["price"]?.value.orEmpty())
            if (saved == null || saved.compareTo(change.after) != 0)
                throw FunPayException("Новая цена не подтверждена; проверьте лот")
            Unit
        }
    }
}
