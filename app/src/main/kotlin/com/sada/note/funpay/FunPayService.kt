package com.sada.note.funpay
import kotlinx.coroutines.sync.withLock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.sada.note.MainActivity
import com.sada.note.data.Store
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Background work for every FunPay account: auto-raising lots and notifications about new chat
 * messages (with the product the buyer is writing about; a tap opens that chat).
 * Start: FunPayService.start(ctx)   Stop: FunPayService.stop(ctx)
 * Not tested against live FunPay (it relies on FunPayClient).
 */
class FunPayService : Service() {

    companion object {
        private const val CH_SERVICE = "funpay_service"
        private const val CH_CHATS = "funpay_chats"
        private const val ID_SERVICE = 1
        private const val ID_ALERT = 2
        private const val ID_CHAT_BASE = 1000
        private const val POLL_MS = 45_000L           // how often chats are checked
        const val EXTRA_AUTO_RAISE = "auto_raise"
        const val EXTRA_CHAT_ID = "chat_id"
        const val EXTRA_CHAT_NAME = "chat_name"
        const val EXTRA_PROFILE = "profile_id"

        fun start(ctx: Context, autoRaise: Boolean = true) {
            val i = Intent(ctx, FunPayService::class.java).putExtra(EXTRA_AUTO_RAISE, autoRaise)
            ctx.startForegroundService(i)   // Android 13+: ask for POST_NOTIFICATIONS first
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FunPayService::class.java))
        }

        /** Last status line and whether the service is running, for the FunPay screen. */
        val status = kotlinx.coroutines.flow.MutableStateFlow("")
        val running = kotlinx.coroutines.flow.MutableStateFlow(false)
    }

    /** State of one FunPay account inside the loop. */
    private class Worker(val profile: FpProfile, context: Context) {
        val client = FunPayClient(profile.key, context = context)
        val alerts = SmartAlerts(context, profile)
        var nextStockAt = 0L
        var alertLine = ""
        val seen = HashSet<String>()          // "id:text" of notifications already shown
        var firstPoll = true
        var nextRaiseAt = 0L
        var raiseLine = ""
        var chatsError = ""
        var onlineLine = ""
        var awayLine = ""
        var reviewLine = ""
        var nextReviewAt = 0L
        var nextSalesAt = 0L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_SERVICE, "Работа в фоне", NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_CHATS, "Новые сообщения", NotificationManager.IMPORTANCE_HIGH),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val autoRaise = intent?.getBooleanExtra(EXTRA_AUTO_RAISE, true) ?: true
        ServiceCompat.startForeground(
            this, ID_SERVICE, serviceNotification("Запуск…"),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        running.value = true
        if (job?.isActive != true) job = scope.launch { loop(autoRaise) }
        return START_STICKY
    }

    override fun onDestroy() {
        running.value = false
        scope.cancel()
        super.onDestroy()
    }

    // ---------- Main loop ----------

    private suspend fun loop(autoRaise: Boolean) {
        val workers = LinkedHashMap<String, Worker>()
        val dead = HashSet<String>()          // accounts whose golden_key no longer works
        var backoff = POLL_MS

        while (scope.isActive) {
            // Accounts are read every round, so adding or removing one needs no restart.
            val profiles = runCatching { SecureStore.profiles(this) }.getOrDefault(emptyList())
            if (profiles.isEmpty()) {
                fail("golden_key не задан")
                return
            }
            val ids = profiles.map { it.id }.toSet()
            workers.keys.retainAll(ids)
            dead.retainAll(ids)
            for (p in profiles) if (p.id !in dead) workers.getOrPut(p.id) { Worker(p, applicationContext) }

            // "Always online" is read every round, so the switch works without restarting the service.
            val online = getSharedPreferences("funpay", Context.MODE_PRIVATE).getBoolean("online", true)
            var netFail = false
            for (w in workers.values.toList()) {
                try {
                    poll(w, autoRaise, online)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: UnauthorizedException) {
                    dead += w.profile.id
                    workers.remove(w.profile.id)
                    expired(w.profile)
                } catch (e: Exception) {
                    // Connection problems and FunPay-side problems are told apart (see fpText).
                    w.chatsError = e.fpText()
                    if (e is java.io.IOException) netFail = true
                }
            }
            if (profiles.all { it.id in dead }) {
                fail("golden_key устарел — введите новый")
                return
            }
            updateStatus(workers.values.joinToString("\n") { lineOf(it) })
            backoff = if (netFail) (backoff * 2).coerceAtMost(5 * 60_000L) else POLL_MS
            delay(backoff)
        }
    }

    /** One round for one account. Chats and raising fail independently of each other. */
    private suspend fun poll(w: Worker, autoRaise: Boolean, online: Boolean) {
        val client = w.client
        if (client.userId == 0L) client.connect()

        // chats
        try {
            val chats = client.fetchChats()
            runCatching { com.sada.note.ChatWidget.publish(this,w.profile.id,chats.count { it.unread },chats.firstOrNull{it.unread}) }
            val desk=Desk(this,w.profile.id)
            for (c in chats.filter { it.unread }) {
                val k = "${c.id}:${c.text}"
                if (w.seen.add(k) && !w.firstPoll) {
                    notifyChat(w, c)
                    try {
                        val session=AwayReply.active(this,w.profile.id)
                        if(session!=0L && desk.allowed(c.id)) scope.launch {
                            delay((desk.str("delay","15").toLongOrNull() ?: 15L)*1000L)
                            if(session==AwayReply.active(this@FunPayService,w.profile.id) && desk.allowed(c.id))
                                try {replyWhileAway(w,c)} catch(e:CancellationException){throw e}
                                catch(e:Exception){desk.event("Автоответ не подтверждён")}
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: UnauthorizedException) {
                        throw e
                    } catch (_: Exception) {
                        w.awayLine = "автоответ: не подтверждён"
                        w.alerts.publish(SmartAlertKind.Automation, "away_error_${c.id}", "Автоответ не подтверждён",
                            "Проверьте диалог ${c.name.take(60)}")
                    }
                }
            }
            if (w.alerts.on(SmartAlertKind.WaitingReply)) {
                val profile = w.profile.id
                for (chat in chats) {
                    if (chat.unread) Waiting.update(this, profile, chat.id, true)
                }
                val candidate = chats.firstOrNull { Waiting.due(this, profile, it.id) > 0L }
                if (candidate != null) {
                    val id = candidate.id
                    val last = client.fetchHistory(id).lastOrNull()
                    val age = Waiting.due(this, profile, id)
                    if (last != null && last.mine) Waiting.update(this, profile, id, false)
                    else if (last != null && (last.authorId ?: 0L) > 0L && last.authorId != client.userId && age > 0L) {
                        val kind = SmartAlertKind.WaitingReply
                        val manager = getSystemService(android.app.NotificationManager::class.java)
                        manager.createNotificationChannel(android.app.NotificationChannel(kind.channel, kind.title, kind.importance))
                        if (manager.areNotificationsEnabled()) {
                            val reminder = NotificationCompat.Builder(this,kind.channel)
                                .setSmallIcon(com.sada.note.R.drawable.ic_notification)
                                .setContentTitle("Без ответа · $age мин")
                                .setContentText(w.profile.name + " · " + candidate.name)
                                .setContentIntent(chatIntent(w,candidate,("waiting_$profile$id").hashCode()))
                                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                                .setAutoCancel(true).build()
                            manager.notify("waiting_$profile",id.hashCode(),reminder)
                            Waiting.alerted(this, profile, id)
                        }
                    } else if (age > 0L) Waiting.alerted(this, profile, id)
                }
            }
            if (w.seen.size > 500) w.seen.clear()
            w.firstPoll = false
            w.chatsError = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnauthorizedException) {
            throw e
        } catch (e: Exception) {
            w.chatsError = "чаты: " + e.fpText()
        }

        // Dates are synced read-only, independently of auto-replies and auto-raise.
        if (System.currentTimeMillis() >= w.nextSalesAt) {
            w.nextSalesAt = System.currentTimeMillis() + 300_000L
            try {
                client.syncLotSales()
                Desk(this,w.profile.id).tick(client)
                client.lotTimeline?.snapshot()?.let { snapshot ->
                    w.alerts.sales(snapshot)
                    w.alerts.reviews(client, snapshot)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: UnauthorizedException) { throw e }
            catch (e: Exception) { w.alertLine = "уведомления: " + e.fpText() }
        }

        // Stock and price snapshots are less frequent than chat and order polling.
        if (System.currentTimeMillis() >= w.nextStockAt) {
            w.nextStockAt = System.currentTimeMillis() + 900_000L
            try {
                if (w.alerts.on(SmartAlertKind.Stock) || w.alerts.on(SmartAlertKind.Prices))
                    w.alerts.lots(FunPayLotCopier(client).myLots())
            } catch (e: CancellationException) { throw e }
            catch (e: UnauthorizedException) { throw e }
            catch (e: Exception) { w.alertLine = "остатки: " + e.fpText() }
            try {
                val priceStatus = w.alerts.competitor()
                if (priceStatus.isNotBlank()) w.alertLine = priceStatus
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { w.alertLine = "Цена конкурента недоступна" }
        }

        // Recent seller reviews: disabled by default, at most a short scan every five minutes.
        if (ReviewReplies.enabled(this, w.profile.id)) {
            if (System.currentTimeMillis() >= w.nextReviewAt) {
                w.nextReviewAt = System.currentTimeMillis() + 300_000L
                try {
                    val count = ReviewReplies(this, w.profile.id, client).scan()
                    if(count>0) Desk(this,w.profile.id).event("Ответы на отзывы: $count")
                    w.reviewLine = "отзывы: ответов $count"
                    if (count > 0) w.alerts.publish(SmartAlertKind.Automation, "review_reply", "Автоответы на отзывы",
                        "Отправлено ответов: $count")
                } catch (e: CancellationException) { throw e }
                catch (e: UnauthorizedException) { throw e }
                catch (e: Exception) { w.reviewLine = "отзывы: " + e.fpText() }
            }
        } else w.reviewLine = ""

        // keep the profile online on FunPay
        if (online) {
            try {
                client.keepOnline()
                w.onlineLine = "онлайн"
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnauthorizedException) {
                throw e
            } catch (e: Exception) {
                w.onlineLine = "онлайн: " + e.fpText()
            }
        } else {
            w.onlineLine = ""
        }

        // auto-raise
        if (autoRaise && System.currentTimeMillis() >= w.nextRaiseAt) {
            try {
                val r = client.raiseAll()
                if(r.raised.isNotEmpty()) Desk(this,w.profile.id).event("Поднято: "+r.raised.joinToString())
                FunPayHub.get(applicationContext).recordRaise(w.profile.id, r) // countdowns on the FunPay screen
                val waitSec = r.waiting.minOfOrNull { it.second }
                w.nextRaiseAt = System.currentTimeMillis() +
                    ((waitSec ?: if (r.errors.isNotEmpty()) 600L else 3600L).coerceAtLeast(60L) + 5) * 1000
                w.raiseLine = when {
                    r.raised.isNotEmpty() -> "поднято: ${r.raised.joinToString()}"
                    r.noLots -> "нет лотов для поднятия"
                    r.errors.isNotEmpty() -> "ошибка поднятия: ${r.errors.first().second}"
                    else -> w.raiseLine
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnauthorizedException) {
                throw e
            } catch (e: Exception) {
                w.nextRaiseAt = System.currentTimeMillis() + 5 * 60_000L
                w.raiseLine = "поднятие: " + e.fpText()
            }
        }
    }

    private suspend fun replyWhileAway(w: Worker, chat: ChatItem) {
        if (AwayReply.active(this,w.profile.id)==0L) { w.awayLine=""; return }
        if (AwayReply.handled(this,w.profile.id,chat.id)) return
        AwayReply.gate(w.profile.id,chat.id).withLock {
            if (!AwayReply.handled(this,w.profile.id,chat.id)) checkAndReply(w,chat)
        }
    }

    private suspend fun checkAndReply(w:Worker,chat:ChatItem) {
        val session = AwayReply.active(this, w.profile.id)
        if (session == 0L) { w.awayLine = ""; return }
        var message = AwayReply.message(this, w.profile.id).trim()
        if (message.isBlank()) return
        // Only verified incoming human messages. HTML fallback / system messages are skipped.
        val history = w.client.fetchHistory(chat.id)
        val desk=Desk(this,w.profile.id)
        if (InventoryReply.manual(desk,chat.id,history)) {
            AwayReply.markHandled(this,w.profile.id,chat.id)
            return
        }
        val latest = history.lastOrNull() ?: return
        if (latest.mine || (latest.authorId ?: 0) <= 0L || latest.authorId == w.client.userId) return
        if(!desk.allowed(chat.id)) return
        if(InventoryReply.mode(desk)==2){
            val store=Store.get(this)
            val account=store.links[chat.id]?.let(store::account)
            val result=account?.let{InventoryReply.match(it,history)}
            if(account!=null && result!=null){
                if(!result.known || account.status!=com.sada.note.data.Status.Listed ||
                    desk.str("stockAccount:"+chat.id)!=account.id || latest.serverId<=0L){
                    desk.event("Инвентарь · нужна проверка в чате "+chat.name.take(30))
                    return
                }
                val proof=if(result.wantsPhoto && desk.on("stockProof"))
                    InventoryReply.photo(this,account.id,result.line,true) else null
                if(result.wantsPhoto && proof==null)return
                val bytes=proof?.readBytes()
                val lastKey="stockLast:"+chat.id
                if(latest.serverId<=desk.p.getLong(lastKey,0L))return
                if(AwayReply.active(this,w.profile.id)!=session || AwayReply.handled(this,w.profile.id,chat.id) ||
                    !desk.allowed(chat.id) || InventoryReply.mode(desk)!=2 || store.links[chat.id]!=account.id ||
                    desk.str("stockAccount:"+chat.id)!=account.id || store.account(account.id)!=account)return
                if(proof!=null && (!desk.on("stockProof") || proof!=InventoryReply.photo(this,account.id,result.line,true)))return
                if(!desk.p.edit().putLong(lastKey,latest.serverId).commit())return
                w.client.sendMessage(chat.id,result.text,bytes)
                Waiting.update(this,w.profile.id,chat.id,false)
                desk.event("Инвентарь · ответ по лоту №"+account.num)
                w.awayLine="инвентарь: отправлено"
                InventoryReply.record(desk,chat.id,w.client.fetchHistory(chat.id),latest.serverId,result.text,proof!=null)
                return
            }
        }
        if(history.any{it.mine})return
        if(desk.on("custom")){
            val raw=getSharedPreferences("ideas",0).getString(w.profile.id,"[]") ?: "[]"
            message=com.sada.note.ui.suggestions(raw,latest.text,chat.name,false).firstOrNull() ?: message
        }
        if (!AwayReply.reserve(this, w.profile.id, chat.id, session)) return
        if (AwayReply.active(this, w.profile.id) != session) return
        w.client.sendMessage(chat.id, message)
        if(latest.serverId>0L && InventoryReply.mode(desk)==2)
            InventoryReply.record(desk,chat.id,w.client.fetchHistory(chat.id),latest.serverId,message,false)
        Waiting.update(this, w.profile.id, chat.id, false)
        desk.event("Автоответ · "+chat.name.take(30))
        w.awayLine = "автоответ: отправлен"
        w.alerts.publish(SmartAlertKind.Automation, "away_${chat.id}", "Автоответ отправлен",
            "Диалог: ${chat.name.take(60)}")
    }

    private fun lineOf(w: Worker): String {
        val name = w.client.username.ifBlank { w.profile.name }.ifBlank { "FunPay" }
        val bits = listOf(w.onlineLine, w.raiseLine, w.chatsError, w.awayLine, w.reviewLine, w.alertLine).filter { it.isNotEmpty() }
        return if (bits.isEmpty()) "$name: работает" else "$name: " + bits.joinToString(" · ")
    }

    // ---------- Notifications ----------

    private fun openAppIntent(): PendingIntent {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** Tapping the notification opens this very chat (and switches to the right FunPay account). */
    private fun chatIntent(w: Worker, c: ChatItem, requestCode: Int): PendingIntent {
        val i = Intent(this, MainActivity::class.java)
            .putExtra(EXTRA_CHAT_ID, c.id)
            .putExtra(EXTRA_CHAT_NAME, c.name)
            .putExtra(EXTRA_PROFILE, w.profile.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(this, requestCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun serviceNotification(text: String): Notification =
        NotificationCompat.Builder(this, CH_SERVICE)
            .setSmallIcon(com.sada.note.R.drawable.ic_notification)
            .setContentTitle("FunPay")
            .setContentText(text.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setContentIntent(openAppIntent())
            .build()

    private fun updateStatus(text: String) {
        status.value = text
        getSystemService(NotificationManager::class.java).notify(ID_SERVICE, serviceNotification(text))
    }

    private suspend fun notifyChat(w: Worker, c: ChatItem) {
        // Which product the buyer means: the lot he is looking at or his latest order. Best effort.
        var product = ""
        try {
            val cx = withTimeoutOrNull(10_000) { w.client.fetchChatContext(c.id) }
            product = cx?.orders?.firstOrNull { it.title.isNotBlank() }?.title ?: cx?.viewing?.title.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The notification still goes out, just without the product line.
        }
        if (product.isNotEmpty()) runCatching { Store.get(applicationContext).setChatLot(c.id, product) }

        val several = runCatching { SecureStore.profiles(this).size > 1 }.getOrDefault(false)
        val title = c.name.ifBlank { "Новое сообщение" } + if (several) " · " + w.profile.name.ifBlank { "FunPay" } else ""
        val body = if (product.isEmpty()) c.text else c.text + "\n\n📦 " + product
        val id = ID_CHAT_BASE + ((w.profile.id + c.id).hashCode() and 0xFFFF)
        val n = NotificationCompat.Builder(this, CH_CHATS)
            .setSmallIcon(com.sada.note.R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(c.text)
            .setSubText(product.ifEmpty { null })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(chatIntent(w, c, id))
            .addAction(NotificationCompat.Action.Builder(0,"Ответить",
                PendingIntent.getBroadcast(this,id,Intent(this,QuickAnswer::class.java)
                    .setData(android.net.Uri.parse("sada://reply/"+android.net.Uri.encode(w.profile.id)+"/"+android.net.Uri.encode(c.id)))
                    .putExtra("seller",w.profile.id).putExtra("chat",c.id).putExtra("nid",id),
                    PendingIntent.FLAG_UPDATE_CURRENT or (if(Build.VERSION.SDK_INT>=31) PendingIntent.FLAG_MUTABLE else 0)))
                .addRemoteInput(androidx.core.app.RemoteInput.Builder("answer").setLabel("Ответ покупателю").build())
                .setAuthenticationRequired(true).build())
            .build()
        getSystemService(NotificationManager::class.java).notify(id, n)
    }

    private fun expired(p: FpProfile) {
        val n = NotificationCompat.Builder(this, CH_CHATS)
            .setSmallIcon(com.sada.note.R.drawable.ic_notification)
            .setContentTitle("golden_key устарел")
            .setContentText("Аккаунт ${p.name.ifBlank { "FunPay" }}: введите новый ключ")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        getSystemService(NotificationManager::class.java).notify(ID_ALERT + 1 + (p.id.hashCode() and 0xFF), n)
    }

    private fun fail(text: String) {
        status.value = text
        val n = NotificationCompat.Builder(this, CH_CHATS)
            .setSmallIcon(com.sada.note.R.drawable.ic_notification)
            .setContentTitle("FunPay остановлен")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        getSystemService(NotificationManager::class.java).notify(ID_ALERT, n)
        stopSelf()
    }
}
