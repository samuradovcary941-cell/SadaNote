package com.sada.note.ui

import android.content.Context
import android.graphics.*
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.sada.note.data.Account
import kotlinx.coroutines.*
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.UUID

internal fun album(ctx:Context,id:String)=File(ctx.filesDir,"gallery/"+UUID.nameUUIDFromBytes(id.toByteArray()))
internal fun File.uri(ctx:Context)=FileProvider.getUriForFile(ctx,ctx.packageName+".files",this)
private fun Bitmap.bytes()=ByteArrayOutputStream().use{check(compress(Bitmap.CompressFormat.JPEG,91,it));it.toByteArray()}
private fun saveImage(ctx:Context,dir:File,bytes:ByteArray):Uri{
    dir.mkdirs()
    val name=java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
    val out=File(dir,"$name.jpg")
    if(!out.exists()){
        val temp=File.createTempFile("img",".tmp",dir)
        try{temp.writeBytes(bytes);check(temp.renameTo(out))}finally{temp.delete()}
    }
    return out.uri(ctx)
}
private fun readImage(ctx:Context,u:Uri,limit:Int):Bitmap{
    val o=BitmapFactory.Options().apply{inJustDecodeBounds=true;inSampleSize=1}
    fun read()=ctx.contentResolver.openInputStream(u)?.use{BitmapFactory.decodeStream(it,null,o)}
    read();o.inJustDecodeBounds=false
    while(maxOf(o.outWidth,o.outHeight)/o.inSampleSize>limit)o.inSampleSize*=2
    return checkNotNull(read())
}
private suspend fun extract(ctx:Context,u:Uri,dir:File):List<Uri>{
    val r=MediaMetadataRetriever()
    try{
        r.setDataSource(ctx,u)
        val ms=checkNotNull(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull())
        val count=(ms/1200).coerceIn(1,40).toInt()
        val w=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        val h=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        val scale=minOf(1f,1600f/maxOf(w,h))
        return (0 until count).mapNotNull{i->
            currentCoroutineContext().ensureActive()
            val us=ms*1000L*(2*i+1)/(2*count)
            val b=if(android.os.Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST,(w*scale).toInt(),(h*scale).toInt())
                else r.getFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            b?.let{try{saveImage(ctx,dir,it.bytes())}finally{it.recycle()}}
        }.distinct()
    }finally{r.release()}
}
private fun cover(ctx:Context,dir:File,photos:List<Uri>,level:String):Uri{
    val out=Bitmap.createBitmap(1200,675,Bitmap.Config.ARGB_8888)
    try{
        val c=Canvas(out)
        c.drawColor(0xff081528.toInt())
        val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tiles=photos.take(3)
        val boxes=when(tiles.size){
            1->listOf(RectF(0f,0f,1200f,675f))
            2->listOf(RectF(0f,0f,660f,675f),RectF(668f,0f,1200f,675f))
            else->listOf(RectF(0f,0f,754f,675f),RectF(762f,0f,1200f,333f),RectF(762f,341f,1200f,675f))
        }
        tiles.forEachIndexed{i,u->
            val b=readImage(ctx,u,2000)
            val dst=boxes[i]
            val s=maxOf(dst.width()/b.width,dst.height()/b.height)
            val left=(dst.centerX()-b.width*s*0.35f).coerceIn(minOf(dst.left,dst.right-b.width*s),dst.left)
            val top=dst.centerY()-b.height*s/2
            c.save();c.clipRect(dst);c.drawBitmap(b,null,RectF(left,top,left+b.width*s,top+b.height*s),p);c.restore();b.recycle()
        }
        p.shader=LinearGradient(0f,300f,0f,675f,0,0xff061025.toInt(),Shader.TileMode.CLAMP)
        c.drawRect(0f,300f,1200f,675f,p);p.shader=null
        p.typeface=Typeface.DEFAULT_BOLD;p.textSize=34f;p.color=0xff84f6dc.toInt()
        c.drawText("PUBG  /  MOBILE",46f,540f,p)
        p.textSize=66f;p.color=Color.WHITE
        c.drawText(if(level.isBlank())"COLLECTION" else "LEVEL  "+level.take(3),44f,622f,p)
        return saveImage(ctx,dir,out.bytes())
    }finally{out.recycle()}
}

