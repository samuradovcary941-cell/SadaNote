package com.sada.note.ui
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.sync.withLock
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.sada.note.data.*
import com.sada.note.funpay.*
import com.sada.note.theme.Cinema
import kotlinx.coroutines.*

@Composable internal fun desk(profile:String):Desk{
    val ctx=LocalContext.current.applicationContext
    return remember(profile){Desk(ctx,profile)}
}
@Composable internal fun Small(s:String)=Text(s,style=Cinema.type.caption,color=Cinema.colors.textSecondary)
@Composable internal fun Head(s:String)=Text(s,style=Cinema.type.title,color=Cinema.colors.text)
internal object Privacy { var hidden by mutableStateOf(false) }
@Composable internal fun SalesHome(go:(Int)->Unit,expanded:Boolean){
    val fp=LocalFunPay.current
    val d=desk(fp.activeId)
    val store=LocalStore.current
    val list=store.accounts.filter{it.status==Status.Sold}
    var open by remember{mutableStateOf(false)}
    var hidden by remember(d){mutableStateOf(d.on("private"))}
    SideEffect{Privacy.hidden=hidden}
    val month=java.time.YearMonth.now().toString()
    val total=list.filter{it.dSold.startsWith(month)}.sumOf{store.money.profit(it)}
    val c=Cinema.colors
    val t=Cinema.type
    var stats by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val soldMonth=list.count { it.dSold.startsWith(month) }
    val shape=RoundedCornerShape(20.dp)
    var customize by remember { mutableStateOf(false) }
    var order by remember(d){ mutableStateOf(d.str("layout","012").filter{it in "012"}.toList().distinct()) }
    val black=com.sada.note.theme.amoled
    if(expanded && customize) SurfaceCard {
        Head("Главный экран")
        SwitchRow(null,"AMOLED","Чёрный фон",black.value){
            black.value=!black.value
            d.ctx.getSharedPreferences("screen",0).edit().putBoolean("black",black.value).apply()
        }
        fun save(v:List<Char>){order=v;d.set("layout",v.joinToString(""))}
        (order+"012".filter{it !in order}.toList()).forEach { k->
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(listOf("Прибыль","Действия","Статистика")[k-'0'],Modifier.weight(1f),color=c.text)
                val i=order.indexOf(k)
                if(i>0) MiniAction("↑",null,false){save(order.toMutableList().apply{add(i-1,removeAt(i))})}
                if(i>=0 && i<order.lastIndex) MiniAction("↓",null,false){save(order.toMutableList().apply{add(i+1,removeAt(i))})}
                MiniAction(if(i<0)"+" else "−",null,i<0){save(if(i<0)order+k else order-k)}
            }
        }
        MiniAction("Готово",null,true){customize=false}
    }
    order.filter{expanded || it=='0'}.forEach { block->key(block){ when(block){
    '0'->Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(
        listOf(Color(0xFF233A68), Color(0xFF142642), Color(0xFF123B43))
    )).padding(horizontal=16.dp,vertical=12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)){
                Text("Прибыль за месяц",style=t.caption,color=Color(0xFFC6D8F6))
                Text(if(hidden)"•••• $" else money(total)+" $",style=t.headline,
                    color=if(total<0 && !hidden) Color(0xFFFFBBAF) else Color.White)
            }
            IconCircle(if(hidden) CinemaIcons.Eye else CinemaIcons.EyeOff,
                if(hidden)"Показать суммы" else "Скрыть суммы",{
                    hidden=!hidden;Privacy.hidden=hidden;d.flag("private",hidden);com.sada.note.ChatWidget.draw(d.ctx)
                },size=42.dp,tint=Color.White)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Text("Продано за месяц  $soldMonth", style=t.caption,color=Color(0xFF95EBD5),modifier=Modifier.weight(1f))
            Text("В продаже  "+store.accounts.count{it.status==Status.Listed},style=t.caption,color=Color.White)
        }
    }
    '1'->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf("Поднять" to CinemaIcons.Upload,"Цены" to CinemaIcons.Swap,
            "Чаты" to CinemaIcons.Chat,"Ответы" to CinemaIcons.Bolt).forEachIndexed { i,(label,icon) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(c.surface)
                .clickable { go(listOf(2,3,1,5)[i]) }.padding(vertical=9.dp),
                horizontalAlignment=Alignment.CenterHorizontally){
                Icon(icon,null,tint=c.accent,modifier=Modifier.size(21.dp))
                Spacer(Modifier.height(4.dp))
                Text(if(i==2 && fp.chats!=null && fp.unread>0) "Чаты · "+fp.unread else label,
                    style=t.label,color=c.text,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
    '2'->if(!hidden) {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            SoftButton(if(stats)"Свернуть" else "Статистика",CinemaIcons.Chart,{stats=!stats;open=false},Modifier.weight(1f))
            SoftButton(if(open)"Свернуть" else "Журнал",CinemaIcons.Calendar,{open=!open;stats=false},Modifier.weight(1f))
        }
        androidx.compose.animation.AnimatedVisibility(stats){ SummaryCard({go(2)},Modifier.fillMaxWidth()) }
        if(open){
            var events by remember(d){mutableStateOf(d.str("events"))}
            LaunchedEffect(d){while(true){events=d.str("events");delay(5000)}}
            SurfaceCard { Small(events.lines().take(100).joinToString("\n").ifBlank{"Пока нет событий"}) }
        }
    }

    else->Unit
    };Unit } }
    if(expanded && !customize) MiniAction("Настроить экран",null,false){customize=true}
}

