package com.sada.note.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors

/** PIN lock: SHA-256 of salt + PIN, never the PIN itself. */
@Immutable
data class PinConfig(val salt: String, val hash: String, val bio: Boolean = false) {
    fun matches(pin: String): Boolean = hashPin(pin, salt) == hash

    companion object {
        fun create(pin: String, bio: Boolean): PinConfig {
            val r = SecureRandom()
            val salt = (1..16).joinToString("") { r.nextInt(10).toString() } + System.currentTimeMillis()
            return PinConfig(salt, hashPin(pin, salt), bio)
        }
    }
}

fun hashPin(pin: String, salt: String): String =
    MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

/** Money settings used by every profit figure. */
@Immutable
data class Money(
    /** TMT per 1 USD. */
    val rate: Double = 3.5,
    /** FunPay withdrawal fee, percent of the price. */
    val fee: Double = 16.0,
    /** Fixed withdrawal fee per sale, USD. */
    val fix: Double = 1.0,
) {
    fun profit(a: Account) = a.profit(rate, fee, fix)
}

/**
 * All app data: accounts and settings (rate, fees, waiting period, translation dictionary...).
 * Kept in Compose state for the UI and written to one private JSON file after every change.
 */
@Stable
class Store private constructor(private val file: File,private val app:Context) {
    var trash by mutableStateOf(emptyList<Account>())
        private set
    fun recover(a:Account){
        if(account(a.id)!=null) return
        trash=trash.filterNot { it.id==a.id }
        upsert(a)
    }
    var accounts: List<Account> by mutableStateOf(emptyList())
        private set

    var money: Money by mutableStateOf(Money())
        private set

    /** Default waiting period in days before an account can be listed. */
    var waitDays: Int by mutableStateOf(7)
        private set

    /** Counter for account numbers. */
    var counter: Int by mutableStateOf(0)
        private set

    /** Russian phrase → English translation. */
    var dict: Map<String, String> by mutableStateOf(emptyMap())
        private set

    /** Last bullet emoji chosen for descriptions. */
    var dot: String by mutableStateOf("🔴")
        private set

    /** "PUBG MOBILE" in bold math letters at the start of the short description. */
    var styled: Boolean by mutableStateOf(true)
        private set

    /** Epoch millis of the last exported backup, 0 if never. */
    var lastBackup: Long by mutableStateOf(0L)
        private set

    var pin: PinConfig? by mutableStateOf(null)
        private set

    /** Unlock with the phone's own screen lock (fingerprint, PIN or pattern) instead of the app PIN. */
    var deviceLock: Boolean by mutableStateOf(false)
        private set

    /** FunPay chat id → account id it is about. */
    var links: Map<String, String> by mutableStateOf(emptyMap())
        private set

    /** FunPay chat id → the product the buyer wrote about (shown in the chat list). */
    var chatLots: Map<String, String> by mutableStateOf(emptyMap())
        private set

    /** Whether the app asks for anything on entry. */
    val locked: Boolean get() = pin != null || deviceLock

    private val writer = Executors.newSingleThreadExecutor()

    /** A red dot reminds you to back up when there is data and no copy in the last 7 days. */
    val backupOverdue: Boolean
        get() = accounts.isNotEmpty() && (lastBackup == 0L || System.currentTimeMillis() - lastBackup > WEEK)

    fun account(id: String): Account? = accounts.firstOrNull { it.id == id }

    /** Replaces the account with the same id, or adds a new one on top with the next number. */
    fun upsert(account: Account): Account {
        trash=trash.filterNot{it.id==account.id}
        val saved: Account
        val existing = accounts.firstOrNull { it.id == account.id }
        if (existing != null) {
            // An editor that saved a new account once keeps num = 0; keep the given number.
            val normalized = if (account.num == 0) account.copy(num = existing.num) else account
            saved = normalized.copy(
                dCreated = existing.dCreated.ifBlank { normalized.dCreated },
                dListed = normalized.dListed.ifBlank {
                    when {
                        normalized.status == Status.Wait -> ""
                        existing.dListed.isNotBlank() -> existing.dListed
                        normalized.status == Status.Listed && existing.status != Status.Listed -> today()
                        else -> ""
                    }
                },
                dSold = if (normalized.status == Status.Sold && existing.status != Status.Sold)
                    normalized.dSold.ifBlank { today() } else normalized.dSold,
            )
            accounts = accounts.map { if (it.id == account.id) saved else it }
        } else {
            counter += 1
            saved = account.copy(num = counter,
                dCreated = account.dCreated.ifBlank { today() },
                dListed = if (account.status == Status.Listed) account.dListed.ifBlank { today() } else account.dListed,
                dSold = if (account.status == Status.Sold) account.dSold.ifBlank { today() } else account.dSold,
            )
            accounts = listOf(saved) + accounts
        }
        persist()
        runCatching{com.sada.note.ChatWidget.draw(app)}
        return saved
    }

    fun delete(id: String) {
        account(id)?.let { a->trash=(listOf(a)+trash.filterNot{it.id==id}).take(30) }
        accounts = accounts.filterNot { it.id == id }
        links = links.filterValues { it != id }
        runCatching{com.sada.note.ChatWidget.draw(app)}
        persist()
    }

    fun updateMoney(value: Money) {
        if (value != money) {
            money = value
            persist()
        }
    }

    fun updateWaitDays(days: Int) {
        if (days > 0 && days != waitDays) {
            waitDays = days
            persist()
        }
    }

    fun updateDot(value: String) {
        if (value != dot) {
            dot = value
            persist()
        }
    }

    fun updateStyled(value: Boolean) {
        styled = value
        persist()
    }

