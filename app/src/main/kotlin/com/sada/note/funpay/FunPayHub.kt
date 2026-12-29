package com.sada.note.funpay

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** A signed-in FunPay account as the UI sees it (the key itself stays in [SecureStore]). */
data class FpAccount(val id: String, val name: String)

/**
 * The app's side of the FunPay module: several FunPay accounts (each added with its own golden_key),
 * the chosen one, background-work switches and the chosen section.
 * Secrets (golden_keys, bot token) stay in [SecureStore]; the rest is in plain preferences.
 */
@Stable
class FunPayHub(context: Context) {
    private val ctx = context.applicationContext
    private val prefs = ctx.getSharedPreferences("funpay", Context.MODE_PRIVATE)
    private val tg = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
    private val clients = ConcurrentHashMap<String, FunPayClient>()

    /** Every FunPay account added to the app. */
    var accounts by mutableStateOf(loadAccounts())
        private set

    /** The account chats, raising and publishing work with right now. */
    var activeId by mutableStateOf(
        prefs.getString("active", "").orEmpty().takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id.orEmpty(),
    )
        private set

    /**
     * The main account (the source lots are copied from); every other account is a twink.
     * Exactly one account is main; the first one added is main until the user picks another.
     */
    var mainId by mutableStateOf(loadMain())
        private set

    init { prefs.edit().putString("active",activeId).apply() }
    val main: FpAccount? get() = accounts.firstOrNull { it.id == mainId }

    /** Accounts that are not the main one. */
    val twinks: List<FpAccount> get() = accounts.filter { it.id != mainId }

    fun isMain(id: String): Boolean = id == mainId

    /** Makes [id] the main account; the previous main one becomes a twink. */
    fun setMain(id: String) {
        if (accounts.none { it.id == id }) return
        mainId = id
        prefs.edit().putString("main", id).apply()
    }

    /** True when at least one golden_key is saved. */
    val connected: Boolean get() = accounts.isNotEmpty()

    val username: String get() = accounts.firstOrNull { it.id == activeId }?.name.orEmpty()

    var serviceOn by mutableStateOf(prefs.getBoolean("service", false))
        private set

    var autoRaise by mutableStateOf(prefs.getBoolean("autoRaise", true))
        private set

    /** Keeps the FunPay profiles shown as online while the background work runs. */
    var keepOnline by mutableStateOf(prefs.getBoolean("online", true))
        private set

    /** Section where new lots go. 346 = PUBG Mobile → Аккаунты. */
    var nodeId by mutableStateOf(prefs.getLong("node", DEFAULT_NODE))
        private set
    var nodeName by mutableStateOf(prefs.getString("nodeName", DEFAULT_NODE_NAME).orEmpty())
        private set

    var botReady by mutableStateOf(
        runCatching { !SecureStore.botToken(ctx).isNullOrBlank() && !SecureStore.botChat(ctx).isNullOrBlank() }.getOrDefault(false),
    )
        private set

    /** Category → epoch millis when it can be raised again, for the active account. */
    var raiseUntil by mutableStateOf(loadUntil(activeId))
        private set

    private fun loadMain(): String =
        prefs.getString("main", "").orEmpty().takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id.orEmpty()

    private fun loadAccounts(): List<FpAccount> = runCatching {
        val old = prefs.getString("username", "").orEmpty()
        SecureStore.profiles(ctx).mapIndexed { i, p ->
            FpAccount(p.id, p.name.ifBlank { if (i == 0) old else "" }.ifBlank { "FunPay ${i + 1}" })
        }
    }.getOrDefault(emptyList())

    private fun loadUntil(id: String): Map<String, Long> {
        if (id.isEmpty()) return emptyMap()
        return runCatching {
            val o = JSONObject(prefs.getString("until_$id", "{}") ?: "{}")
            o.keys().asSequence().associateWith { o.optLong(it) }
        }.getOrDefault(emptyMap())
    }

