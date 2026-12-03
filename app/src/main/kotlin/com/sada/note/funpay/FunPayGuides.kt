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

// ---------- Where a guide goes ----------

private val GAME_ALIASES = listOf(
    listOf("pubg", "пабг", "пубг") to "pubg",
    listOf("counter strike", "counter-strike", "cs:go", "csgo", "cs 2", "кс го", "кс2", "кс 2") to "counter-strike",
    listOf("dota", "дота") to "dota",
    listOf("roblox", "роблокс") to "roblox",
    listOf("rust", "раст") to "rust",
    listOf("fortnite", "фортнайт") to "fortnite",
    listOf("brawl stars", "бравл") to "brawl stars",
    listOf("clash of clans", "клеш оф кленс", "клэш оф кланс") to "clash of clans",
    listOf("clash royale", "клеш рояль") to "clash royale",
    listOf("standoff", "стандофф") to "standoff",
    listOf("black russia", "блек раша", "блэк раша") to "black russia",
    listOf("albion", "альбион") to "albion",
    listOf("tarkov", "таркоф") to "tarkov",
    listOf("genshin", "геншин") to "genshin",
    listOf("valorant", "валорант") to "valorant",
    listOf("apex", "апекс") to "apex",
    listOf("warzone", "варзон") to "warzone",
    listOf("call of duty", "колл оф дьюти", "калл оф дьюти") to "call of duty",
    listOf("dayz", "дейз") to "dayz",
    listOf("eve online") to "eve",
    listOf("minecraft", "майнкрафт") to "minecraft",
    listOf("gta", "гта") to "gta",
    listOf("among us", "амонг") to "among us",
    listOf("world of tanks", "wot") to "world of tanks",
    listOf("world of warcraft", "wow") to "world of warcraft",
    listOf("overwatch") to "overwatch",
    listOf("diablo") to "diablo",
    listOf("new world") to "new world",
    listOf("path of exile", "poe") to "path of exile",
    listOf("arma") to "arma",
    listOf("archeage", "архейдж") to "archeage",
    listOf("lost ark", "лост арк") to "lost ark",
    listOf("sea of thieves") to "sea of thieves",
    listOf("stalker", "сталкер", "сталкрафт") to "stalker",
    listOf("assassin") to "assassin",
)

private val GUIDE_SECTION = Regex("(?i)обучен|гайд|guide|coaching|tutorial")
private val OTHER_SECTION = Regex("(?i)проч|other|услуг|service")

/** Game keys of a guide: known games found in the title plus its Latin game name. */
private fun Guide.gameKeys(): List<String> {
    val low = title.lowercase()
    // Match at a word start; short names (wow, poe, раст…) must be a whole word.
    fun has(name: String): Boolean {
        val tail = if (name.length <= 4) "(?![\\p{L}\\p{N}])" else ""
        return Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(name) + tail).containsMatchIn(low)
    }
    val keys = GAME_ALIASES.filter { (names, _) -> names.any { has(it) } }.map { it.second }.toMutableList()
    if (game.isNotEmpty()) keys += game.lowercase()
    return keys.distinct()
}

/**
 * The section of the account where this guide belongs: a "tutorial / guide" section (otherwise "other /
 * services") of the guide's game among the account's sections. Null when the game cannot be told.
 */
fun resolveSection(g: Guide, sections: List<Section>): Section? {
    val low = g.title.lowercase()
    // Besides the known aliases, any game of the account whose name is written in the title counts.
    val own = sections.map { it.gameName.lowercase() }.distinct().filter { it.length >= 4 && low.contains(it) }
    for (key in g.gameKeys() + own) {
        val inGame = sections.filter { val gn = it.gameName.lowercase(); gn.isNotEmpty() && (gn.contains(key) || (gn.length >= 4 && key.contains(gn))) }
        inGame.firstOrNull { GUIDE_SECTION.containsMatchIn(it.name) }?.let { return it }
        inGame.firstOrNull { OTHER_SECTION.containsMatchIn(it.name) }?.let { return it }
    }
    return null
}

/** A sensible default for guides whose game is unknown: any "tutorial / guide" section. */
fun defaultGuideSection(sections: List<Section>): Section? =
    sections.firstOrNull { GUIDE_SECTION.containsMatchIn(it.name) }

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

private val EN_WORDS = listOf(
    "гайд" to "Guide", "совет" to "Tips", "оптимизац" to "Optimization", "фпс" to "FPS", "fps" to "FPS",
    "способ" to "Methods", "фарм" to "Farming", "серебр" to "Silver", "золот" to "Gold", "голд" to "Gold",
    "новичк" to "Beginners", "прицел" to "Crosshair", "раскладк" to "Layout", "чувствительн" to "Sensitivity",
    "скрипт" to "Script", "макрос" to "Macro", "заработ" to "Earnings", "пинг" to "Ping", "разрешен" to "Resolution",
    "секрет" to "Secrets", "фишк" to "Tricks", "прохожден" to "Walkthrough", "настройк" to "Settings",
    "конфиг" to "Configs", "аватар" to "Avatars", "пак" to "Pack", "промокод" to "Promo codes", "код" to "Codes",
    "тайник" to "Stashes", "сборк" to "Builds", "лаг" to "Lag fix", "бонус" to "Bonus", "персонаж" to "Characters",
)

/** Rough English benefit built from known words of the title; falls back to a generic one. */
private fun Guide.benefitEn(): String {
    val out = LinkedHashSet<String>()
    for (w in title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 }) {
        EN_WORDS.firstOrNull { (stem, _) -> w.startsWith(stem) }?.let { out += it.second }
        if (out.size >= 3) break
    }
    return if (out.isEmpty()) "Game guide & tips" else out.joinToString(" ")
}

/** Always present: many sections require the English title as soon as they have English fields. */
fun Guide.summaryEn(): String = shortTitle(game, benefitEn(), BONUS_EN)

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
    extra["fields[summary][en]"] = summaryEn()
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

/** Required selects/radios of the section form that are still empty: pick "guide"-like option, else the first. */
private fun autoFill(r: PublishReport): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    val guideLike = Regex("(?i)гайд|обучен|guide|инструкц|tutorial|совет")
    for (f in r.fields) {
        if (!f.required || !r.payload[f.name].isNullOrBlank() || f.options.isEmpty()) continue
        val opts = f.options.filter { it.first.isNotBlank() }
        val pick = opts.firstOrNull { guideLike.containsMatchIn(it.second) } ?: opts.firstOrNull()
        if (pick != null) out[f.name] = pick.first
    }
    return out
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
            var draft = g.toDraft(nodeId, price)
            if (draft.summary.trim() in existing) {
                onLine(CopyLine("= $name: уже есть", null)); continue
            }
            var check = publisher.check(draft)
            // Required selects of the section (e.g. "Тип") are filled in automatically, two rounds at most.
            repeat(2) {
                if (check.missing.isNotEmpty()) {
                    val fill = autoFill(check)
                    if (fill.isNotEmpty()) {
                        draft = draft.copy(extra = draft.extra + fill)
                        check = publisher.check(draft)
                    }
                }
            }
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
