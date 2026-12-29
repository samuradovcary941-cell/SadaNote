package com.sada.note.ui

import android.content.Context
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.megatransition.core.ui.bouncyClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sada.note.data.Account
import com.sada.note.theme.Cinema
import androidx.compose.ui.platform.LocalContext

private fun reviewSteps(a:Account) = buildList<String> {
    add("Вход в нужный аккаунт")
    if(a.social){
        add("Проверка привязанных соцсетей")
        add("Повторная проверка входа")
    }
    if(a.phone) add("Номер телефона")
    if(a.mail) add("Электронная почта")
    add("Итоговая проверка доступа")
}

@Composable
internal fun AccessReview(a:Account, saved:Boolean) {
    val ctx=LocalContext.current
    val c=Cinema.colors
    val prefs=remember(ctx){ctx.getSharedPreferences("access_review_v1",Context.MODE_PRIVATE)}
    val steps=reviewSteps(a)
    val signature="${a.social}:${a.phone}:${a.mail}"
    val storedKey="review:"+a.id
    var done by remember(a.id,signature,saved) {
        val value=prefs.getString(storedKey,null).orEmpty()
        mutableIntStateOf(if(saved && value.startsWith("$signature/"))
            value.substringAfter('/').toIntOrNull()?.coerceIn(0,steps.size) ?: 0 else 0)
    }
    var expanded by rememberSaveable(a.id) { mutableStateOf(false) }
    var reset by remember(a.id,signature,saved) { mutableStateOf(false) }
    fun record(n:Int){
        if(!saved) return
        done=n.coerceIn(0,steps.size)
        if(done==0) prefs.edit().remove(storedKey).apply()
        else prefs.edit().putString(storedKey,"$signature/$done").apply()
    }
    SurfaceCard {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Head("Проверка доступа")
                Small(when {
                    !saved -> "Сначала сохраните карточку"
                    done==steps.size -> "Все этапы отмечены"
                    else -> "${done+1} из ${steps.size} · "+steps[done]
                })
            }
            Spacer(Modifier.width(8.dp))
            MiniAction(if(expanded)"Свернуть" else "Открыть",null,false){expanded=!expanded}
        }
        AnimatedVisibility(expanded){
            Column(Modifier.fillMaxWidth().padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                if(!saved) {
                    Small("Проверьте привязки в разделе «Основное», сохраните и снова откройте карточку. При изменении привязок список этапов обновится.")
                } else {
                    if(a.uid.isNotBlank()) Head("UID · "+a.uid)
                    Small("Сверьте аккаунт в игре. SadaNote хранит только отметки. Все изменения и ввод кодов выполняются вручную в игре.")
                    if(!a.phone && !a.mail) Small("Номер и почта в карточке не отмечены. Проверьте привязки перед началом.")
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(c.surfaceHigh)){
                        Box(Modifier.fillMaxWidth(done.toFloat()/steps.size).height(5.dp).background(c.sold))
                    }
                    steps.forEachIndexed { i,label ->
                        Text((if(i<done)"✓  " else "${i+1}.  ")+label,
                            color=when {i<done->c.sold;i==done->c.accent;else->c.textSecondary},
                            style=if(i==done)Cinema.type.title else Cinema.type.body)
                    }
                    GameLauncher()
                    if(done<steps.size) {
                        SoftButton("Отметить этап выполненным",CinemaIcons.Check,{record(done+1)},Modifier.fillMaxWidth())
                    } else Small("Все отметки сделаны вручную. Приложение не проверяет изменения в игре.")
                    if(done>0) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        MiniAction("Вернуть этап",null,false){record(done-1)}
                        MiniAction("Сбросить",null,false){reset=true}
                    }
                }
            }
        }
    }
    if(reset) ConfirmDialog("Сбросить отметки?","Сбросить","Отмена",{record(0);reset=false},{reset=false},
        message="Будут очищены только отметки проверки для этой карточки.")
}

