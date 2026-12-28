package com.sada.note.funpay

import android.content.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.math.BigDecimal

internal class Desk(val ctx:Context,val id:String){
    val p=ctx.getSharedPreferences("desk_$id",0)
    fun str(k:String,d:String="")=p.getString(k,d) ?: d
    fun set(k:String,v:String)=p.edit().putString(k,v).apply()
    fun on(k:String)=p.getBoolean(k,false)
    fun flag(k:String,b:Boolean)=p.edit().putBoolean(k,b).apply()
    fun event(s:String)=synchronized(Desk::class.java){
        val time=java.text.SimpleDateFormat("dd.MM HH:mm",java.util.Locale.ROOT).format(java.util.Date())
        set("events", ("$time  $s\n"+str("events")).lines().take(100).joinToString("\n"))
    }
    fun allowed(chat:String):Boolean{
        if(on("mute$chat")) return false
        if(!on("hours")) return true
        val h=java.time.LocalTime.now().hour
        val a=str("from","23").toIntOrNull() ?: return false
        val b=str("to","9").toIntOrNull() ?: return false
        return if(a<b) h in a until b else h>=a || h<b
    }
    fun entries()=p.all.keys.filter{it.startsWith("undo:")}.mapNotNull { k->
        runCatching { JSONObject(str(k)) }.getOrNull()
    }.sortedByDescending{it.optLong("ts")}
    fun record(c:PriceChange,until:Long){
        val l=c.lot
        val o=JSONObject().put("id",l.offerId).put("node",l.nodeId).put("title",l.title.take(65))
            .put("old",c.before.toPlainString()).put("new",c.after.toPlainString()).put("cur",c.currency)
            .put("until",until).put("ts",System.currentTimeMillis())
        set("undo:"+l.offerId,o.toString())
        event("#${l.offerId}  ${c.before} → ${c.after} ${c.currency}")
    }
    suspend fun undo(client:FunPayClient,o:JSONObject){
        val key="undo:"+o.getLong("id")
        check(str(key)==o.toString()){"Запись изменилась"}
        val l=MyLot(o.getLong("id"),o.getLong("node"),"",o.getString("title"),"")
        BulkPrices(client).apply(PriceChange(l,o.getString("new").toBigDecimal(),o.getString("old").toBigDecimal(),o.getString("cur")))
        p.edit().remove(key).apply()
        event("Возврат цены #${l.offerId} → "+o.getString("old"))
    }
    suspend fun tick(client:FunPayClient){
        val now=System.currentTimeMillis()
        for(o in entries().filter{it.optLong("until") in 1L..now}.take(10)){
            try { undo(client,o) } catch(e:CancellationException){throw e}
            catch(e:Exception){event("Проверьте возврат #"+o.optLong("id"));o.put("until",0);set("undo:"+o.getLong("id"),o.toString())}
            delay(1100)
        }
        val history=client.lotTimeline?.snapshot() ?: return
        for(k in p.all.keys.filter{it.startsWith("rule:")}){
            val o=JSONObject(str(k))
            val oid=o.getLong("id")
            if(history.lastSale(oid)!=null){p.edit().remove(k).apply();continue}
            val d=history.lots[oid] ?: continue
            val start=runCatching{LocalDate.parse(d.created.ifEmpty{d.firstSeen})}.getOrNull() ?: continue
            if(ChronoUnit.DAYS.between(start,LocalDate.now())<o.getInt("days")) continue
            if(str(k)!=o.toString()) continue
            p.edit().remove(k).commit()
            try {
                val l=MyLot(oid,o.getLong("node"),"",o.getString("title"),"")
                val change=PriceChange(l,o.getString("old").toBigDecimal(),o.getString("new").toBigDecimal(),"$")
                BulkPrices(client).apply(change)
                record(change,0)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){event("Снижение #$oid не подтверждено")}
            delay(1100)
        }
    }
}

class QuickAnswer:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        val text=androidx.core.app.RemoteInput.getResultsFromIntent(intent)?.getCharSequence("answer")?.toString()?.trim().orEmpty()
        val profile=intent.getStringExtra("seller") ?: return
        val chat=intent.getStringExtra("chat") ?: return
        val n=intent.getIntExtra("nid",-1)
        if(text.isBlank() || n<0) return
        val pending=goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val desk=Desk(context,profile)
            val nm=context.getSystemService(android.app.NotificationManager::class.java)
            try {
                withTimeout(8500){
                    AwayReply.gate(profile,chat).withLock {
                        FunPayHub.get(context).ready(profile).sendMessage(chat,text)
                        AwayReply.markHandled(context,profile,chat)
                        Waiting.update(context,profile,chat,false)
                    }
                }
                nm.cancel(n)
                desk.event("Быстрый ответ отправлен")
            }catch(e:Exception){
                desk.event("Быстрый ответ не подтверждён")
                nm.notify(n,androidx.core.app.NotificationCompat.Builder(context,"funpay_chats")
                    .setSmallIcon(com.sada.note.R.drawable.ic_notification).setContentTitle("Проверьте отправку в чате").build())
            }finally{pending.finish()}
        }
    }
}