@Composable internal fun PreviewPhoto(u:Uri,large:Boolean=false){
    val ctx=LocalContext.current
    val b by produceState<Bitmap?>(null,u,large){
        value=withContext(Dispatchers.IO){runCatching{readImage(ctx,u,if(large)1800 else 420)}.getOrNull()}
    }
    val m=if(large)Modifier.fillMaxWidth().heightIn(max=400.dp) else Modifier.size(146.dp,84.dp)
    b?.let{Image(it.asImageBitmap(),"Фото лота",m)} ?: Spacer(m)
}

@Composable internal fun Studio(account:Account,chosen:List<Uri>,change:(List<Uri>)->Unit,busy:Boolean,onLoading:(Boolean)->Unit,scan:(List<Uri>)->Unit){
    val ctx=LocalContext.current
    val lock=com.sada.note.security.LocalLock.current
    val dir=remember(account.id){album(ctx,account.id)}
    val scope=rememberCoroutineScope()
    var files by remember(dir){mutableStateOf(listOf<File>())}
    var preview by remember(dir){mutableStateOf<Uri?>(null)}
    var loading by remember{mutableStateOf(false)}
    var status by remember{mutableStateOf("")}
    var batch by remember(dir){mutableStateOf(emptyList<Uri>())}
    var remove by remember{mutableStateOf<File?>(null)}
    fun reload(){files=dir.listFiles().orEmpty().filter{it.extension=="jpg"}.sortedByDescending{it.lastModified()}}
    LaunchedEffect(dir){reload()}
    fun work(isCover:Boolean=false,task:suspend ()->List<Uri>){
        loading=true;onLoading(true)
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO){task()}.distinct()
                if(isCover)change((result+chosen).distinct().take(10)) else batch=result
                status=if(isCover)"Обложка стала первым фото. Проверьте подборку." else "Добавлено в анализ: "+result.size
            }catch(e:CancellationException){throw e}
            catch(_:Exception){status="Не удалось обработать файл. Проверьте формат и свободное место."}
            finally{reload();loading=false;onLoading(false)}
        }
    }
    val images=rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()){list->
        if(list.size>40)status="Выберите до 40 снимков"
        else if(list.isNotEmpty())work{list.map{saveImage(ctx,dir,jpeg(ctx,it))}}
    }
    val video=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){u->if(u!=null)work{extract(ctx,u,dir)}}
    Head("Галерея · "+files.size)
    Small("На устройстве · Видео разбивается на 1–40 кадров. Перед отправкой уберите всё личное.")
    if(loading)Small("Обрабатываю…")
    else if(!busy){
        Row{
            MiniAction("+ Фото",null,true){lock.external=true;images.launch("image/*")}
            MiniAction("+ Видео",null,false){lock.external=true;video.launch("video/*")}
        }
        if(files.isNotEmpty()){
            LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                items(files.sortedBy{chosen.indexOf(it.uri(ctx)).let{i->if(i<0)11 else i}},key={it.name}){f->
                    val u=f.uri(ctx)
                    Column(Modifier.width(146.dp)){
                        Box(Modifier.clickable{preview=u}){PreviewPhoto(u)}
                        MiniAction(if(u in chosen)"✓ Лот №"+(chosen.indexOf(u)+1) else "+ В лот",null,u in chosen){
                            when{u in chosen->change(chosen-u);chosen.size<10->change(chosen+u);else->toast(ctx,"Сначала уберите один снимок")}
                        }
                        MiniAction(if(u in batch)"✓ Анализ" else "+ Анализ",null,u in batch){
                            when{u in batch->batch=batch-u;batch.size<40->batch=batch+u;else->toast(ctx,"Максимум 40")}
                        }
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())){
                MiniAction("Выбрать 40 последних",null,false){batch=files.take(40).map{it.uri(ctx)}}
                MiniAction("Сбросить анализ",null,false){batch=emptyList()}
            }
            Small("В лоте ${chosen.size}/10 · для анализа ${batch.size}/40")
            if(chosen.isNotEmpty())MiniAction("Обложка из первых трёх",null,false){work(true){listOf(cover(ctx,dir,chosen,account.lvl))}}
            if(batch.isNotEmpty())AccentButton("Распознать и выбрать до 10 фото",null,{scan(batch)},Modifier.fillMaxWidth())
        }
    }
    if(status.isNotBlank())Small(status)
    preview?.let{u->Dialog(onDismissRequest={preview=null}){
        SurfaceCard{
            PreviewPhoto(u,true)
            MiniAction("Сделать первым",null,true){change((listOf(u)+chosen).distinct().take(10));preview=null}
            MiniAction("Удалить из галереи",null,false){remove=files.find{it.uri(ctx)==u};preview=null}
            MiniAction("Закрыть",null,false){preview=null}
        }
    }}
    remove?.let{file->ConfirmDialog("Удалить копию из галереи?","Удалить","Отмена",{
        val u=file.uri(ctx)
        if(file.delete()){batch=batch-u;change(chosen-u);reload()}
        remove=null
    },{remove=null})}
}

