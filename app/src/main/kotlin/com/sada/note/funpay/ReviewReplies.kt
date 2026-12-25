package com.sada.note.funpay

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import org.json.JSONObject
import org.jsoup.Jsoup

/** Based on public FunPayAPI parsers; must be validated against a real seller account before release. */
internal class ReviewReplies(private val ctx: Context, private val profileId: String,
                             private val client: FunPayClient) {
    companion object {
        const val DEFAULT = "Спасибо за положительный отзыв и за покупку! Буду рад видеть вас снова."
        private fun prefs(ctx: Context) = ctx.getSharedPreferences("review_replies", Context.MODE_PRIVATE)
        fun enabled(ctx: Context, id: String) = prefs(ctx).getBoolean("enabled_$id", false)
        fun text(ctx: Context, id: String) = prefs(ctx).getString("text_$id", DEFAULT).orEmpty()
        fun save(ctx: Context, id: String, on: Boolean, text: String) {
            prefs(ctx).edit().putBoolean("enabled_$id", on).putString("text_$id", text.trim()).apply()
        }
    }
    suspend fun scan(): Int = withContext(Dispatchers.IO) {
        if (!enabled(ctx, profileId)) return@withContext 0
        val ids = client.lock.withLock {
            val (code, html) = client.getPage("${FunPayClient.BASE}/orders/trade")
            if (code != 200) throw FunPayException("Продажи: HTTP $code")
            val doc = Jsoup.parse(html)
            if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
            val orderPath = Regex("""(?:https://funpay[.]com)?/orders/([A-Za-z0-9]+)/?""")
            doc.select("a.tc-item[href]").mapNotNull { a ->
                orderPath.matchEntire(a.attr("href").substringBefore('?'))?.groupValues?.get(1)
            }.distinct().take(10)
        }
        var count = 0
        for (id in ids) {
            if (!enabled(ctx, profileId)) break
            if (reply(id)) count++
            delay(800)
        }
        count
    }
    private suspend fun reply(id: String): Boolean = client.lock.withLock {
        val p = prefs(ctx)
        val attempt = "attempt_${profileId}_$id"
        if (p.getBoolean(attempt, false)) return@withLock false
        val url = "${FunPayClient.BASE}/orders/$id/"
        val (code, html) = client.getPage(url)
        if (code != 200) return@withLock false
        val doc = Jsoup.parse(html)
        if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
        val nav = doc.selectFirst("ul.nav.navbar-nav.navbar-right.logged li.active a")
        if (nav?.text()?.trim() !in setOf("Продажи", "Sales", "Продажі")) return@withLock false
        val review = doc.selectFirst("div.order-review") ?: return@withLock false
        if (review.selectFirst(".review-item-answer.review-compiled-reply") != null ||
            review.selectFirst(".text-warning") != null) return@withLock false
        if (review.selectFirst(".review-item-text") == null) return@withLock false
        val starsClass = review.selectFirst("div.rating div")?.classNames().orEmpty()
        val stars = starsClass.mapNotNull { Regex("rating([1-5])").matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }.singleOrNull()
        if (stars != 4 && stars != 5) return@withLock false
        val message = text(ctx, profileId)
        val token = client.csrf.orEmpty()
        if (message.isBlank() || token.isBlank() || client.userId <= 0L || !enabled(ctx, profileId)) return@withLock false
        // Never retry a possibly successful write without user review.
        if (!p.edit().putBoolean(attempt, true).commit()) return@withLock false
        val body = FormBody.Builder().add("authorId", client.userId.toString()).add("text", message)
            .add("rating", "").add("csrf_token", token).add("orderId", id).build()
        val (status, result) = client.exec(client.xhr("${FunPayClient.BASE}/orders/review", url, body))
        if (status != 200) throw FunPayException("Ответ на отзыв #$id: HTTP $status; проверьте вручную")
        val response = runCatching { JSONObject(result) }.getOrNull()
            ?: throw FunPayException("Ответ на отзыв #$id: не подтверждён")
        val reply = Jsoup.parse(response.optString("content")).selectFirst(".review-item-answer.review-compiled-reply")
        if (reply == null || !reply.text().contains(message.trim())) throw FunPayException("Ответ на отзыв #$id: не подтверждён")
        true
    }
}
