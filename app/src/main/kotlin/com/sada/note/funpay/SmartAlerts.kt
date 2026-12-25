package com.sada.note.funpay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit
import java.security.MessageDigest

internal enum class SmartAlertKind(val title: String, val channel: String, val importance: Int) {
    WaitingReply("Покупатель ждёт ответа", "fp_waiting", NotificationManager.IMPORTANCE_DEFAULT),
    Orders("Заказы и возвраты", "fp_smart_orders", NotificationManager.IMPORTANCE_HIGH),
    Reviews("Новые отзывы", "fp_smart_reviews", NotificationManager.IMPORTANCE_DEFAULT),
    Stock("Мало товара", "fp_smart_stock", NotificationManager.IMPORTANCE_DEFAULT),
    Prices("Изменения цен", "fp_smart_prices", NotificationManager.IMPORTANCE_DEFAULT),
    Automation("Автоматизация", "fp_smart_automation", NotificationManager.IMPORTANCE_DEFAULT),
}

internal object SmartAlertSettings {
    fun prefs(ctx: Context) = ctx.getSharedPreferences("fp_smart_alerts", Context.MODE_PRIVATE)
    fun enabled(ctx: Context, profile: String, kind: SmartAlertKind) =
        prefs(ctx).getBoolean("on_${profile}_${kind.name}", true)
    fun set(ctx: Context, profile: String, kind: SmartAlertKind, on: Boolean) {
        val p = prefs(ctx)
        val edit = p.edit().putBoolean("on_${profile}_${kind.name}", on)
        if (on && kind == SmartAlertKind.Reviews) edit.remove("seen_${profile}_reviews_ready")
        edit.apply()
    }
    fun lowStock(ctx: Context, profile: String) = prefs(ctx).getInt("stock_$profile", 2).coerceAtLeast(0)
    fun setLowStock(ctx: Context, profile: String, threshold: Int) {
        prefs(ctx).edit().putInt("stock_$profile", threshold.coerceIn(0, 9999)).apply()
    }
    fun competitor(ctx: Context, profile: String) = prefs(ctx).getString("competitor_$profile", "").orEmpty()
    fun setCompetitor(ctx: Context, profile: String, url: String) {
        prefs(ctx).edit().putString("competitor_$profile", url).apply()
    }
}