    fun putTranslations(values: Map<String, String>) {
        if (values.isEmpty()) return
        dict = dict + values
        persist()
    }

    fun setTranslation(ru: String, en: String) {
        dict = dict + (ru to en)
        persist()
    }

    fun removeTranslation(ru: String) {
        dict = dict - ru
        persist()
    }

    fun markBackedUp() {
        lastBackup = System.currentTimeMillis()
        persist()
    }

    /** Restore from a backup: accounts and money settings replaced, dictionary merged. */
    fun restore(payload: BackupCrypto.Payload) {
        accounts = payload.accounts
        money = Money(
            rate = payload.rate ?: money.rate,
            fee = payload.fee ?: money.fee,
            fix = payload.fix ?: money.fix,
        )
        dict = dict + payload.dict
        counter = maxOf(counter, payload.accounts.maxOfOrNull { it.num } ?: 0)
        persist()
    }

    /** The app PIN and the phone lock are alternatives: setting one turns the other off. */
    fun changePin(config: PinConfig?) {
        pin = config
        if (config != null) deviceLock = false
        persist()
    }

    fun changeDeviceLock(on: Boolean) {
        deviceLock = on
        if (on) pin = null
        persist()
    }

    fun setChatLot(chatId: String, label: String) {
        if (label.isBlank() || chatLots[chatId] == label) return
        val next = chatLots + (chatId to label.take(160))
        chatLots = if (next.size > 300) next.entries.toList().takeLast(300).associate { it.key to it.value } else next
        persist()
    }

    fun link(chatId: String, accountId: String?) {
        links = if (accountId == null) links - chatId else links + (chatId to accountId)
        persist()
    }

    private fun load() {
        val o = listOf(file, File(file.path + ".previous")).firstNotNullOfOrNull { source ->
            runCatching { JSONObject(source.readText()).takeIf { it.optJSONArray("accounts") != null } }.getOrNull()
        } ?: return
        runCatching {
            val bin=o.optJSONArray("trash") ?: JSONArray()
            trash=List(bin.length()){Account.fromJson(bin.getJSONObject(it))}
            val arr = o.optJSONArray("accounts") ?: JSONArray()
            accounts = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Account::fromJson) }
            val d = Money()
            money = Money(
                rate = o.optDouble("rate").takeIf { it.isFinite() && it > 0 } ?: d.rate,
                fee = o.optDouble("fee").takeIf { it.isFinite() && it >= 0 && it < 100 } ?: d.fee,
                fix = o.optDouble("fix").takeIf { it.isFinite() && it >= 0 } ?: d.fix,
            )
            waitDays = o.optInt("waitDays", 7).takeIf { it > 0 } ?: 7
            // Accounts from older versions get numbers in list order, oldest first.
            counter = if (o.has("cnt")) o.optInt("cnt") else accounts.size
            if (!o.has("cnt") && accounts.any { it.num == 0 }) {
                val n = accounts.size
                accounts = accounts.mapIndexed { i, a -> if (a.num == 0) a.copy(num = n - i) else a }
            }
            dict = o.optJSONObject("dict")?.let { j -> j.keys().asSequence().associateWith { j.optString(it) } }.orEmpty()
            dot = o.optString("dot").ifEmpty { "🔴" }
            styled = o.optBoolean("styled", true)
            deviceLock = o.optBoolean("deviceLock")
            links = o.optJSONObject("links")?.let { j -> j.keys().asSequence().associateWith { j.optString(it) } }.orEmpty()
            chatLots = o.optJSONObject("chatLots")?.let { j -> j.keys().asSequence().associateWith { j.optString(it) } }.orEmpty()
            lastBackup = o.optLong("lastBackup")
            pin = o.optJSONObject("pin")?.let {
                PinConfig(it.optString("salt"), it.optString("hash"), it.optBoolean("bio"))
            }?.takeIf { it.hash.isNotBlank() }
        }
    }

    private fun persist() {
        CloudCopy.schedule(app,this)
        // Serialize on the caller (a consistent snapshot), write on the background thread.
        val text = JSONObject().apply {
            put("v", 2)
            put("trash",JSONArray().apply{trash.forEach{ put(it.toJson()) }})
            put("accounts", JSONArray().apply { accounts.forEach { put(it.toJson()) } })
            put("rate", money.rate)
            put("fee", money.fee)
            put("fix", money.fix)
            put("waitDays", waitDays)
            put("cnt", counter)
            put("dict", JSONObject(dict))
            put("dot", dot)
            put("styled", styled)
            put("deviceLock", deviceLock)
            put("links", JSONObject(links))
            put("chatLots", JSONObject(chatLots))
            put("lastBackup", lastBackup)
            pin?.let { put("pin", JSONObject().put("salt", it.salt).put("hash", it.hash).put("bio", it.bio)) }
        }.toString()
        writer.execute {
            runCatching {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.outputStream().use { out ->
                    out.write(text.toByteArray())
                    out.fd.sync()
                }
                if (file.exists()) {
                    val old = file.readText()
                    val previous = File(file.path + ".previous")
                    if (runCatching { JSONObject(old).optJSONArray("accounts") != null }.getOrDefault(false)) {
                        val stage = File(file.path + ".stage")
                        stage.writeText(old)
                        check(stage.renameTo(previous))
                    }
                }
                check(tmp.renameTo(file))
            }
        }
    }

    companion object {
        private const val WEEK = 604_800_000L

        @Volatile
        private var instance: Store? = null

        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(File(context.applicationContext.filesDir, "sada_note.json"),context.applicationContext).also {
                it.load()
                instance = it
            }
        }
    }
}

val LocalStore = staticCompositionLocalOf<Store> { error("Store not provided") }
