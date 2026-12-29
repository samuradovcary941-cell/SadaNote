package com.sada.note.ui

import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.net.Uri
import android.provider.Settings
import android.view.*
import android.widget.TextView
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.sada.note.funpay.*
import com.sada.note.data.Translate
import com.sada.note.MainActivity
import org.json.JSONObject
import kotlinx.coroutines.launch

private fun alarmIntent(ctx:Context,profile:String,chat:String,order:String)=PendingIntent.getBroadcast(ctx,0,
    Intent(ctx,OrderAlarm::class.java).setData(Uri.Builder().scheme("sada").authority("order").appendPath(profile).appendPath(chat).appendPath(order).build()),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

class OrderAlarm:BroadcastReceiver(){
    override fun onReceive(ctx:Context,intent:Intent){
        val (profile,chat,id)=intent.data?.pathSegments?.takeIf{it.size==3} ?: return
        val d=Desk(ctx,profile)
        if(d.on("done:$chat:$id"))return
        val mgr=ctx.getSystemService(NotificationManager::class.java) ?: return
        mgr.createNotificationChannel(NotificationChannel("orders","Открытые заказы",NotificationManager.IMPORTANCE_DEFAULT))
        val open=Intent(ctx,MainActivity::class.java)
        if(ctx.getSharedPreferences("funpay",0).getString("active","")==profile)open.putExtra(FunPayService.EXTRA_CHAT_ID,chat)
        val n=Notification.Builder(ctx,"orders").setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Проверьте заказ №$id").setContentText("Заказ ещё не отмечен завершённым")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(ctx,intent.data.hashCode(),open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
        runCatching{mgr.notify("$profile:$chat:$id",1,n)}
    }
}

private object OrderWindow {
    private var close:(()->Unit)?=null
    fun hide(){close?.invoke()}
    fun show(ctx:Context,body:String){
        if(!Settings.canDrawOverlays(ctx)){
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        hide()
        val app=ctx.applicationContext
        val wm=app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val density=ctx.resources.displayMetrics.density
        val params=WindowManager.LayoutParams((214*density).toInt(),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_SECURE,PixelFormat.TRANSLUCENT)
        params.gravity=Gravity.TOP or Gravity.LEFT
        params.y=(88*density).toInt()
        val pad=(12*density).toInt()
        val view=TextView(app).apply{
            background=android.graphics.drawable.GradientDrawable().apply{setColor(0xED122137.toInt());cornerRadius=pad.toFloat()}
            setPadding(pad,pad,pad,pad)
            setTextColor(-1);textSize=14f;maxLines=7
            text="✕  Закрыть  ·  15 мин\n"+body.take(180)
            setOnClickListener{hide()}
        }
        var x=0f;var y=0f;var moved=false
        view.setOnTouchListener{v,e->
            when(e.action){
                MotionEvent.ACTION_DOWN->{x=e.rawX-params.x;y=e.rawY-params.y;moved=false}
                MotionEvent.ACTION_MOVE->{
                    if(kotlin.math.abs(e.rawX-x-params.x)+kotlin.math.abs(e.rawY-y-params.y)>8 || moved){
                        moved=true;params.x=(e.rawX-x).toInt();params.y=(e.rawY-y).toInt()
                        wm.updateViewLayout(v,params)
                    }
                }
                MotionEvent.ACTION_UP->if(!moved)v.performClick()
            }
            true
        }
        wm.addView(view,params)
        val timeout=Runnable{hide()}
        close={close=null;view.removeCallbacks(timeout);runCatching{wm.removeView(view)}}
        view.postDelayed(timeout,900000)
    }
}

@Composable internal fun BuyerPanel(d:Desk,chat:String,name:String,product:ChatContext?,messages:List<Msg>,price:Double?,insert:(String)->Unit)=key(d,chat){
    var open by remember{mutableStateOf(false)}
    val ctx=d.ctx
    val history=remember{JSONObject(d.str("orders:$chat","{}"))}
    var orders by remember{mutableStateOf(history.keys().asSequence().toList().reversed())}
    LaunchedEffect(product){
        product?.orders?.forEach { history.put(it.id,it.title.ifBlank{history.optString(it.id)}) }
        orders=history.keys().asSequence().toList().reversed()
        d.set("orders:$chat",history.toString())
    }
    MiniAction("Покупатель · заказы и шаблоны",null,false){open=true}
    if(open) Dialog(onDismissRequest={open=false}){
        SurfaceCard {
            Column(Modifier.heightIn(max=510.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Head(name.ifBlank{chat})
                var note by remember{mutableStateOf(d.str("note$chat"))}
                SadaField(note,{note=it;d.set("note$chat",it)},Modifier.fillMaxWidth(),label="Личная заметка",singleLine=false)
                var order by remember(orders){mutableStateOf(orders.firstOrNull().orEmpty())}
                var done by remember(order){mutableStateOf(d.on("done:$chat:$order"))}
                val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){toast(ctx,if(it)"Выберите время" else "Уведомления выключены")}
                if(orders.isEmpty())Small("В переписке нет заказов")
                else {
                    Head("Заказы · статус на устройстве")
                    orders.forEach{ id->
                        MiniAction("№$id "+history.optString(id).take(18),null,id==order){order=id}
                    }
                    val alarm=ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    SwitchRow(null,"Завершён","№$order",done){
                        done=!done;d.flag("done:$chat:$order",done);OrderWindow.hide()
                        if(done){
                            alarm.cancel(alarmIntent(ctx,d.id,chat,order))
                            ctx.getSystemService(NotificationManager::class.java)?.cancel("${d.id}:$chat:$order",1)
                        }
                    }
                    if(!done){
                        Small("Напомнить один раз через")
                        Row{ listOf(15,60,180).forEach{mins->
                            MiniAction("$mins м",null,false){
                                if(android.os.Build.VERSION.SDK_INT>=33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)
                                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                else runCatching {
                                    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+60000L*mins,alarmIntent(ctx,d.id,chat,order))
                                    toast(ctx,"Напоминание через $mins мин")
                                }.onFailure{toast(ctx,"Не удалось установить напоминание")}
                            }
                        }}
                    }
                }
                Small("Окно показывает заметку поверх других приложений. Не пишите в ней пароли и коды.")
                MiniAction("Показать поверх игры",null,false){
                    runCatching{OrderWindow.show(ctx,(if(order.isEmpty())"Заметка" else "№$order · "+if(done)"Завершён" else "В работе")+"\n"+note)}
                        .onFailure{toast(ctx,"Не удалось открыть окно")}
                }
                Head("Быстрые ответы")
                var slot by remember{mutableIntStateOf(1)}
                Row{(1..5).forEach{i->MiniAction("$i",null,slot==i){slot=i}}}
                var raw by remember(slot){mutableStateOf(d.str("template:$slot",if(slot==1)"Здравствуйте, {имя}!" else ""))}
                SadaField(raw,{raw=it;d.set("template:$slot",it)},Modifier.fillMaxWidth(),label="Шаблон $slot",singleLine=false)
                val vars=mapOf("{имя}" to name,"{заказ}" to order,"{товар}" to history.optString(order).ifBlank{product?.viewing?.title.orEmpty()},"{цена}" to price?.toString().orEmpty())
                Row(Modifier.horizontalScroll(rememberScrollState())){vars.keys.forEach{k->MiniAction(k,null,false){raw+=k;d.set("template:$slot",raw)}}}
                val rendered=Regex("""\{(имя|заказ|товар|цена)\}""").replace(raw){vars[it.value]?.ifBlank{it.value} ?: it.value}
                Small(rendered)
                MiniAction("Вставить в чат",null,true){if(rendered.isNotBlank()){insert(rendered);open=false}}
                Head("Последние обращения")
                val scope=rememberCoroutineScope()
                var request by remember{mutableStateOf("")}
                var translated by remember{mutableStateOf("")}
                if(translated.isNotEmpty())Small(translated)
                messages.filter{!it.mine && (it.authorId ?: 0)>0 && it.text.isNotBlank()}.takeLast(20).reversed().forEach{m->
                    Small(m.text)
                    MiniAction("Перевести",null,false){request=m.text}
                }
                if(request.isNotBlank())ConfirmDialog("Передать текст Google Translate?","Перевести","Отмена",{
                    val src=request;request="";translated="Перевожу…"
                    scope.launch{translated=runCatching{Translate.chat(src)}.getOrDefault("Ошибка перевода")}
                },{request=""},message=request.take(160))
            }
            MiniAction("Закрыть",null,false){open=false}
        }
    }
}
