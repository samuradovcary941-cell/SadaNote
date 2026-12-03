package com.sada.note.funpay

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

/*
 * "Bonus guides": one lot per guide from the bundled catalog (assets/bonus_guides.json, taken from the
 * "500 товаров на фанпей" PDF). The guide link goes into the after-payment message; the texts carry the
 * "[🎁БОНУС ЗА ОТЗЫВ🎁]" mark. Publishing reuses the checked FunPayPublisher.
 */

data class Guide(val n: Int, val title: String, val links: List<String>) {
    /** Game name (only when the title starts with a Latin name) and the 2–3 word benefit. */
    val game: String get() = split().first
    val benefit: String get() = split().second

    private fun split(): Pair<String, String> {
        var s = title
        s = s.replace(Regex("(?i)авто\\s*выдача|автоподача|дешев\\w+ цена|с вас отзыв|vip"), " ")
        s = s.replace(Regex("[^\\p{L}\\p{N}\\s:'’.+/&-]"), " ").replace(Regex("\\s+"), " ").trim(' ', '-', ':')
        val m = Regex("^([A-Za-z0-9'’.:-]+(?:\\s+[A-Za-z0-9'’.:-]+)*)\\s+(\\P{ASCII}.*)$").find(s)
        return if (m != null) {
            m.groupValues[1].trim() to m.groupValues[2].split(' ').take(3).joinToString(" ").lowercase()
        } else "" to s.split(' ').take(6).joinToString(" ")
    }
}

object GuideCatalog {
    fun load(ctx: Context): List<Guide> = runCatching {
        val arr = JSONArray(ctx.assets.open("bonus_guides.json").bufferedReader().use { it.readText() })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val l = o.getJSONArray("l")
            Guide(o.getInt("n"), o.getString("t"), List(l.length()) { l.getString(it) })
        }
    }.getOrDefault(emptyList())
}

private const val BONUS_RU = "[🎁БОНУС ЗА ОТЗЫВ🎁]"
private const val BONUS_EN = "[🎁BONUS FOR A REVIEW🎁]"
private const val MAX_SUMMARY = 100

private fun shortTitle(game: String, benefit: String, bonus: String): String {
    var b = benefit.split(' ').filter { it.isNotEmpty() }
    fun build(words: List<String>) =
        "🚀🔥💬" + (if (game.isNotEmpty()) "$game💬" else "") + words.joinToString(" ") + "🔴" + bonus
    var s = build(b)
    while (s.length > MAX_SUMMARY && b.size > 1) { b = b.dropLast(1); s = build(b) }
    if (s.length > MAX_SUMMARY) s = "🚀🔥💬" + game.take(MAX_SUMMARY - 20) + "🔴" + bonus
    return s
}

fun Guide.summaryRu() = shortTitle(game, benefit, BONUS_RU)

/** English title only when the game name is Latin (the benefit is Russian and is not translated). */
fun Guide.summaryEn(): String? = if (game.isNotEmpty()) shortTitle(game, "Guide & tips", BONUS_EN) else null

val DESC_RU = """🚀🔥🎮 ЦИФРОВЫЕ ТОВАРЫ И УСЛУГИ: СТИЛЬ И БЕЗОПАСНОСТЬ 💰🛒🛡️✨[🎁БОНУС ЗА ОТЗЫВ🎁]
✨ ПОЧЕМУ ВЫБИРАЮТ ЭТО ПРЕДЛОЖЕНИЕ:
📩 МГНОВЕННАЯ ДОСТАВКА — доступ или старт работы сразу после оплаты
🎯 ТОЛЬКО ПОЛЕЗНОЕ — аккуратное исполнение и актуальные решения
🤝 ПОДДЕРЖКА — помогу разобраться и отвечу на вопросы
🗺️ ЧТО ВХОДИТ:
🚀 Основы и совместимость — корректная работа и быстрый старт
🧩 Стиль и детали — проработанный дизайн и внимание к мелочам
💰 Выгода — честная цена и экономия времени
🛡️ Безопасность — надёжная передача и защита аккаунта
✅ Чек-лист — быстрая памятка перед использованием
[🎁БОНУС ЗА ОТЗЫВ🎁]
Понравилось? Оставьте честный отзыв к заказу и напишите в чат «Готово» — сразу отправлю полезный бонусный чек-лист! ⚡🔥
🛒 Оформляйте заказ с уверенностью, экономьте время и получайте отличный результат! 🎮💎⚡🛡️✨"""

