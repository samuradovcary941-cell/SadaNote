package com.sada.note
import com.sada.note.funpay.FunPayHub

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import com.sada.note.funpay.FunPayService

class ChatWidget:AppWidgetProvider(){
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){ draw(context) }
    companion object {
        @Synchronized fun publish(ctx:Context,profile:String,count:Int,last:com.sada.note.funpay.ChatItem?){
            if(profile!=ctx.getSharedPreferences("funpay",0).getString("active","")) return
            ctx.getSharedPreferences("chat_widget",0).edit().putString("owner",profile)
                .putString("last",if(last!=null && com.sada.note.funpay.Desk(ctx,profile).on("preview")) last.name+" · "+last.text.take(55) else "").putInt("count",count).putLong("time",System.currentTimeMillis()).apply()
            draw(ctx)
        }
        fun draw(ctx:Context){
            val manager=AppWidgetManager.getInstance(ctx) ?: return
            val ids=manager.getAppWidgetIds(ComponentName(ctx,ChatWidget::class.java))
            if(ids.isEmpty()) return
            val active=ctx.getSharedPreferences("funpay",0).getString("active","")
            val p=ctx.getSharedPreferences("chat_widget",0)
            val v=RemoteViews(ctx.packageName,R.layout.sada_chats)
            if(!active.isNullOrEmpty() && active==p.getString("owner","")){
                val time=java.text.SimpleDateFormat("dd.MM · HH:mm",java.util.Locale.getDefault()).format(java.util.Date(p.getLong("time",0)))
                v.setTextViewText(R.id.chat_count,"Непрочитанных: "+p.getInt("count",0))
                v.setTextViewText(R.id.chat_sync,"Обновлено $time")
            } else {
                v.setTextViewText(R.id.chat_count,"Открыть чаты")
                v.setTextViewText(R.id.chat_sync,"Нажмите для обновления")
            }
            val d=com.sada.note.funpay.Desk(ctx,active.orEmpty())
            val sold=com.sada.note.data.Store.get(ctx).accounts.filter{it.status==com.sada.note.data.Status.Sold && it.dSold==com.sada.note.data.today()}
            val total=if(d.on("private")) "•••" else com.sada.note.data.money(sold.sumOf{com.sada.note.data.Store.get(ctx).money.profit(it)})+" $"
            val next=FunPayHub.get(ctx).raiseUntil.values.filter{it>System.currentTimeMillis()}.minOrNull()
            val timer=next?.let{java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(java.util.Date(it))} ?: "—"
            v.setTextViewText(R.id.desk_today,"Прибыль $total  ·  Продаж ${sold.size}")
            v.setTextViewText(R.id.raise_time,"Ближайшее поднятие  ·  $timer")
            v.setTextViewText(R.id.desk_last,if(!d.on("private") && d.on("preview") && active==p.getString("owner","")) p.getString("last","") else "")
            val i=Intent(ctx,MainActivity::class.java).putExtra(FunPayService.EXTRA_CHAT_ID,"")
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            v.setOnClickPendingIntent(R.id.chat_panel,PendingIntent.getActivity(ctx,901,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            manager.updateAppWidget(ids,v)
        }
    }
}
