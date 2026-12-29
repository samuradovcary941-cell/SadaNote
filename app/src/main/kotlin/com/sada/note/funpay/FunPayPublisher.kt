package com.sada.note.funpay

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/*
 * Имена полей формы и ответы offerSave / addOfferImage сверены с FunPayCardinal, но на живом
 * аккаунте не проверялись, поэтому приложение всегда сначала вызывает check().
 */

// ---------- Модели ----------

/** Картинка лота (байты + имя + mime). */
class LotImage(val name: String, val mime: String, val bytes: ByteArray) {
    companion object {
        fun fromUri(ctx: Context, uri: Uri): LotImage {
            val cr = ctx.contentResolver
            val mime = cr.getType(uri) ?: "image/jpeg"
            val ext = if (mime.endsWith("png")) "png" else "jpg"
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                ?: throw FunPayException("Не удалось открыть изображение")
            return LotImage("photo.$ext", mime, bytes)
        }
    }
}

data class LotDraft(
    val nodeId: Long,                       // id раздела (то же, что Section.nodeId)
    val summary: String,                    // краткое описание (заголовок)
    val price: String,                      // "199" или "199,50"
    val description: String = "",           // подробное описание
    val paymentMsg: String = "",            // сообщение покупателю после оплаты
    val amount: String = "",                // количество (если раздел его требует)
    val active: Boolean = true,
    val images: List<LotImage> = emptyList(),
    /** Любые другие поля формы по их name, напр. "fields[method]" to "2". Перекрывают остальное. */
    val extra: Map<String, String> = emptyMap()
)

data class FormField(
    val name: String,
    val label: String,
    val type: String,                       // text / textarea / select / checkbox / radio / hidden / number ...
    val required: Boolean,
    val value: String,                      // значение по умолчанию из формы
    val options: List<Pair<String, String>> = emptyList()   // для select/radio: (value, текст)
)

data class PublishReport(
    val dryRun: Boolean,
    val fields: List<FormField>,            // все поля, найденные в форме раздела
    val payload: Map<String, String>,       // что будет / было отправлено (без csrf_token)
    val missing: List<String>,              // обязательные поля без значения → публикация не выполнялась
    val notInForm: List<String>,            // наши ключи, которых нет в форме раздела (скорее всего, неверные имена)
    val imagesUploaded: Int,
    val published: Boolean,
    val resultUrl: String? = null,
    /** Currency sign next to the price field of the form ("₽", "$", "€"), null if not found. */
    val currency: String? = null
)

// ---------- Публикатор ----------

class FunPayPublisher(private val client: FunPayClient) {

    companion object {
        private const val BASE = FunPayClient.BASE
        private const val MAX_IMAGES = 10                         // ПРОВЕРИТЬ лимит FunPay
        // Имена совпадают с FunPayCardinal (types.LotFields).
        private const val F_SUMMARY = "fields[summary][ru]"
        private const val F_DESC = "fields[desc][ru]"
        private const val F_PAYMENT = "fields[payment_msg][ru]"
        private const val F_IMAGES = "fields[images]"
        private val SKIP_TYPES = setOf("submit", "button", "file", "image", "reset")
    }

    /** Режим «проверить поля»: читает форму раздела, ничего не загружает и не сохраняет. */
    suspend fun check(draft: LotDraft): PublishReport = run(draft, dryRun = true)

    /** Загружает картинки и сохраняет лот. Если есть незаполненные обязательные поля — не сохраняет (см. missing). */
    suspend fun publish(draft: LotDraft): PublishReport = run(draft, dryRun = false)

