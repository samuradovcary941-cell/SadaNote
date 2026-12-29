package com.sada.note.funpay
import okhttp3.RequestBody.Companion.toRequestBody

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// ---------- Ошибки и модели ----------
class FunPayException(message: String) : Exception(message)
class UnauthorizedException : Exception("golden_key недействителен или устарел")
/** FunPay asked to wait before the next raise; [seconds] until it is allowed. (Missing from the module.) */
class RaiseWaitException(val seconds: Long, message: String) : Exception(message)

/** A lot the buyer is looking at. */
data class LotRef(val title: String, val url: String)
/** An order in the dialog; [title] is the lot's short description from the order page. */
data class OrderRef(val id: String, val title: String, val url: String)
/** Which product a buyer is writing about. */
data class ChatContext(val viewing: LotRef?, val orders: List<OrderRef>)

/**
 * Human text for an error. Only real connection problems (IOException) are called network errors;
 * everything else shows what FunPay or the parser actually said, so a working internet connection is
 * never blamed for a FunPay-side problem.
 */
fun Throwable.fpText(): String = when (this) {
    is UnauthorizedException -> message.orEmpty()
    is java.io.IOException -> "Нет связи с FunPay (${javaClass.simpleName}${message?.let { ": $it" }.orEmpty()})"
    else -> message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
}

data class Section(val nodeId: Long, val gameId: Long, val gameName: String, val name: String)
data class Msg(val author: String, val text: String, val mine: Boolean, val authorId: Long? = null, val serverId:Long=0L)
data class ChatItem(val id: String, val name: String, val text: String, val unread: Boolean, val avatar: String = "")
data class RaiseResult(
    val raised: List<String>,
    val waiting: List<Pair<String, Long>>,   // (категория, секунд до следующего поднятия)
    val errors: List<Pair<String, String>>,
    val noLots: Boolean = false
)

// ---------- Cookies в памяти (аналог requests.Session) ----------
private class MemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, Cookie>()
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { store[it.name] = it }
    }
    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        store.values.filter { it.expiresAt > System.currentTimeMillis() && it.matches(url) }
    fun set(name: String, value: String) {
        store[name] = Cookie.Builder().name(name).value(value)
            .domain("funpay.com").path("/").secure().build()
    }
    fun has(name: String) = store.containsKey(name)
}

/**
 * Клиент FunPay: порт логики из bot.py (авторизация, чаты, ответ, поднятие лотов).
 * Все запросы идут по одному (Mutex), как fp_lock в боте.
 * ВАЖНО: не проверено на живом FunPay — см. комментарии «ПРОВЕРИТЬ».
 */