private fun market(a:Account):String{
    val aliases=listOf("ледник|glacier","мумия|mummy","xsuit|икскостюм","dravion|дравион","муза|muse","фараон|pharaoh","годзилл|godzilla","m416|м416","awm|авм","scar","ace32","m762|м762","m24|м24","gilt","pdp","vector","s12k","sks|скс","пони|pony","дракон|dragon","футбол","ламборг|lamborg","бугатти|bugatti","макларен|mclaren")
    fun tags(t:String):Set<String>{
        val s=itemKey(t)
        return aliases.filter{group->group.split('|').any{s.contains(it)}}.toSet()
    }
    val inventory=tags((a.lp+a.sp).joinToString(" "))
    if(inventory.size<2)return "Добавьте в описание хотя бы два узнаваемых предмета."
    val doc=org.jsoup.Jsoup.connect("https://funpay.com/lots/"+com.sada.note.funpay.FunPayHub.DEFAULT_NODE+"/").timeout(14000).get()
    data class Offer(val title:String,val price:Double,val cur:String,val score:Int)
    val offers=doc.select("a.tc-item").distinctBy{it.attr("href")}.mapNotNull{row->
        val title=row.selectFirst(".tc-desc-text")?.text() ?: return@mapNotNull null
        val matches=tags(title).intersect(inventory).size
        if(matches<2 || title.contains("аренд",true) || title.contains("rent",true))return@mapNotNull null
        val raw=row.selectFirst(".tc-price")?.text().orEmpty()
        val cur=listOf("₽","$","€","₴","RUB","USD","EUR").firstOrNull{raw.contains(it)} ?: return@mapNotNull null
        val price=raw.filter{it.isDigit() || it=='.' || it==','}.replace(',','.').toDoubleOrNull() ?: return@mapNotNull null
        if(price>0)Offer(title,price,cur,matches)else null
    }
    val best=offers.groupBy{it.cur}.values.maxByOrNull{it.size}.orEmpty().sortedByDescending{it.score}.take(15)
    if(best.size<3)return "Похожих лотов в одной валюте меньше трёх. Оценки нет."
    val prices=best.map{it.price}.sorted()
    val mid=(prices[prices.size/2]+prices[(prices.size-1)/2])/2
    return "Медиана · $mid ${best.first().cur}  /  ${best.size} лотов\nЦены предложений по совпадениям в названиях. Уровни и привязки могут отличаться.\n"+best.take(3).joinToString("\n"){"${it.price} ${it.cur} · "+it.title.take(65)}
}
@Composable internal fun MarketEstimate(a:Account)=key(a.lp,a.sp){
    var result by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    MiniAction(if(busy)"Ищу похожие лоты…" else "Сравнить цены на FunPay",null,false){
        if(!busy){
            busy=true
            scope.launch{
                try{result=withContext(Dispatchers.IO){market(a)}}
                catch(e:CancellationException){throw e}
                catch(_:Exception){result="Не удалось получить предложения FunPay"}
                finally{busy=false}
            }
        }
    }
    if(result.isNotBlank())Small(result)
}