    private suspend fun run(d: LotDraft, dryRun: Boolean): PublishReport = withContext(Dispatchers.IO) {
        val summary = d.summary.trim()
        if (summary.isEmpty()) throw FunPayException("Пустое краткое описание")
        val price = d.price.trim().replace(',', '.')
        if ((price.toDoubleOrNull() ?: 0.0) <= 0.0) throw FunPayException("Некорректная цена: «${d.price}»")
        if (d.images.size > MAX_IMAGES) throw FunPayException("Максимум $MAX_IMAGES изображений")

        client.lock.withLock {
            // 1. Форма раздела
            val editUrl = "$BASE/lots/offerEdit?node=${d.nodeId}"
            val (code, html) = client.getPage(editUrl)
            if (code == 404) throw FunPayException("Раздел ${d.nodeId} не найден")
            if (code != 200) throw FunPayException("offerEdit: HTTP $code")
            val doc = Jsoup.parse(html)
            val form = doc.selectFirst("form.form-offer-editor")
                ?: doc.select("form").firstOrNull { it.selectFirst("[name=node_id]") != null }
            if (form == null) {
                if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
                throw FunPayException("Форма лота не найдена — раздел недоступен для создания лотов")
            }
            val fields = parseForm(form)
            val currency = currencyOf(form)

            // 2. Значения по умолчанию из формы + наши данные поверх
            val payload = LinkedHashMap<String, String>()
            for (f in fields.values) {
                if ((f.type == "checkbox" || f.type == "radio") && f.value.isBlank()) continue
                payload[f.name] = f.value
            }
            val touched = mutableListOf<String>()
            fun put(k: String, v: String) { payload[k] = v; touched += k }

            payload["node_id"] = d.nodeId.toString()
            put(F_SUMMARY, summary)
            put("price", price)
            if (d.description.isNotBlank()) put(F_DESC, d.description.trim())
            if (d.paymentMsg.isNotBlank()) put(F_PAYMENT, d.paymentMsg.trim())
            if (d.amount.isNotBlank()) put("amount", d.amount.trim())
            touched += "active"
            if (d.active) payload["active"] = "on" else payload.remove("active")
            d.extra.forEach { (k, v) -> put(k, v) }

            // 3. Проверка
            val missing = fields.values
                .filter { it.required && payload[it.name].isNullOrBlank() }
                .map { it.label.ifBlank { it.name } }
            val notInForm = touched.distinct().filter { it !in fields }
            val shown = LinkedHashMap(payload).apply { remove("csrf_token") }

            if (dryRun || missing.isNotEmpty()) {
                return@withLock PublishReport(dryRun, fields.values.toList(), shown, missing, notInForm, 0, false, currency = currency)
            }

            // 4. Картинки → fields[images] = "id1,id2"
            if (d.images.isNotEmpty()) {
                val ids = d.images.map { uploadImage(it, editUrl) }
                payload[F_IMAGES] = ids.joinToString(",")
                shown[F_IMAGES] = payload.getValue(F_IMAGES)
            }

            // 5. offerSave
            payload["csrf_token"] = client.csrf?.takeIf { it.isNotBlank() } ?: payload["csrf_token"].orEmpty()
            val body = FormBody.Builder().apply { payload.forEach { (k, v) -> add(k, v) } }.build()
            val (c2, t2) = client.exec(client.xhr("$BASE/lots/offerSave", editUrl, body))
            if (c2 != 200) throw FunPayException("offerSave: HTTP $c2 ${t2.take(150)}")
            val json = runCatching { JSONObject(t2) }.getOrNull()
                ?: throw FunPayException("offerSave: неожиданный ответ ${t2.take(150)}")
            val problems = describeProblems(json)
            if (client.truthy(json.opt("error")) || json.optJSONArray("errors")?.length().let { it != null && it > 0 }) {
                throw FunPayException(problems.ifBlank { t2.take(200) })
            }

            // Only an explicit returned offer ID proves which new lot was created.
            val createdId = json.optLong("offer_id").takeIf { it > 0 }
                ?: offerIdFromUrl(json.optString("url"))
            if (createdId != null && (payload["offer_id"].isNullOrBlank() || payload["offer_id"] == "0"))
                client.lotTimeline?.recordLot(createdId, com.sada.note.data.today())

            PublishReport(
                dryRun = false, fields = fields.values.toList(), payload = shown,
                missing = emptyList(), notInForm = notInForm,
                imagesUploaded = d.images.size, published = true,
                resultUrl = json.optString("url").takeIf { it.isNotBlank() && it != "null" },
                currency = currency
            )
        }
    }

    // ---------- Разбор формы ----------

