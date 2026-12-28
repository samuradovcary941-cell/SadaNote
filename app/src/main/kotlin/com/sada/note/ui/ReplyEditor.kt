package com.sada.note.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sada.note.theme.Cinema
import org.json.JSONArray
import org.json.JSONObject

private data class Rule(val keys:String,val body:String)
private fun rules(raw:String) = runCatching {
    val a=JSONArray(raw)
    List(a.length()){ i -> val o=a.getJSONObject(i); Rule(o.getString("k"),o.getString("b")) }
}.getOrDefault(emptyList())

internal fun suggestions(raw:String,message:String,name:String,manual:Boolean=true):List<String> {
    val matched=rules(raw).filter { r -> r.keys.split(',').any {
        val k=it.trim()
        k.isNotEmpty() && (k=="*" || message.contains(k,true))
    }}.sortedBy { it.keys.trim()=="*" }.map { it.body.replace("{имя}",name) }
    return matched.distinct().ifEmpty { if(manual) replyIdeas(message) else emptyList() }
}

@Composable
internal fun ReplyEditor(profile:String) = key(profile) {
    val prefs=LocalContext.current.getSharedPreferences("ideas",0)
    var list by remember { mutableStateOf(rules(prefs.getString(profile,"[]")!!)) }
    var index by rememberSaveable { mutableStateOf(-1) }
    var words by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    fun save(next:List<Rule>){
        val arr=JSONArray()
        next.forEach { arr.put(JSONObject().put("k",it.keys).put("b",it.body)) }
        prefs.edit().putString(profile,arr.toString()).apply()
        list=next
        index=-1; words=""; body=""
    }
    val t=Cinema.type
    val c=Cinema.colors
    SurfaceCard(Modifier.animateContentSize()) {
        Text("Мои ответы",style=t.title,color=c.text)
        Text("Через запятую укажите слова или * для всех сообщений. {имя} подставит ник. Автоотправка включается отдельно.",style=t.caption,color=c.textSecondary)
        list.forEachIndexed { i,r ->
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.keys,style=t.label,color=c.accent,maxLines=1)
                    Text(r.body,style=t.body,color=c.text,maxLines=2)
                }
                MiniAction("Изменить",null,false){index=i;words=r.keys;body=r.body}
            }
        }
        Spacer(Modifier.height(8.dp))
        SadaField(words,{words=it},Modifier.fillMaxWidth(),label="Ключевые слова",placeholder="скидка, торг, дешевле")
        Spacer(Modifier.height(8.dp))
        SadaField(body,{body=it},Modifier.fillMaxWidth(),label="Текст ответа",placeholder="Привет, {имя}! Какую цену предлагаете?",singleLine=false)
        Spacer(Modifier.height(8.dp))
        if(index in list.indices){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                MiniAction("Отмена",null,false){index=-1;words="";body=""}
                MiniAction("Удалить",null,false){save(list.filterIndexed { i,_-> i!=index })}
            }
        }
        val ctx=LocalContext.current
        AccentButton(if(index in list.indices) "Сохранить" else "Добавить шаблон",null,{
            if(words.split(',').none{it.isNotBlank()} || body.isBlank()) toast(ctx,"Заполните оба поля")
            else {
                val r=Rule(words.trim(),body.trim())
                save(list.toMutableList().apply { if(index in indices) set(index,r) else add(r) })
            }
        },Modifier.fillMaxWidth())
    }
}