@Composable internal fun VaultTools(){
    val ctx=LocalContext.current
    val store=LocalStore.current
    val p=ctx.getSharedPreferences("cloud",0)
    var ask by remember{mutableStateOf(false)}
    var key by remember{mutableStateOf("")}
    var status by remember{mutableStateOf("")}
    var enabled by remember{mutableStateOf(p.contains("uri"))}
    LaunchedEffect(enabled){while(enabled){status=p.getString("status","Ожидается запись").orEmpty();delay(3000)}}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null && key.isNotBlank()) runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            SecureStore.setCloud(ctx,key)
            p.edit().putString("uri",uri.toString()).remove("status").apply()
            enabled=true;CloudCopy.schedule(ctx.applicationContext,store)
        }.onFailure{toast(ctx,"Не удалось подключить файл")}
        key=""
    }
    SurfaceCard {
        Head("Автокопия · Google Drive или файл")
        Small("Аккаунты, курсы и словарь. Выберите новый файл в Drive и сохраните пароль для восстановления. Запись после изменений.")
        if(enabled) Small(status)
        SoftButton(if(enabled)"Отключить копирование" else "Выбрать файл",null,{
            if(enabled){p.edit().clear().apply();SecureStore.setCloud(ctx,null);enabled=false}
            else ask=true
        },Modifier.fillMaxWidth())
        Head("Корзина · "+store.trash.size)
        store.trash.forEach{a->MiniAction("Восстановить №"+a.num,null,false){store.recover(a)}}
    }
    if(ask) NewPasswordDialog(onDismiss={ask=false},onConfirm={
        ask=false;key=it;picker.launch("SadaNote-auto.json")
    })
}

@Composable internal fun AwayOptions(profile:String)=key(profile){
    val d=desk(profile)
    var hours by remember{mutableStateOf(d.on("hours"))}
    var from by remember{mutableStateOf(d.str("from","23"))}
    var to by remember{mutableStateOf(d.str("to","9"))}
    var seconds by remember{mutableStateOf(d.str("delay","15"))}
    var custom by remember{mutableStateOf(d.on("custom"))}
    SurfaceCard {
        Head("Ответы по инвентарю")
        var mode by remember{mutableStateOf(d.str("stockMode",InventoryReply.modes[1]))}
        SelectField("Режим",mode,InventoryReply.modes,{mode=it;d.set("stockMode",it)})
        Small("В чате привяжите аккаунт. Ответы берутся из сохранённых предметов и параметров. Уровни не подтверждают эффекты.")
        if(mode==InventoryReply.modes[2]){
            Small("Для отправки включите «Меня нет на месте» и фоновую работу. Только для лотов в продаже с подтверждённой в чате привязкой. Ваш ответ выключает бота в этом чате.")
            var proof by remember{mutableStateOf(d.on("stockProof"))}
            SwitchRow(null,"Фото по просьбе покупателя","Только заранее одобренные вами скриншоты",proof){proof=!proof;d.flag("stockProof",proof)}
        }
        Spacer(Modifier.height(10.dp))
        Head("Правила отсутствия")
        var preview by remember{mutableStateOf(d.on("preview"))}
        SwitchRow(null,"Сообщение на виджете","Показывать ник и текст после синхронизации",preview){preview=!preview;d.flag("preview",preview);com.sada.note.ChatWidget.draw(d.ctx)}
        SwitchRow(null,"По расписанию","Часы телефона · с $from до $to",hours){hours=!hours;d.flag("hours",hours)}
        if(hours) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            val opts=(0..23).map{it.toString()}
            SelectField("С",from,opts,{from=it;d.set("from",it)},Modifier.weight(1f))
            SelectField("До",to,opts,{to=it;d.set("to",it)},Modifier.weight(1f))
        }
        SelectField("Задержка, секунд",seconds,listOf("0","5","15","30","60"),{seconds=it;d.set("delay",it)})
        SwitchRow(null,"Отправлять мой шаблон","Первый подходящий по ключевым словам. Иначе текст отсутствия.",custom){custom=!custom;d.flag("custom",custom)}
        Small("Нужны включённый автоответчик и фоновая работа. Одинаковые часы означают весь день.")
    }
}