/** Local persisted baselines prevent a burst of old notifications when the service starts. */
internal class SmartAlerts(private val ctx: Context, private val profile: FpProfile) {
    private val prefs = SmartAlertSettings.prefs(ctx)
    private val prefix = "seen_${profile.id}_"
    private fun hash(raw: String) = MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8)).take(12).joinToString("") { "%02x".format(it) }

    fun on(kind: SmartAlertKind) = SmartAlertSettings.enabled(ctx, profile.id, kind)

    /** Save a state transition first. A first scan is silent; callers choose whether a brand-new item is news. */
    private fun observe(group: String, id: String, state: String): Pair<String?, Boolean> {
        val key = "$prefix${group}_${hash(id)}"
        val old = prefs.getString(key, null)
        if (old != state) prefs.edit().putString(key, state).apply()
        return old to (prefs.getBoolean("$prefix${group}_ready", false) && old != state)
    }
    private fun finish(group: String) = prefs.edit().putBoolean("$prefix${group}_ready", true).apply()

    fun publish(kind: SmartAlertKind, id: String, title: String, body: String) {
        if (!on(kind) || !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return
        val manager = ctx.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(kind.channel, kind.title, kind.importance))
        val intent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return
        val pending = PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val account = profile.name.ifBlank { "FunPay" }
        val notification = NotificationCompat.Builder(ctx, kind.channel)
            .setSmallIcon(com.sada.note.R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("$account · $body")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$account · $body"))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        // Stable tag replaces an identical event rather than growing the notification tray.
        runCatching { manager.notify("fp_${profile.id}_${kind.name}_${hash(id)}", 1, notification) }
    }

    fun sales(history: LotHistory) {
        for (sale in history.sales) {
            val (old, changed) = observe("orders", sale.orderId, if (sale.refunded) "refund" else "sale")
            if (changed) {
                if (!sale.refunded && old == null) publish(SmartAlertKind.Orders, sale.orderId, "Новый заказ",
                    "#${sale.orderId} · ${sale.title.take(160)}")
                else if (sale.refunded && old == "sale") publish(SmartAlertKind.Orders, sale.orderId, "Возврат заказа",
                    "#${sale.orderId} · ${sale.title.take(160)}")
            }
        }
        finish("orders")
    }

    fun lots(lots: List<MyLot>) {
        val threshold = SmartAlertSettings.lowStock(ctx, profile.id)
        for (lot in lots.distinctBy { it.offerId }) {
            lot.stock?.let { quantity ->
                val state = when { quantity == 0 -> "out"; quantity <= threshold -> "low"; else -> "ok" }
                val (old, changed) = observe("stock", lot.offerId.toString(), state)
                if (changed && state != "ok" && old != null && (old == "ok" || state == "out")) publish(SmartAlertKind.Stock, lot.offerId.toString(),
                    if (quantity == 0) "Товар закончился" else "Мало товара", "${lot.title.take(160)} · осталось $quantity")
            }
            if (lot.price.isNotBlank()) {
                val (previous, changed) = observe("prices", lot.offerId.toString(), lot.price.trim())
                // Initial prices (including new offers) are not price changes.
                if (changed && previous != null) publish(SmartAlertKind.Prices,
                    lot.offerId.toString(), "Цена лота изменилась", "${lot.title.take(140)} · $previous → ${lot.price.trim()}")
            }
        }
        finish("stock"); finish("prices")
    }

    /** Track one explicitly chosen public competitor offer. No FunPay session cookie is sent. */
    suspend fun competitor(): String = withContext(Dispatchers.IO) {
        val url = SmartAlertSettings.competitor(ctx, profile.id)
        if (url.isBlank() || !on(SmartAlertKind.Prices)) return@withContext ""
        val safe = competitorUrl(url) ?: return@withContext "Ссылка конкурента неверна"
        val http = OkHttpClient.Builder().followRedirects(false).callTimeout(20, TimeUnit.SECONDS).build()
        val body = http.newCall(Request.Builder().url(safe).get().build()).execute().use { res ->
            if (!res.isSuccessful) return@withContext "Цена конкурента недоступна: HTTP ${res.code}"
            res.body?.string().orEmpty()
        }
        val doc = Jsoup.parse(body)
        // Do not guess a price from an arbitrary number elsewhere on the page.
        val meta = doc.select("meta[itemprop=price][content]").singleOrNull()?.attr("content")
        val currency = doc.select("meta[itemprop=priceCurrency][content]").singleOrNull()?.attr("content")
        val listPrice = doc.select(".tc-price").singleOrNull()?.text()?.trim()
        val price = if (!meta.isNullOrBlank() && !currency.isNullOrBlank()) "$meta $currency"
            else listPrice?.takeIf { it.any(Char::isDigit) }.orEmpty()
        if (price.isBlank()) return@withContext "Цена конкурента не распознана"
        val (old, changed) = observe("competitor", safe, price)
        if (changed && old != null) publish(SmartAlertKind.Prices, safe, "Изменение цены конкурента", "$old → $price")
        finish("competitor")
        "Конкурент: $price"
    }

    /** Scan recent seller orders for new or changed review content, even if auto-replies are off. */
    suspend fun reviews(client: FunPayClient, history: LotHistory) = withContext(Dispatchers.IO) {
        if (!on(SmartAlertKind.Reviews)) return@withContext
        var checked = 0
        for (sale in history.sales.filterNot { it.refunded }.take(10)) {
            val review = client.lock.withLock {
                val (code, html) = client.getPage("${FunPayClient.BASE}/orders/${sale.orderId}/")
                if (code != 200) return@withLock null
                val doc = Jsoup.parse(html, FunPayClient.BASE)
                if (doc.selectFirst(".user-link-name") == null) throw UnauthorizedException()
                val nav = doc.selectFirst("ul.nav.navbar-nav.navbar-right.logged li.active a")
                if (nav?.text()?.trim() !in setOf("Продажи", "Sales", "Продажі")) return@withLock null
                val block = doc.selectFirst(".order-review") ?: return@withLock null
                val stars = block.selectFirst("div.rating div")?.classNames().orEmpty()
                    .mapNotNull { Regex("rating([1-5])").matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }
                    .singleOrNull()
                val text = block.selectFirst(".review-item-text")?.text().orEmpty()
                (stars ?: 0) to text
            } ?: continue
            checked++
            val state = if (review.first == 0) "none" else "${review.first}:${hash(review.second)}"
            val (_, changed) = observe("reviews", sale.orderId, state)
            if (changed && review.first > 0) publish(SmartAlertKind.Reviews, sale.orderId,
                "Новый или обновлённый отзыв · ${review.first}★", "Заказ #${sale.orderId} · ${sale.title.take(140)}")
            delay(250)
        }
        if (checked > 0 || history.sales.isEmpty()) finish("reviews")
    }
}

/** Accept only a public FunPay offer URL. Never accept arbitrary hosts, edit forms or embedded credentials. */
internal fun competitorUrl(raw: String): String? {
    val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
    if (uri.scheme != "https" || !uri.host.equals("funpay.com", ignoreCase = true) ||
        uri.userInfo != null || uri.port != -1 || uri.path?.trimEnd('/') != "/lots/offer") return null
    val id = offerIdFromUrl(raw.trim()) ?: return null
    return "${FunPayClient.BASE}/lots/offer?id=$id"
}
