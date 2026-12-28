package com.sada.note.ui
import kotlinx.coroutines.sync.withLock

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
@Composable internal fun SalesHome(go:(Int)->Unit,new:()->Unit){
    val fp=LocalFunPay.current
    val d=desk(fp.activeId)
    val store=LocalStore.current
    val list=store.accounts.filter{it.status==Status.Sold}
    var open by remember{mutableStateOf(false)}
    var hidden by remember(d){mutableStateOf(d.on("private"))}
    SideEffect{Privacy.hidden=hidden}
    val month=java.time.YearMonth.now().toString()
    val total=list.filter{it.dSold.startsWith(month)}.sumOf{store.money.profit(it)}
    SurfaceCard {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            Head(if(hidden) "Прибыль скрыта" else "Месяц · "+money(total)+" $")
            MiniAction(if(hidden)"Показать" else "Скрыть",null,false){
                hidden=!hidden;Privacy.hidden=hidden;d.flag("private",hidden);com.sada.note.ChatWidget.draw(d.ctx)
            }
        }
        Small("Продано: ${list.size}  ·  В продаже: ${store.accounts.count{it.status==Status.Listed}}  ·  Чаты: ${if(fp.chats==null) "—" else fp.unread}")
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            MiniAction("Поднять",null,true){go(2)}
            MiniAction("Цены",null,false){go(3)}
            MiniAction("Чаты",null,false){go(1)}
            MiniAction("Автоответ",null,false){go(5)}
            MiniAction("+ Лот",null,false,new)
        }
        var events by remember(d){mutableStateOf(d.str("events"))}
        LaunchedEffect(d){while(true){events=d.str("events");delay(5000)}}
        MiniAction(if(open)"Свернуть" else "Журнал действий",null,false){open=!open}
        if(!hidden) Small(events.lines().take(if(open)100 else 2).joinToString("\n").ifBlank{"Пока нет событий"})
    }
    if(!hidden) SummaryCard({go(2)},Modifier.fillMaxWidth())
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
    var note by remember{mutableStateOf(d.str("note$chat"))}
    var edit by remember{mutableStateOf(false)}
    var photo by remember{mutableStateOf<android.net.Uri?>(null)}
    var result by remember{mutableStateOf("")}
    var translating by remember{mutableStateOf("")}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){photo=it}
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        MiniAction(if(pin)"★ Открепить" else "Закрепить",null,pin){pin=!pin;d.flag("pin$chat",pin)}
        MiniAction(if(note.isEmpty())"Заметка" else "Есть заметка",null,false){edit=!edit}
        MiniAction(if(mute)"Разрешить автоответ" else "Без автоответа",null,mute){mute=!mute;d.flag("mute$chat",mute)}
        MiniAction("Фото",null,false){pick.launch("image/*")}
        MiniAction(if(draft.isBlank())"Перевести" else "Перевести черновик",null,false){translating=draft.ifBlank{latest}}
    }
    if(edit) SadaField(note,{note=it;d.set("note$chat",it)},Modifier.fillMaxWidth(),label="Личная заметка",singleLine=false)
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