@Composable internal fun ChatTools(d:Desk,chat:String,latest:String,draft:String,insert:(String)->Unit,refresh:suspend ()->Unit)=key(chat,d){
    val scope=rememberCoroutineScope()
    val fp=LocalFunPay.current
    var pin by remember{mutableStateOf(d.on("pin$chat"))}
    var mute by remember{mutableStateOf(d.on("mute$chat"))}
    var edit by remember{mutableStateOf(false)}
    var photo by remember{mutableStateOf<android.net.Uri?>(null)}
    var result by remember{mutableStateOf("")}
    var translating by remember{mutableStateOf("")}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){photo=it}
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        val store=LocalStore.current
        InventoryTools(d.id,chat,store.links[chat]?.let(store::account))
        MiniAction(if(pin)"★ Открепить" else "Закрепить",null,pin){pin=!pin;d.flag("pin$chat",pin)}
        MiniAction(if(mute)"Разрешить автоответ" else "Без автоответа",null,mute){mute=!mute;d.flag("mute$chat",mute)}
        MiniAction("Фото",CinemaIcons.Camera,false){pick.launch("image/*")}
        MiniAction(if(draft.isBlank())"Перевести" else "Перевести черновик",CinemaIcons.Translate,false){translating=draft.ifBlank{latest}}
    }
    if(result.isNotEmpty()) Row(Modifier.fillMaxWidth()){
        Text(result,modifier=Modifier.weight(1f).heightIn(max=85.dp).verticalScroll(rememberScrollState()),color=Cinema.colors.text)
        MiniAction("Вставить",null,false){insert(result);result=""}
        MiniAction("×",null,false){result=""}
    }
    if(translating.isNotEmpty()) ConfirmDialog("Перевод RU ↔ EN","Перевести","Отмена",{
        val source=translating;translating=""
        scope.launch {runCatching { Translate.chat(source) }.onSuccess{result=it}.onFailure{toast(d.ctx,"Не удалось перевести")}}
    },{translating=""},message="Передать этот текст Google Translate? Не отправляйте пароли.\n"+translating.take(140))
    photo?.let { uri->
        ConfirmDialog("Отправить выбранное фото?","Отправить","Отмена",{
            photo=null
            scope.launch{
                runCatching{
                    val bytes=withContext(Dispatchers.IO){
                        val opt=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                        d.ctx.contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opt)}
                        require(opt.outWidth>0 && opt.outHeight>0)
                        opt.inJustDecodeBounds=false
                        while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>1800) opt.inSampleSize=opt.inSampleSize.coerceAtLeast(1)*2
                        val bitmap=checkNotNull(d.ctx.contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opt)})
                        java.io.ByteArrayOutputStream().apply{bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,88,this)}.toByteArray()
                    }
                    AwayReply.gate(d.id,chat).withLock {
                        fp.ready(d.id).sendMessage(chat,"",bytes)
                        AwayReply.markHandled(d.ctx,d.id,chat)
                        Waiting.update(d.ctx,d.id,chat,false)
                    }
                    refresh()
                }.onFailure{toast(d.ctx,"Фото не подтверждено. Проверьте чат.")}
            }
        },{photo=null})
    }
}