class FunPayClient(
    private val goldenKey: String,
    private val userAgent: String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36",
    context: Context? = null,
) {
    companion object {
        const val BASE = "https://funpay.com"
        private val CSRF_RE = Regex("""csrf-token(?:&quot;|")\s*:\s*(?:&quot;|")([^"&]+)""")
    }

    private val appContext = context?.applicationContext
    internal val lotTimeline: LotTimeline? get() =
        appContext?.takeIf { userId > 0 }?.let { LotTimeline(it, userId) }
    private val jar = MemoryCookieJar()
    private val http = OkHttpClient.Builder()
        .cookieJar(jar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    internal val lock = Mutex()

    var userId: Long = 0; private set
    var username: String = ""; private set
    internal var csrf: String? = null
    private val nextRaise = ConcurrentHashMap<Long, Long>()      // gameId -> unix ms
    private var gameMap: Map<Long, Pair<Long, String>>? = null    // nodeId -> (gameId, gameName)

    // ---------- Низкоуровневые запросы ----------
    private fun prepare() {
        jar.set("golden_key", goldenKey)
        jar.set("cookie_prefs", "1")
    }

    internal fun base(url: String) = Request.Builder().url(url)
        .header("User-Agent", userAgent)
        .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")

    internal fun xhr(url: String, referer: String, body: RequestBody) = base(url)
        .header("Accept", "*/*")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Origin", BASE)
        .header("Referer", referer)
        .post(body).build()

    internal fun exec(req: Request): Pair<Int, String> =
        http.newCall(req).execute().use { it.code to (it.body?.string() ?: "") }

    /** Downloads a file (a lot picture): HTTP code, content type and the bytes. */
    internal fun fetchBytes(url: String): Triple<Int, String, ByteArray> {
        prepare()
        return http.newCall(base(url).get().build()).execute().use {
            Triple(it.code, it.header("Content-Type")?.substringBefore(';')?.trim().orEmpty().ifBlank { "image/jpeg" }, it.body?.bytes() ?: ByteArray(0))
        }
    }

    internal fun getPage(url: String): Pair<Int, String> {
        prepare()
        val r = exec(base(url).get().build())
        CSRF_RE.find(r.second)?.let { csrf = it.groupValues[1] }
        return r
    }

    // ---------- Авторизация ----------
    suspend fun connect(): String = withContext(Dispatchers.IO) {
        lock.withLock {
            val (code, html) = getPage("$BASE/")
            if (code != 200) throw FunPayException("FunPay ответил HTTP $code")
            val body = Jsoup.parse(html).body()
            val app = runCatching { JSONObject(body.attr("data-app-data")) }.getOrNull()
            val id = app?.optLong("userId", 0L) ?: 0L
            if (id == 0L) throw UnauthorizedException()
            userId = id
            app?.optString("csrf-token")?.takeIf { it.isNotBlank() }?.let { csrf = it }
            username = Jsoup.parse(html).selectFirst(".user-link-name")?.text()?.trim().orEmpty()
            username
        }
    }

    // ---------- Чаты ----------
    private fun parseChats(html: String): List<ChatItem> =
        Jsoup.parse(html).select("a.contact-item[data-id]").map {
            ChatItem(
                id = it.attr("data-id"),
                name = it.selectFirst(".media-user-name")?.text()?.trim().orEmpty(),
                text = it.selectFirst(".contact-item-message")?.text()?.trim().orEmpty(),
                unread = it.hasClass("unread"),
                avatar = (it.selectFirst(".avatar-photo, .avatar, [style*=background-image]")?.attr("style")
                    ?.substringAfter("url(", "")?.substringBefore(")")?.trim(' ', '\'', '"').orEmpty()
                    .ifBlank { it.selectFirst("img[src]")?.attr("src").orEmpty() }).let { src ->
                        when {
                            src.startsWith("//") -> "https:$src"
                            src.startsWith("/") -> "https://funpay.com$src"
                            else -> src
                        }
                    }
            )
        }

    suspend fun fetchChats(): List<ChatItem> = withContext(Dispatchers.IO) {
        lock.withLock {
            val (code, html) = getPage("$BASE/chat/")
            val items = if (code == 200) parseChats(html) else emptyList()
            if (items.isNotEmpty()) return@withLock items

            // запасной путь: runner
            val objects = JSONArray().put(
                JSONObject().put("type", "chat_bookmarks").put("id", userId)
                    .put("tag", "00000000").put("data", false)
            )
            val form = FormBody.Builder()
                .add("objects", objects.toString()).add("request", "false")
                .add("csrf_token", csrf ?: "").build()
            val (c2, t2) = exec(xhr("$BASE/runner/", "$BASE/chat/", form))
            if (c2 != 200) throw FunPayException("HTTP $c2 ${t2.take(150)}")
            val arr = JSONObject(t2).optJSONArray("objects") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("type") == "chat_bookmarks") {
                    return@withLock parseChats(o.optJSONObject("data")?.optString("html").orEmpty())
                }
            }
            emptyList()
        }
    }

    /**
     * История диалога. Сначала JSON-метод chat/history (как в FunPayCardinal): у каждого
     * сообщения есть id автора, поэтому «моё» определяется по userId. Если он не ответит —
     * разбор HTML-страницы чата (селекторы из модуля, автор — .media-user-name a).
     */
    suspend fun fetchHistory(chatId: String): List<Msg> = withContext(Dispatchers.IO) {
        lock.withLock {
            runCatching { historyJson(chatId) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: historyHtml(chatId)
        }
    }

    private fun historyJson(chatId: String): List<Msg> {
        prepare()
        val req = base("$BASE/chat/history?node=$chatId&last_message=999999999999")
            .header("Accept", "*/*")
            .header("X-Requested-With", "XMLHttpRequest")
            .get().build()
        val (code, body) = exec(req)
        if (code != 200) throw FunPayException("HTTP $code")
        val arr = JSONObject(body).optJSONObject("chat")?.optJSONArray("messages") ?: return emptyList()
        val names = HashMap<Long, String>()
        val out = ArrayList<Msg>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val author = o.optLong("author")
            val doc = Jsoup.parse(o.optString("html").replace("<br>", "\n"))
            doc.selectFirst(".media-user-name a")?.text()?.trim()?.takeIf { it.isNotEmpty() }?.let { names[author] = it }
            val text = when {
                author == 0L -> doc.selectFirst("div[role=alert]")?.wholeText()?.trim()
                doc.selectFirst("a.chat-img-link") != null -> "🖼"
                else -> doc.selectFirst(".chat-msg-text")?.wholeText()?.trim()
            }.orEmpty()
            if (text.isEmpty()) continue
            val name = if (author == 0L) "FunPay" else names[author] ?: if (author == userId) username else ""
            out += Msg(name, text, author != 0L && author == userId, author, o.optLong("id").takeIf{it>0} ?: doc.selectFirst("[data-id]")?.attr("data-id")?.toLongOrNull() ?: 0L)
        }
        return out.takeLast(60)
    }

    private fun historyHtml(chatId: String): List<Msg> {
        val (code, html) = getPage("$BASE/chat/?node=$chatId")
        if (code != 200) throw FunPayException("HTTP $code")
        var last = ""
        return Jsoup.parse(html).select(".chat-msg-item").mapNotNull {
            val a = it.selectFirst(".media-user-name a, .chat-msg-author-link, .chat-msg-author")?.text()?.trim().orEmpty()
            if (a.isNotEmpty()) last = a
            val t = it.selectFirst(".chat-msg-text")?.wholeText()?.trim().orEmpty()
            if (t.isEmpty()) null else Msg(last, t, last.isNotEmpty() && last == username)
        }.takeLast(60)
    }

    suspend fun sendMessage(chatId: String, text: String, photo:ByteArray?=null) = withContext(Dispatchers.IO) {
        lock.withLock {
            getPage("$BASE/chat/")
            val node: Any = chatId.toLongOrNull() ?: chatId
            val objects = JSONArray().put(
                JSONObject().put("type", "chat_node").put("id", node).put("tag", "00000000")
                    .put("data", JSONObject().put("node", node).put("last_message", -1).put("content", ""))
            )
            val request = JSONObject().put("action", "chat_message")
                .put("data", JSONObject().put("node", node).put("last_message", -1).put("content", text))
            if(photo!=null){
                val multipart=MultipartBody.Builder().setType(MultipartBody.FORM)
                    .addFormDataPart("file","photo.jpg",photo.toRequestBody("image/jpeg".toMediaType()))
                    .addFormDataPart("file_id","0").build()
                val (status,raw)=exec(xhr("$BASE/file/addChatImage","$BASE/chat/?node=$chatId",multipart))
                check(status==200)
                val imageId=JSONObject(raw).getLong("fileId")
                require(imageId>0)
                request.getJSONObject("data").put("image_id",imageId)
            }
            val form = FormBody.Builder()
                .add("objects", objects.toString()).add("request", request.toString())
                .add("csrf_token", csrf ?: "").build()
            val (code, body) = exec(xhr("$BASE/runner/", "$BASE/chat/?node=$chatId", form))
            if (code != 200) throw FunPayException("HTTP $code ${body.take(150)}")
            val resp = runCatching { JSONObject(body).optJSONObject("response") }.getOrNull()
            if (resp != null && truthy(resp.opt("error"))) throw FunPayException(resp.opt("error").toString().take(150))
        }
    }

    // ---------- Онлайн ----------
    /**
     * The light request the FunPay site sends every few seconds while a tab is open (the runner with the
     * order counters). FunPay shows the profile as online while such requests keep coming.
     */
    suspend fun keepOnline() = withContext(Dispatchers.IO) {
        lock.withLock {
            prepare()
            val objects = JSONArray().put(
                JSONObject().put("type", "orders_counters").put("id", userId)
                    .put("tag", "00000000").put("data", false),
            )
            val form = FormBody.Builder()
                .add("objects", objects.toString()).add("request", "false")
                .add("csrf_token", csrf ?: "").build()
            val (code, body) = exec(xhr("$BASE/runner/", "$BASE/", form))
            if (code == 401 || code == 403) throw FunPayException("HTTP $code ${body.take(120)}")
            if (code != 200) throw FunPayException("HTTP $code")
        }
    }

    // ---------- Какой товар обсуждает покупатель ----------
    private val orderTitles = ConcurrentHashMap<String, String>()

    /**
     * The lot the buyer is looking at right now ("Покупатель смотрит" in the chat panel) and the lots of
     * his latest orders (order numbers are in FunPay's own messages, the lot text is on the order page).
     * Best effort: the markup is read from memory of FunPay's pages; a miss gives an empty result.
     */
    suspend fun fetchChatContext(chatId: String): ChatContext = withContext(Dispatchers.IO) {
        lock.withLock {
            val (code, html) = getPage("$BASE/chat/?node=$chatId")
            if (code != 200) throw FunPayException("HTTP $code")
            val doc = Jsoup.parse(html, BASE)

            var viewing: LotRef? = null
            for (p in doc.select(".param-item")) {
                val head = p.selectFirst("h5")?.text()?.lowercase().orEmpty()
                if (!(head.contains("смотр") || head.contains("view") || head.contains("look"))) continue
                val a = p.selectFirst("a[href]")
                val title = (a?.text() ?: p.selectFirst("div")?.text()).orEmpty().trim()
                if (title.isNotEmpty()) {
                    viewing = LotRef(title, a?.absUrl("href").orEmpty())
                    break
                }
            }

            val orderRx = Regex("""/orders/([A-Z0-9]{6,10})""")
            val ids = LinkedHashSet<String>()
            for (a in doc.select("a[href*=/orders/]")) {
                orderRx.find(a.attr("href"))?.groupValues?.get(1)?.let { ids += it }
            }
            val orders = ids.toList().takeLast(3).map { id ->
                val title = orderTitles[id] ?: runCatching {
                    val (c2, h2) = getPage("$BASE/orders/$id/")
                    if (c2 == 200) orderTitle(Jsoup.parse(h2)) else ""
                }.getOrDefault("").also { if (it.isNotEmpty()) orderTitles[id] = it }
                OrderRef(id, title, "$BASE/orders/$id/")
            }.reversed()
            ChatContext(viewing, orders)
        }
    }

    private fun orderTitle(doc: org.jsoup.nodes.Document): String {
        for (p in doc.select(".param-item")) {
            val head = p.selectFirst("h5")?.text()?.trim()?.lowercase().orEmpty()
            if (head.contains("краткое описание") || head.contains("short description")) {
                return p.selectFirst("div")?.text()?.trim().orEmpty()
            }
        }
        return ""
    }

    // ---------- Мои разделы (для поднятия) ----------
    // ПРОВЕРИТЬ: селекторы главной страницы/профиля написаны по памяти о разметке FunPay.
    private fun loadGameMap(): Map<Long, Pair<Long, String>> {
        gameMap?.let { return it }
        val (_, html) = getPage("$BASE/")
        val map = HashMap<Long, Pair<Long, String>>()
        Jsoup.parse(html).select(".promo-game-item").forEach { g ->
            val title = g.selectFirst(".game-title") ?: return@forEach
            val gid = title.attr("data-id").toLongOrNull() ?: return@forEach
            val gname = title.selectFirst("a")?.text()?.trim().orEmpty()
            g.select("a[href*=/lots/]").forEach { a ->
                Regex("""/lots/(\d+)""").find(a.attr("href"))?.groupValues?.get(1)?.toLongOrNull()
                    ?.let { map[it] = gid to gname }
            }
        }
        gameMap = map
        return map
    }

    suspend fun mySections(): List<Section> = withContext(Dispatchers.IO) {
        lock.withLock {
            val (code, html) = getPage("$BASE/users/$userId/")
            if (code != 200) throw FunPayException("Профиль: HTTP $code")
            val map = loadGameMap()
            val out = LinkedHashMap<Long, Section>()
            Jsoup.parse(html).select(".offer .offer-list-title a").forEach { a ->
                val href = a.attr("href")
                if (!href.contains("/lots/")) return@forEach          // валюту (chips) пропускаем
                val node = Regex("""/lots/(\d+)""").find(href)?.groupValues?.get(1)?.toLongOrNull()
                    ?: return@forEach
                var game = map[node]
                if (game == null) {                                    // запасной путь: кнопка поднятия на странице раздела
                    val (_, page) = getPage("$BASE/lots/$node/trade")
                    val gid = Jsoup.parse(page).selectFirst("[data-game]")?.attr("data-game")?.toLongOrNull()
                    if (gid != null) game = gid to ""
                }
                if (game != null) out[node] = Section(node, game.first, game.second, a.text().trim())
            }
            out.values.toList()
        }
    }

    // ---------- Поднятие ----------
    suspend fun raiseAll(force: Boolean = false): RaiseResult {
        val sections = mySections()
        if (sections.isEmpty()) return RaiseResult(emptyList(), emptyList(), emptyList(), noLots = true)

        val raised = mutableListOf<String>()
        val waiting = mutableListOf<Pair<String, Long>>()
        val errors = mutableListOf<Pair<String, String>>()

        for ((gameId, subs) in sections.groupBy { it.gameId }) {
            val title = subs.first().gameName.ifBlank { "игра $gameId" }
            val now = System.currentTimeMillis()
            val until = nextRaise[gameId] ?: 0L
            if (!force && until > now) { waiting += title to (until - now) / 1000; continue }
            try {
                raiseGame(gameId, subs.map { it.nodeId })
                raised += title; nextRaise.remove(gameId)
            } catch (e: RaiseWaitException) {
                nextRaise[gameId] = now + e.seconds * 1000
                waiting += title to e.seconds
            } catch (e: Exception) {
                nextRaise[gameId] = now + 600_000
                errors += title to (e.message ?: e.toString()).take(150)
            }
            delay(1000)
        }
        return RaiseResult(raised, waiting, errors)
    }

    private suspend fun raiseGame(gameId: Long, nodeIds: List<Long>) = withContext(Dispatchers.IO) {
        lock.withLock {
            val pageUrl = "$BASE/lots/${nodeIds.first()}/trade"
            getPage(pageUrl)                                           // как браузер: сначала страница раздела
            val form = FormBody.Builder()
                .add("game_id", gameId.toString())
                .add("node_id", nodeIds.first().toString())
            csrf?.let { form.add("csrf_token", it) }
            nodeIds.forEach { form.add("node_ids[]", it.toString()) }

            val (code, body) = exec(xhr("$BASE/lots/raise", pageUrl, form.build()))
            if (code != 200) throw FunPayException("HTTP $code ${body.take(150)}")
            val json = runCatching { JSONObject(body) }.getOrNull()
                ?: throw FunPayException("Неожиданный ответ: ${body.take(150)}")
            val msg = json.optString("msg")
            // As in FunPayCardinal: FunPay may give the wait directly; a "url" means it was not raised.
            val wait = json.optLong("wait", 0L)
            if (truthy(json.opt("error"))) {
                if (Regex("подожд|wait|зачекайте", RegexOption.IGNORE_CASE).containsMatchIn(msg))
                    throw RaiseWaitException(if (wait > 0) wait else parseWaitSeconds(msg), msg)
                throw FunPayException(msg.ifBlank { body.take(150) })
            }
            if (json.optString("url").let { it.isNotBlank() && it != "null" }) {
                throw RaiseWaitException(if (wait > 0) wait else 7200, msg.ifBlank { "FunPay: " + json.optString("url") })
            }
            if (json.has("modal") && msg.isBlank()) throw FunPayException("FunPay запросил выбор категорий (modal)")
        }
    }

    // ---------- Утилиты ----------
    internal fun truthy(v: Any?): Boolean = when (v) {
        null, JSONObject.NULL -> false
        is Boolean -> v
        is Number -> v.toInt() != 0
        is String -> v.isNotBlank() && v != "0" && v != "false"
        else -> true
    }

    private fun parseWaitSeconds(text: String): Long {
        val t = text.lowercase()
        var s = 0L
        Regex("""(\d+)\s*(?:час|ч\b|hour|hr)""").find(t)?.let { s += it.groupValues[1].toLong() * 3600 }
        Regex("""(\d+)\s*(?:мин|min)""").find(t)?.let { s += it.groupValues[1].toLong() * 60 }
        return if (s > 0) s else 1800
    }
}