// The product link is deliberately NOT part of the public description.
val DESC_EN = """🚀🔥🎮 DIGITAL GOODS & SERVICES: STYLE AND SAFETY 💰🛒🛡️✨[🎁BONUS FOR A REVIEW🎁]
✨ WHY BUYERS CHOOSE THIS OFFER:
📩 INSTANT DELIVERY — access or start right after payment
🎯 ONLY WHAT'S USEFUL — neat execution and up-to-date solutions
🤝 SUPPORT — I'll help you figure it out and answer questions
🗺️ WHAT'S INCLUDED:
🚀 Basics and compatibility — correct operation and a quick start
🧩 Style and details — thoughtful design and attention to detail
💰 Value — fair price and time saved
🛡️ Safety — secure delivery and account protection
✅ Checklist — a quick reminder before use
[🎁BONUS FOR A REVIEW🎁]
Liked it? Leave an honest review on your order and message me "Done" in chat — I'll send you a helpful bonus checklist right away! ⚡🔥
🛒 Order with confidence, save time and get a great result! 🎮💎⚡🛡️✨"""

fun Guide.paymentRu(): String = """📥 Ваш товар готов — откройте или скачайте его по ссылке:
${links.joinToString("\n")}
(Если ссылка не открывается напрямую в приложении, просто скопируйте и вставьте её в любой браузер).
🎁 Получите бонус за отзыв:
Когда ознакомитесь с материалом, оставьте честный отзыв к заказу и напишите мне в чат «Готово» — я сразу отправлю вам полезный бонусный чек-лист! ⚡🔥
Спасибо за покупку! Если появятся вопросы, пишите в чат — всегда помогу 🤝"""

fun Guide.paymentEn(): String = """📥 Your product is ready — open or download it via the link:
${links.joinToString("\n")}
(If the link doesn't open directly in the app, just copy and paste it into any browser).
🎁 Claim your bonus for a review:
Once you check out the material, leave an honest review on your order and message me "Done" in chat — I’ll send you a helpful bonus checklist right away! ⚡🔥
Thank you for your purchase! If you have any questions, message me in chat — I'm always happy to help 🤝"""

fun Guide.toDraft(nodeId: Long, price: String): LotDraft {
    val extra = LinkedHashMap<String, String>()
    // English texts are filled in only when the section form has English fields (reported otherwise).
    summaryEn()?.let { extra["fields[summary][en]"] = it }
    extra["fields[desc][en]"] = DESC_EN
    extra["fields[payment_msg][en]"] = paymentEn()
    return LotDraft(
        nodeId = nodeId,
        summary = summaryRu(),
        price = price,
        description = DESC_RU,
        paymentMsg = paymentRu(),
        amount = "999",
        active = true,
        extra = extra,
    )
}

/** Creates one lot per guide in [nodeId]; lots whose title already exists in the section are skipped. */
suspend fun publishGuides(
    client: FunPayClient,
    nodeId: Long,
    guides: List<Guide>,
    price: String,
    onLine: (CopyLine) -> Unit,
) {
    val existing = runCatching { FunPayLotCopier(client).myLots() }.getOrDefault(emptyList())
        .filter { it.nodeId == nodeId }.map { it.title.trim() }.toMutableSet()
    val publisher = FunPayPublisher(client)
    var currencyShown = false
    for (g in guides) {
        val name = "#${g.n} ${g.game.ifEmpty { g.benefit }}".take(48)
        try {
            val draft = g.toDraft(nodeId, price)
            if (draft.summary.trim() in existing) {
                onLine(CopyLine("= $name: уже есть", null)); continue
            }
            val check = publisher.check(draft)
            if (!currencyShown) {
                currencyShown = true
                onLine(CopyLine("Цена $price, валюта аккаунта: ${check.currency ?: "?"}", null))
            }
            if (check.missing.isNotEmpty()) {
                onLine(CopyLine("✗ $name: заполните поля: " + check.missing.joinToString(", "), false)); continue
            }
            val r = publisher.publish(draft)
            if (r.published) existing += draft.summary.trim()
            val extras = r.notInForm.filter { !it.contains("[en]") }
            onLine(CopyLine((if (r.published) "✓ " else "✗ ") + name + (if (extras.isEmpty()) "" else " (нет в форме: " + extras.joinToString(", ") + ")"), r.published))
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnauthorizedException) {
            onLine(CopyLine("✗ golden_key недействителен", false)); break
        } catch (e: Exception) {
            onLine(CopyLine("✗ $name: ${e.fpText()}", false))
        }
        delay(1500)
    }
}
