package com.sada.note.ui

import android.content.Context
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
                    Small("Сверьте аккаунт в игре. SadaNote хранит только отметки. Все изменения и ввод кодов выполняются вручную в PUBG MOBILE.")
                    if(!a.phone && !a.mail) Small("Номер и почта в карточке не отмечены. Проверьте привязки перед началом.")
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(c.surfaceHigh)){
                        Box(Modifier.fillMaxWidth(done.toFloat()/steps.size).height(5.dp).background(c.sold))
                    }
                    steps.forEachIndexed { i,label ->
                        Text((if(i<done)"✓  " else "${i+1}.  ")+label,
                            color=when {i<done->c.sold;i==done->c.accent;else->c.textSecondary},
                            style=if(i==done)Cinema.type.title else Cinema.type.body)
                    }
                    if(done<steps.size) {
                        AccentButton("Открыть PUBG MOBILE",CinemaIcons.Gamepad,{
                            val launch=ctx.packageManager.getLaunchIntentForPackage("com.tencent.ig")
                            if(launch==null) toast(ctx,"Глобальная версия не найдена. Откройте игру вручную.")
                            else runCatching { ctx.startActivity(launch) }.onFailure { toast(ctx,"Откройте игру вручную") }
                        },Modifier.fillMaxWidth())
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
