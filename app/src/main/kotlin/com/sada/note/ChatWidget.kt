package com.sada.note

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import com.sada.note.funpay.FunPayService

class ChatWidget:AppWidgetProvider(){
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){ draw(context) }
    companion object {
        @Synchronized fun publish(ctx:Context,profile:String,count:Int){
            if(profile!=ctx.getSharedPreferences("funpay",0).getString("active","")) return
            ctx.getSharedPreferences("chat_widget",0).edit().putString("owner",profile)
                .putInt("count",count).putLong("time",System.currentTimeMillis()).apply()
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
            val i=Intent(ctx,MainActivity::class.java).putExtra(FunPayService.EXTRA_CHAT_ID,"")
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            v.setOnClickPendingIntent(R.id.chat_panel,PendingIntent.getActivity(ctx,901,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            manager.updateAppWidget(ids,v)
        }
    }
}