    /** Remembers the raise timers of one account (called by the screen and by the background service). */
    fun recordRaise(id: String, r: RaiseResult) {
        if (id.isEmpty()) return
        val now = System.currentTimeMillis()
        val m = loadUntil(id).toMutableMap()
        r.raised.forEach { m.remove(it) }
        r.waiting.forEach { (name, sec) -> m[name] = now + sec * 1000 }
        prefs.edit().putString("until_$id", JSONObject(m as Map<*, *>).toString()).apply()
        if (id == activeId) { raiseUntil = m; runCatching{ com.sada.note.ChatWidget.draw(ctx) } }
    }

    // ---- Chat list of the active account, shared by the Chats tab and its unread badge --------
    var chats by mutableStateOf<List<ChatItem>?>(null)
        private set
    var chatsError by mutableStateOf("")
        private set
    var chatsBusy by mutableStateOf(false)
        private set
    val unread: Int get() = chats?.count { it.unread } ?: 0

    /** Reloads the chat list; a dead key removes that account. */
    suspend fun refreshChats() {
        if (!connected || chatsBusy) return
        val id = activeId
        chatsBusy = true
        runCatching { ready().fetchChats() }
            .onSuccess {
                if (id == activeId) {
                    chats = it
                    runCatching { com.sada.note.ChatWidget.publish(ctx,id,chats.orEmpty().count { it.unread },chats?.firstOrNull{it.unread}) }
                    chatsError = ""
                }
            }
            .onFailure { e ->
                if (e is UnauthorizedException) removeAccount(id)
                if (id == activeId || e is UnauthorizedException) chatsError = e.fpText()
            }
        chatsBusy = false
    }

