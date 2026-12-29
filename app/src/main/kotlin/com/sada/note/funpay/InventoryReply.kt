package com.sada.note.funpay

import android.content.Context
import com.sada.note.data.Account
import com.sada.note.data.Store
import com.sada.note.ui.album
import java.io.File
import java.util.UUID

internal object InventoryReply {
    val modes=listOf("Выключено","Подсказки","Автоматически")
    fun mode(d:Desk)=modes.indexOf(d.str("stockMode",modes[1])).coerceAtLeast(0)
    fun match(a:Account,h:List<Msg>):InventoryEngine.Answer? {
        val last=h.lastOrNull() ?: return null
        if(last.mine || (last.authorId ?: 0L)<=0L)return null
        val previous=h.dropLast(1).asReversed().takeWhile{it.mine || it.authorId==last.authorId}
            .filterNot{it.mine}.take(3).map{it.text}
        return InventoryEngine.answer(last.text,previous,a.lp,a.nw,a.nc,a.nl.ifBlank{a.lvl})
    }
    fun alternative(store:Store,a:Account,h:List<Msg>)=store.accounts.asSequence()
        .filter{it.id!=a.id && it.status==com.sada.note.data.Status.Listed}
        .mapNotNull{other->match(other,h)?.takeIf{it.known && it.line.isNotBlank()}?.let{other to it}}
        .firstOrNull()

    // Gallery files are addressed by content. Never accept paths or URLs from a model.
    private fun key(id:String,line:String)=UUID.nameUUIDFromBytes((id+"\u0000"+line).toByteArray()).toString()
    private fun photos(ctx:Context)=ctx.getSharedPreferences("inventory_photos",0)
    fun save(ctx:Context,id:String,line:String,file:String,approved:Boolean){
        if(file.isNotBlank()&&!file.matches(Regex("[0-9a-f]{64}\\.jpg")))return
        val k=key(id,line)
        val p=photos(ctx)
        if(!approved && file.isNotEmpty() && p.getBoolean("ok$k",false) && photo(ctx,id,line,true)!=null)return
        p.edit().putString(k,file).putBoolean("ok$k",approved && file.isNotEmpty()).apply()
    }
    fun photo(ctx:Context,id:String,line:String,approved:Boolean):File?{
        val k=key(id,line)
        val p=photos(ctx)
        if(approved && !p.getBoolean("ok$k",false))return null
        val name=p.getString(k,null) ?: return null
        if(!name.matches(Regex("[0-9a-f]{64}\\.jpg")))return null
        return File(album(ctx,id),name).takeIf{it.isFile && it.length() in 1L..5000000L}
    }
    fun manual(d:Desk,chat:String,history:List<Msg>):Boolean{
        val sent=d.str("autoIds:$chat").split(',').toSet()
        return history.any{it.mine && (it.serverId<=0L || it.serverId.toString() !in sent)}
    }
    fun record(d:Desk,chat:String,history:List<Msg>,after:Long,body:String,photo:Boolean){
        val replies=history.filter{it.mine && it.serverId>after}
        if(replies.size!=1)return
        val msg=replies.single()
        if(msg.text!=body && !(photo && msg.text=="🖼"))return
        d.set("autoIds:$chat",(d.str("autoIds:$chat").split(',').filter{it.isNotEmpty()}+msg.serverId.toString()).takeLast(60).joinToString(","))
    }
}
