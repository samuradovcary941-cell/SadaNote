package com.sada.note.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Where an account is in the sales pipeline. [key] is the value stored in JSON and backups. */
enum class Status(val key: String) {
    Wait("wait"),
    Listed("list"),
    Sold("sold");

    companion object {
        fun of(key: String?): Status = entries.firstOrNull { it.key == key } ?: Wait
    }
}

/** What the account is bound to. [key] matches the field name used in backups. */
enum class Link(val key: String) { Phone("phone"), Mail("mail"), Social("social") }

/**
 * One PUBG account. Every field name in [toJson] is the same as in the web app (index.html),
 * so backup files move between the two in both directions.
 */
@Immutable
data class Account(
    val id: String,
    /** Running number, shown as "Account N" when there is no email. */
    val num: Int = 0,
    val status: Status = Status.Wait,
    /** Legacy name from older versions; not editable any more. */
    val title: String = "",
    /** Avatar or background as a JPEG data URL, or empty. */
    val img: String = "",
    /** Purchase price in TMT. */
    val cost: Double = 0.0,
    /** Expected / actual sale price in USD. */
    val price: Double = 0.0,
    val phone: Boolean = false,
    val mail: Boolean = false,
    val social: Boolean = false,
    val mailLogin: String = "",
    val mailPass: String = "",
    val phoneNum: String = "",
    /** Dates as yyyy-MM-dd, or empty. */
    val dBuy: String = "",
    val dWait: String = "",
    val dSold: String = "",
    /** Waiting period in days; 0 = the default from settings. */
    val wd: Int = 0,
    /** Bullet emoji of the descriptions; empty = the last one used. */
    val dot: String = "",
    /** Short / long description properties. */
    val sp: List<String> = emptyList(),
    val lp: List<String> = emptyList(),
    val uid: String = "",
    /** Upgradable weapons, collection level, character level. */
    val nw: String = "",
    val nc: String = "",
    val nl: String = "",
    // FunPay lot parameters (values are FunPay's own Russian options).
    val ot: String = "",
    val lvl: String = "",
    val rank: String = "",
    val myth: String = "",
    val wpn: String = "",
    val kc: String = "",
    val car: String = "",
    val dCreated: String = "",
    val dListed: String = "",
) {
    fun has(link: Link): Boolean = when (link) {
        Link.Phone -> phone
        Link.Mail -> mail
        Link.Social -> social
    }

    /** Profit in USD: price minus FunPay's withdrawal fee, minus the purchase converted to dollars. */
    fun profit(rate: Double, fee: Double, fix: Double): Double =
        (if (price != 0.0) price * (1 - fee / 100) - fix else 0.0) - cost / rate

    /** Display name: the email, else the legacy title, else "Account N". */
    fun name(accountWord: String): String =
        mailLogin.trim().ifEmpty { title }.ifEmpty { "$accountWord ${if (num > 0) num else ""}".trim() }

    // ---- Waiting for the bindings to settle before listing ---------------------------------
    private fun baseDate(): LocalDate? = parseDay(dWait.ifEmpty { dBuy })

    val hasTimer: Boolean get() = baseDate() != null

    fun dueDay(defaultDays: Int): LocalDate? = baseDate()?.plusDays((if (wd > 0) wd else defaultDays).toLong())

    fun daysLeft(defaultDays: Int): Int =
        dueDay(defaultDays)?.let { ChronoUnit.DAYS.between(LocalDate.now(), it).toInt() } ?: 0

    fun isReady(defaultDays: Int): Boolean = status == Status.Wait && hasTimer && daysLeft(defaultDays) <= 0

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        if (num > 0) put("num", num)
        put("status", status.key)
        if (title.isNotEmpty()) put("title", title)
        put("img", img)
        put("cost", cost)
        put("price", price)
        put("phone", phone)
        put("mail", mail)
        put("social", social)
        put("mailLogin", mailLogin)
        put("mailPass", mailPass)
        put("phoneNum", phoneNum)
        put("dBuy", dBuy)
        put("dWait", dWait)
        put("dSold", dSold)
        if (dCreated.isNotEmpty()) put("dCreated", dCreated)
        if (dListed.isNotEmpty()) put("dListed", dListed)
        if (wd > 0) put("wd", wd)
        if (dot.isNotEmpty()) put("dot", dot)
        put("sp", JSONArray().apply { sp.forEach { put(JSONObject().put("t", it)) } })
        put("lp", JSONArray().apply { lp.forEach { put(JSONObject().put("t", it)) } })
        put("uid", uid)
        put("nw", nw)
        put("nc", nc)
        put("nl", nl)
        put("ot", ot)
        put("lvl", lvl)
        put("rank", rank)
        put("myth", myth)
        put("wpn", wpn)
        put("kc", kc)
        put("car", car)
    }

    companion object {
        fun fromJson(o: JSONObject): Account = Account(
            id = o.optString("id").ifBlank { System.nanoTime().toString() },
            num = o.optInt("num"),
            status = Status.of(o.optString("status")),
            title = o.str("title"),
            img = o.str("img"),
            cost = o.optDouble("cost").takeIf { it.isFinite() } ?: 0.0,
            price = o.optDouble("price").takeIf { it.isFinite() } ?: 0.0,
            phone = o.optBoolean("phone"),
            mail = o.optBoolean("mail"),
            social = o.optBoolean("social"),
            mailLogin = o.str("mailLogin"),
            mailPass = o.str("mailPass"),
            phoneNum = o.str("phoneNum"),
            dBuy = o.str("dBuy"),
            dWait = o.str("dWait"),
            dSold = o.str("dSold"),
            wd = o.optInt("wd"),
            dot = o.str("dot"),
            // Older files keep short properties as plain strings, long ones as {n, t}.
            sp = o.optJSONArray("sp").items { if (it is JSONObject) it.str("t") else it?.toString().orEmpty() },
            lp = o.optJSONArray("lp").items {
                if (it is JSONObject) {
                    val n = it.str("n")
                    (if (n.isNotEmpty()) "$n " else "") + it.str("t")
                } else {
                    it?.toString().orEmpty()
                }
            },
            uid = o.str("uid"),
            nw = o.str("nw"),
            nc = o.str("nc"),
            nl = o.str("nl"),
            ot = o.str("ot"),
            lvl = o.str("lvl"),
            rank = o.str("rank"),
            myth = o.str("myth"),
            wpn = o.str("wpn"),
            kc = o.str("kc"),
            car = o.str("car"),
            dCreated = o.str("dCreated"),
            dListed = o.str("dListed"),
        )

        /** optString turns JSON null into "null"; this does not. */
        private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key)

        private fun JSONArray?.items(map: (Any?) -> String): List<String> =
            if (this == null) emptyList() else (0 until length()).map { map(opt(it)) }.filter { it.isNotEmpty() }
    }
}

private val DAY = DateTimeFormatter.ISO_LOCAL_DATE
private val SHOWN = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun parseDay(value: String): LocalDate? = runCatching { if (value.isBlank()) null else LocalDate.parse(value, DAY) }.getOrNull()

fun today(): String = LocalDate.now().format(DAY)

fun LocalDate.iso(): String = format(DAY)

/** yyyy-MM-dd → dd.MM.yyyy, like the web app. */
fun showDay(value: String): String = parseDay(value)?.format(SHOWN).orEmpty()

fun showDay(value: LocalDate): String = value.format(SHOWN)

/** Money formatting like the web app: at most two decimals, no trailing zeros (12.5, 3, -0.71). */
fun money(value: Double): String {
    if (!value.isFinite()) return "0"
    val s = BigDecimal(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return if (s == "-0") "0" else s
}

/** Lenient number input: accepts both "3.5" and "3,5". */
fun parseAmount(text: String): Double =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
