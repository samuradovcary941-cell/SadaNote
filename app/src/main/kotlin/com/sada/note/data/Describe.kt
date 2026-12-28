package com.sada.note.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** FunPay description texts. Output is character-for-character the same as the web app. */
object Describe {
    /** FunPay's limit for the short description. */
    const val SHORT_MAX = 100

    val DOTS = listOf("🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "🟤", "⚫")

    /** Fixed long-description numbers: field, Russian label, English label. */
    private val FIX = listOf(
        Triple(Account::nw, "Прокачиваемый Оружий", "Upgradable Weapons"),
        Triple(Account::nc, "Уровень Коллекции", "Collection Level"),
        Triple(Account::nl, "Уровень Персонажа", "Character Level"),
    )

    // FunPay lot parameters: FunPay's own option values, sent as they are.
    val OFFER_TYPES = listOf("Продажа", "Аренда")
    val RANKS = listOf("", "Бронза", "Серебро", "Золото", "Платина", "Алмаз", "Корона", "Ас", "Завоеватель")
    val MYTHICS = listOf("", "Нет", "1-9", "10+", "20+", "30+", "50+", "70+", "100+")
    val WEAPONS = listOf("", "Нет", "1-9", "10+", "20+", "30+", "40+", "50+", "60+", "80+")
    val KILL_CHATS = listOf("", "Нет", "1-4", "5+", "10+", "20+", "30+", "40+")
    val CARS = listOf("", "Нет", "1-5", "6-9", "10+", "20+", "30+")

    /** A–Z, a–z → mathematical sans-serif bold italic letters, which FunPay shows as bold. */
    fun sty(text: String): String = buildString {
        for (ch in text) when (ch) {
            in 'A'..'Z' -> appendCodePoint(0x1D63C + (ch - 'A'))
            in 'a'..'z' -> appendCodePoint(0x1D656 + (ch - 'a'))
            else -> append(ch)
        }
    }

    private fun dotOf(a: Account, store: Store) = a.dot.ifEmpty { store.dot }.ifEmpty { "🔴" }

    private fun phrase(text: String, en: Boolean, dict: Map<String, String>) =
        if (en) dict[text]?.ifEmpty { null } ?: text else text

    fun short(a: Account, store: Store, en: Boolean = false): String {
        val d = dotOf(a, store)
        val head = if (store.styled) sty("PUBG MOBILE") else "PUBG MOBILE"
        return d + head + d + a.sp.joinToString("") { phrase(it, en, store.dict) + d }
    }

    fun bindings(a: Account, en: Boolean): String {
        val list = buildList {
            if (a.mail) add(if (en) "Email" else "Почта")
            if (a.phone) add(if (en) "Phone" else "Номер")
            if (a.social) add(if (en) "Social networks" else "Соцсети")
        }
        if (list.isEmpty()) return if (en) "Bindings: none" else "Привязки: нет"
        val words = if (list.size > 1) {
            list.dropLast(1).joinToString(", ") + (if (en && list.size > 2) "," else "") + (if (en) " and " else " и ") + list.last()
        } else {
            list[0]
        }
        return if (en) "Bindings: $words will be rebound to your personal ones ✔️" else "Привязки: $words перепривяжем на ваш личный ✔️"
    }

    /** Always written into the long description while a phone number is bound to the in-game account. */
    fun phoneNote(en: Boolean): String =
        if (en) {
            "A phone number is linked to the in-game account, we recommend rebinding it to your personal number first"
        } else {
            "К учётной записи внутри игры привязан номер, советуем в первую очередь перепривязать на ваш личный номер"
        }

    fun long(a: Account, store: Store, en: Boolean = false): String {
        val uid = a.uid.trim()
        val d = dotOf(a, store)
        val fixed = FIX.mapNotNull { (field, ru, enLabel) ->
            field.get(a).trim().takeIf { it.isNotEmpty() }?.let { d + it + " " + (if (en) enLabel else ru) }
        }
        val lines = buildList {
            add(bindings(a, en))
            if (a.phone) add(phoneNote(en))
            add("")
            if (uid.isNotEmpty()) {
                add("UID:$uid")
                add("")
            }
            a.lp.forEach { add(d + phrase(it, en, store.dict)) }
            addAll(fixed)
        }
        return lines.joinToString("\n").trim()
    }

    /** Phrases of the descriptions that have no English translation yet. */
    fun untranslated(a: Account, dict: Map<String, String>): List<String> =
        (a.sp + a.lp).filter { dict[it].isNullOrEmpty() }.distinct()

    /**
     * JSON for the FunPay bot (version 1): lot parameters, price, descriptions in both languages
     * (English is null while something is untranslated), email and password for delivery.
     */
    fun botJson(a: Account, store: Store, images: Int, autoDelivery: Boolean, active: Boolean): JSONObject {
        val en = untranslated(a, store.dict).isEmpty()
        val ruOrNull = { v: String -> if (en) v else JSONObject.NULL }
        return JSONObject().apply {
            put("version", 1)
            put("app_id", a.id)
            put("offer_type", a.ot.ifEmpty { "Продажа" })
            put("level", a.lvl)
            put("rank", a.rank)
            put("mythic_skins", a.myth)
            put("upgradable_weapons", a.wpn)
            put("kill_chats", a.kc)
            put("sport_cars", a.car)
            put("price", a.price)
            put("short_desc", JSONObject().put("ru", short(a, store)).put("en", ruOrNull(short(a, store, true))))
            put("long_desc", JSONObject().put("ru", long(a, store)).put("en", ruOrNull(long(a, store, true))))
            put("goods", JSONArray().put("Почта: ${a.mailLogin} Пароль: ${a.mailPass}"))
            put("mail", a.mailLogin)
            put("password", a.mailPass)
            put("uid", a.uid.trim())
            put("images_count", images)
            put("auto_delivery", autoDelivery)
            put("active", active)
        }
    }
}

/** Russian → English via Google's free endpoint, MyMemory as fallback. No keys needed. */
object Translate {
    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        try {
            if (c.responseCode != 200) error("http ${c.responseCode}")
            return c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            c.disconnect()
        }
    }