    internal fun parseForm(form: Element): LinkedHashMap<String, FormField> {
        val out = LinkedHashMap<String, FormField>()
        val labels = form.select("label")
        for (el in form.select("input[name], textarea[name], select[name]")) {
            val name = el.attr("name")
            val tag = el.tagName()
            val type = if (tag == "input") el.attr("type").lowercase().ifBlank { "text" } else tag
            if (type in SKIP_TYPES) continue

            val id = el.id()
            val labelEl = (if (id.isNotBlank()) labels.firstOrNull { it.attr("for") == id } else null)
                ?: el.parents().firstOrNull { it.hasClass("form-group") }?.selectFirst("label")
            val rawLabel = labelEl?.text()?.trim().orEmpty()
            val label = rawLabel.trimEnd('*', ' ')
            // ПРОВЕРИТЬ: как FunPay помечает обязательные поля (атрибут required или «*» в подписи)
            val required = type != "hidden" && (el.hasAttr("required") || rawLabel.endsWith("*"))

            var value = ""
            var options = emptyList<Pair<String, String>>()
            when {
                tag == "select" -> {
                    options = el.select("option").map { it.attr("value") to it.text().trim() }
                    value = (el.selectFirst("option[selected]") ?: el.selectFirst("option"))
                        ?.attr("value").orEmpty()
                }
                tag == "textarea" -> value = el.wholeText()
                type == "checkbox" -> value = if (el.hasAttr("checked")) "on" else ""
                type == "radio" -> {
                    val prev = out[name]
                    val opts = (prev?.options ?: emptyList()) + (el.attr("value") to el.attr("value"))
                    val checked = if (el.hasAttr("checked")) el.attr("value") else prev?.value.orEmpty()
                    out[name] = FormField(name, prev?.label ?: label, type, prev?.required ?: required, checked, opts)
                    continue
                }
                else -> value = el.attr("value")
            }
            out[name] = FormField(name, label, type, required, value, options)
        }
        return out
    }

    /** The seller's currency: the sign FunPay shows next to the price input. */
    internal fun currencyOf(form: Element): String? {
        val price = form.selectFirst("[name=price]") ?: return null
        val group = price.parents().firstOrNull { it.hasClass("input-group") || it.hasClass("form-group") }
        val text = group?.select(".input-group-addon, .input-group-text, label")?.joinToString(" ") { it.text() }.orEmpty()
        return Regex("""[₽$€]""").find(text)?.value
            ?: Regex("""\b(RUB|USD|EUR)\b""").find(text)?.value?.let { mapOf("RUB" to "₽", "USD" to "$", "EUR" to "€")[it] }
    }

    // ---------- Картинки ----------

    /** POST /file/addOfferImage (multipart: file + file_id=0) → fileId. Совпадает с FunPayCardinal. */
    private fun uploadImage(img: LotImage, referer: String): String {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", img.name, img.bytes.toRequestBody(img.mime.toMediaType()))
            .addFormDataPart("file_id", "0")
            .build()
        val req = client.base("$BASE/file/addOfferImage")
            .header("Accept", "*/*")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", BASE)
            .header("Referer", referer)
            .post(body).build()
        val (code, text) = client.exec(req)
        if (code != 200) throw FunPayException("Загрузка картинки: HTTP $code ${text.take(150)}")
        val json = runCatching { JSONObject(text) }.getOrNull()
            ?: throw FunPayException("Загрузка картинки: неожиданный ответ ${text.take(150)}")
        if (client.truthy(json.opt("error"))) {
            throw FunPayException("Загрузка картинки: " + describeProblems(json).ifBlank { text.take(150) })
        }
        return json.opt("fileId")?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            ?: throw FunPayException("Загрузка картинки: в ответе нет fileId (${text.take(150)})")
    }

    // ---------- Утилиты ----------

    private fun describeProblems(json: JSONObject): String {
        val parts = mutableListOf<String>()
        json.optString("msg").takeIf { it.isNotBlank() && it != "null" }?.let { parts += it }
        (json.opt("error") as? String)?.takeIf { it.length > 1 }?.let { parts += it }
        json.optJSONArray("errors")?.let { arr ->
            for (i in 0 until arr.length()) parts += arr.get(i).toString()
        }
        return parts.joinToString("; ").take(300)
    }
}