private data class GameEntry(val label:String,val component:ComponentName){
    val search=(label+" "+component.packageName).lowercase()
    val rank=when{
        "flash" in search && "pubg" in search -> 0
        "flash" in search -> 1
        "pubg" in search || "battle" in search || "пабг" in search -> 2
        else -> 3
    }
}

@Suppress("DEPRECATION")
private fun launcherEntries(ctx:Context):List<GameEntry>{
    val pm=ctx.packageManager
    val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent,0).mapNotNull{entry->
        val a=entry.activityInfo ?: return@mapNotNull null
        if(!a.exported || a.packageName==ctx.packageName)return@mapNotNull null
        val title=runCatching{entry.loadLabel(pm).toString().trim()}.getOrNull().orEmpty()
        GameEntry(title.ifEmpty{a.packageName},ComponentName(a.packageName,a.name))
    }.distinctBy{it.component}.sortedWith(compareBy<GameEntry>{it.rank}.thenBy{it.label.lowercase()})
}

@Composable
private fun GameLauncher(){
    val ctx=LocalContext.current
    val prefs=remember(ctx){ctx.getSharedPreferences("access_review_v1",Context.MODE_PRIVATE)}
    var saved by remember{mutableStateOf(prefs.getString("gameComponent","").orEmpty())}
    var label by remember{mutableStateOf(prefs.getString("gameLabel","").orEmpty())}
    var picking by remember{mutableStateOf(false)}
    fun launch(component:ComponentName,title:String){
        val intent=Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try{
            ctx.startActivity(intent)
            saved=component.flattenToString()
            label=title
            prefs.edit().putString("gameComponent",saved).putString("gameLabel",title).apply()
            picking=false
        }catch(_:Exception){
            if(saved==component.flattenToString()){
                prefs.edit().remove("gameComponent").remove("gameLabel").apply()
                saved="";label=""
            }
            toast(ctx,"Не удалось открыть игру. Выберите приложение заново.")
            picking=true
        }
    }
    AccentButton(if(saved.isEmpty())"Выбрать игру" else "Открыть "+label.take(24),CinemaIcons.Gamepad,{
        val current=ComponentName.unflattenFromString(saved)
        if(current==null)picking=true else launch(current,label)
    },Modifier.fillMaxWidth())
    if(saved.isNotEmpty())MiniAction("Сменить игру",CinemaIcons.Swap,false){picking=true}
    if(picking){
        var query by remember{mutableStateOf("")}
        val entries by produceState<List<GameEntry>?>(null,ctx){
            value=withContext(Dispatchers.IO){runCatching{launcherEntries(ctx)}.getOrDefault(emptyList())}
        }
        val c=Cinema.colors
        SadaDialog("Выбрать игру",{picking=false},content={
            Small("Нажмите на PUBG Flash, чтобы открыть и запомнить её для всех аккаунтов.")
            Spacer(Modifier.height(8.dp))
            SadaField(query,{query=it},Modifier.fillMaxWidth(),placeholder="Название или пакет")
            val list=entries
            if(list==null)Small("Ищу приложения…")
            else {
                val filtered=remember(list,query){list.filter{it.search.contains(query.trim().lowercase())}}
                if(filtered.isEmpty())Small("Ничего не найдено. Проверьте название и профиль Android.")
                LazyColumn(Modifier.fillMaxWidth().weight(1f,fill=false).heightIn(max=360.dp)){
                    items(filtered,key={it.component.flattenToString()}){game->
                        Column(Modifier.fillMaxWidth().bouncyClickable{launch(game.component,game.label)}.padding(vertical=10.dp)){
                            Text(game.label,style=Cinema.type.label,color=if(game.rank==0)c.accent else c.text,maxLines=2)
                            Small(game.component.packageName)
                        }
                    }
                }
            }
        }){SoftButton("Отмена",null,{picking=false},Modifier.fillMaxWidth())}
    }
}