    suspend fun chat(text:String)=withContext(Dispatchers.IO){google(text,text.any{it in 'А'..'я'})}
    private fun google(text: String,ru:Boolean=true): String {
        val body = get("https://translate.googleapis.com/translate_a/single?client=gtx&sl=${if(ru)"ru" else "en"}&tl=${if(ru)"en" else "ru"}&dt=t&q=" + URLEncoder.encode(text, "UTF-8"))
        val parts = JSONArray(body).getJSONArray(0)
        val v = (0 until parts.length()).joinToString("") { parts.optJSONArray(it)?.optString(0).orEmpty() }.trim()
        require(v.isNotEmpty())
        return v
    }

    private fun myMemory(text: String): String {
        val o = JSONObject(get("https://api.mymemory.translated.net/get?langpair=ru%7Cen&q=" + URLEncoder.encode(text, "UTF-8")))
        val v = o.optJSONObject("responseData")?.optString("translatedText").orEmpty()
        require(o.optInt("responseStatus") == 200 && v.isNotEmpty() && !v.contains("MYMEMORY WARNING", ignoreCase = true))
        return v.replace("&#39;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").trim()
    }

    /** One phrase again (the redo button next to an editable translation); null when both services fail. */
    suspend fun one(text: String): String? = withContext(Dispatchers.IO) {
        runCatching { google(text) }.recoverCatching { myMemory(text) }.getOrNull()
    }

    /** Translates every phrase it can. Returns the translations and whether all succeeded. */
    suspend fun all(phrases: List<String>): Pair<Map<String, String>, Boolean> = withContext(Dispatchers.IO) {
        coroutineScope {
            val results = phrases.map { p ->
                async { p to runCatching { google(p) }.recoverCatching { myMemory(p) }.getOrNull() }
            }.awaitAll()
            results.mapNotNull { (k, v) -> v?.let { k to it } }.toMap() to results.all { it.second != null }
        }
    }
}