    /** Adds a FunPay account (or refreshes its key) and makes it the active one; returns the FunPay username. */
    suspend fun login(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) throw FunPayException("golden_key пустой")
        val c = FunPayClient(k, context = ctx)
        val name = c.connect() // throws UnauthorizedException for a bad key
        val id = SecureStore.idOf(k)
        val shown = name.ifBlank { "FunPay" }
        withContext(Dispatchers.IO) {
            SecureStore.saveProfiles(ctx, SecureStore.profiles(ctx).filter { it.id != id } + FpProfile(id, k, shown))
        }
        clients[id] = c
        accounts = accounts.filter { it.id != id } + FpAccount(id, shown)
        if (mainId.isEmpty() || accounts.none { it.id == mainId }) setMain(id)
        switchTo(id)
        return name
    }

    /** Makes another FunPay account the active one. */
    fun switchTo(id: String) {
        if (id == activeId || accounts.none { it.id == id }) return
        activeId = id
        prefs.edit().putString("active", id).apply()
        runCatching { com.sada.note.ChatWidget.draw(ctx) }
        chats = null
        chatsError = ""
        raiseUntil = loadUntil(id)
    }

    /** Removes one FunPay account; when it was the last one, background work stops. */
    fun removeAccount(id: String) {
        runCatching { SecureStore.saveProfiles(ctx, SecureStore.profiles(ctx).filter { it.id != id }) }
        clients.remove(id)
        prefs.edit().remove("until_$id").apply()
        val rest = accounts.filter { it.id != id }
        accounts = rest
        if (mainId == id) {
            mainId = rest.firstOrNull()?.id.orEmpty()
            prefs.edit().putString("main", mainId).apply()
        }
        if (activeId == id) {
            activeId = rest.firstOrNull()?.id.orEmpty()
            prefs.edit().putString("active", activeId).apply()
        runCatching { com.sada.note.ChatWidget.draw(ctx) }
            chats = null
            chatsError = ""
            raiseUntil = loadUntil(activeId)
        }
        if (rest.isEmpty()) {
            FunPayService.stop(ctx)
            serviceOn = false
            prefs.edit().remove("username").putBoolean("service", false).apply()
        }
    }

    /** Signs the active account out. */
    fun logout() = removeAccount(activeId)

    private fun rename(id: String, name: String) {
        if (accounts.none { it.id == id && it.name != name }) return
        accounts = accounts.map { if (it.id == id) it.copy(name = name) else it }
        runCatching {
            SecureStore.saveProfiles(ctx, SecureStore.profiles(ctx).map { if (it.id == id) it.copy(name = name) else it })
        }
    }

    /** The active account's client; connects first when needed. A dead key removes the account. */
    suspend fun ready(): FunPayClient = ready(activeId)

    /** The client of any added account (used to copy lots between the main account and twinks). */
    suspend fun ready(id: String): FunPayClient {
        if (id.isEmpty()) throw FunPayException("Сначала введите golden_key")
        val c = clients[id] ?: run {
            val k = withContext(Dispatchers.IO) { SecureStore.profiles(ctx).firstOrNull { it.id == id }?.key }
                ?.takeIf { it.isNotBlank() }
                ?: throw FunPayException("Сначала введите golden_key")
            FunPayClient(k, context = ctx).also { clients[id] = it }
        }
        try {
            if (c.userId == 0L) {
                val name = c.connect()
                if (name.isNotBlank()) rename(id, name)
            }
        } catch (e: UnauthorizedException) {
            clients.remove(id)
            throw e
        }
        return c
    }

    fun changeService(on: Boolean) {
        if (on) FunPayService.start(ctx, autoRaise) else FunPayService.stop(ctx)
        serviceOn = on
        prefs.edit().putBoolean("service", on).apply()
    }

    /** The service reads the switch when it starts, so a running service is restarted. */
    fun changeAutoRaise(on: Boolean) {
        autoRaise = on
        prefs.edit().putBoolean("autoRaise", on).apply()
        if (serviceOn) {
            FunPayService.stop(ctx)
            FunPayService.start(ctx, on)
        }
    }

    /** The service reads this switch on every round, no restart needed. */
    fun changeOnline(on: Boolean) {
        keepOnline = on
        prefs.edit().putBoolean("online", on).apply()
    }

    fun changeNode(id: Long, name: String) {
        nodeId = id
        nodeName = name
        prefs.edit().putLong("node", id).putString("nodeName", name).apply()
    }

    suspend fun saveBot(token: String, chatId: String) {
        withContext(Dispatchers.IO) { SecureStore.setBot(ctx, token, chatId) }
        botReady = token.isNotBlank() && chatId.isNotBlank()
    }

    /** "Отправить боту" from the module: a text message through the Telegram Bot API. */
    suspend fun sendToTelegram(text: String) = withContext(Dispatchers.IO) {
        val token = SecureStore.botToken(ctx)
        val chat = SecureStore.botChat(ctx)
        if (token.isNullOrBlank() || chat.isNullOrBlank()) throw FunPayException("Бот не настроен (нужны токен и chat_id)")
        val req = Request.Builder().url("https://api.telegram.org/bot$token/sendMessage")
            .post(FormBody.Builder().add("chat_id", chat).add("text", text.take(4000)).build())
            .build()
        tg.newCall(req).execute().use {
            if (!it.isSuccessful) throw FunPayException("Telegram: HTTP ${it.code}")
        }
    }

    /** Restarts background work after an app update or reboot if it was on. */
    fun resume() {
        if (serviceOn && connected && !FunPayService.running.value) runCatching { FunPayService.start(ctx, autoRaise) }
    }

    companion object {
        const val DEFAULT_NODE = 346L
        const val DEFAULT_NODE_NAME = "PUBG Mobile · Аккаунты"

        @Volatile
        private var instance: FunPayHub? = null

        fun get(context: Context): FunPayHub = instance ?: synchronized(this) {
            instance ?: FunPayHub(context).also { instance = it }
        }
    }
}

val LocalFunPay = staticCompositionLocalOf<FunPayHub> { error("FunPayHub not provided") }
