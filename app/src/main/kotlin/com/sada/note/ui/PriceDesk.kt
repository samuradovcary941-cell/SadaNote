package com.sada.note.ui
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sada.note.funpay.*
import com.sada.note.data.*
import kotlinx.coroutines.*
import org.json.JSONObject

@Composable internal fun PriceDesk(id:String,picked:List<MyLot>,reload:()->Unit)=key(id){
    val d=desk(id)
    val fp=LocalFunPay.current
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf("")}
    var desc by remember{mutableStateOf("")}
    var title by remember{mutableStateOf("")}
    var undo by remember{mutableStateOf<JSONObject?>(null)}
    var busy by remember{mutableStateOf(false)}
    var result by remember{mutableStateOf("")}
    var version by remember{mutableIntStateOf(0)}
    val entries=remember(version,expanded){d.entries()}
    SurfaceCard{
        SoftButton(if(expanded)"Свернуть" else "История цен и редактор",null,{expanded=!expanded},Modifier.fillMaxWidth())
        if(result.isNotEmpty()) Small(result)
        if(expanded){
            Small("Снижение и временная скидка доступны в «Изменить цены». Для описаний отметьте лоты ниже.")
            val plans=d.p.all.keys.filter{it.startsWith("rule:")}
            if(plans.isNotEmpty()) MiniAction("Отключить снижение · "+plans.size,null,false){
                plans.forEach{d.p.edit().remove(it).apply()};version++
            }
            if(picked.isNotEmpty()){
                SadaField(desc,{desc=it},label="Добавить к описаниям RU · "+picked.size,singleLine=false)
                if(desc.isNotBlank()) MiniAction("Дополнить описания",null,true){if(!busy) confirm="Дополнить описания"}
                if(picked.size==1){
                    SadaField(title,{title=it},label="Новый заголовок копии")
                    if(title.isNotBlank()) MiniAction("Создать неактивную копию",null,false){if(!busy)confirm="Создать копию без товаров"}
                }
            }
            Head("Последнее изменение каждого лота")
            if(entries.isEmpty()) Small("Здесь появятся изменения из Sada Note")
            Column(Modifier.heightIn(max=270.dp).verticalScroll(rememberScrollState())){
                entries.forEach{ o->
                    Small(o.getString("title")+" · #"+o.getLong("id"))
                    if(o.optLong("until")>0) Small("До "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(o.getLong("until"))))
                    MiniAction(o.getString("old")+" → "+o.getString("new")+" "+o.getString("cur")+" · Вернуть",null,false){
                        if(!busy){undo=o;confirm="Вернуть цену"}
                    }
                }
            }
        }
    }
    if(confirm.isNotEmpty()) ConfirmDialog(confirm,"Подтвердить","Отмена",{
        val op=confirm
        val target=undo
        val text=desc.trim()
        val name=title.trim()
        confirm="";undo=null;busy=true
        scope.launch{
            var ok=0
            result="Выполняется…"
            try{
                val client=fp.ready(id)
                if(target!=null){d.undo(client,target);ok++}
                else if(op.startsWith("Создать")){
                    val copier=FunPayLotCopier(client)
                    val src=copier.load(picked.single().offerId)
                    require(!src.autoDelivery && src.goods.isEmpty()){"Автовыдача не копируется"}
                    require(!name.equals(src.summary,true)){"Укажите новое название"}
                    val draft=src.toDraft(emptyList(),copier.images(src.imageUrls)).copy(summary=name,active=false)
                    check(FunPayPublisher(client).publish(draft).published){"Публикация не подтверждена"}
                    ok++
                }else for(l in picked){
                    BulkPrices(client).append(l,text)
                    ok++;delay(1000)
                }
                result="Готово · $ok"
            }catch(e:CancellationException){throw e}
            catch(e:Exception){result="Готово: $ok · "+e.fpText()}
            finally{busy=false;version++;d.event(result.take(80));if(ok>0)reload()}
        }
    },{confirm="";undo=null},message=(fp.accounts.find{it.id==id}?.name.orEmpty()+" · "+(undo?.optString("title") ?: picked.joinToString(limit=4){it.title.take(24)})+"\n"+(undo?.optString("old") ?: if(confirm.startsWith("Создать"))title else desc).take(130)))
}
