package com.sada.note.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.sada.note.theme.Cinema
import kotlinx.coroutines.*
import okhttp3.*

private val portraits=android.util.LruCache<String,Bitmap>(48)
private val images by lazy { OkHttpClient.Builder().followRedirects(false).build() }

@Composable
internal fun BuyerAvatar(name:String,url:String,small:Boolean=false) = key(url,name) {
    val photo by produceState<Bitmap?>(portraits.get(url),url){
        if(value==null && url.isNotEmpty()) value=withContext(Dispatchers.IO){
            runCatching {
                val req=Request.Builder().url(url).build()
                val host=req.url.host
                require(req.url.isHttps && (host=="funpay.com" || host.endsWith(".funpay.com") || host=="funpay.ru" || host.endsWith(".funpay.ru")))
                images.newCall(req).execute().use { res ->
                    if(!res.isSuccessful) return@use null
                    val stream=res.body?.byteStream() ?: return@use null
                    val data=ByteArray(524288)
                    var n=0
                    while(n<data.size){
                        val count=stream.read(data,n,data.size-n)
                        if(count<=0) break
                        n+=count
                    }
                    val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    BitmapFactory.decodeByteArray(data,0,n,opts)
                    if(opts.outWidth !in 1..4096 || opts.outHeight !in 1..4096) return@use null
                    opts.inJustDecodeBounds=false
                    opts.inSampleSize=Integer.highestOneBit((maxOf(opts.outHeight,opts.outWidth)/112).coerceAtLeast(1))
                    BitmapFactory.decodeByteArray(data,0,n,opts)?.also { portraits.put(url,it) }
                }
            }.getOrNull()
        }
    }
    val hue=(name.hashCode() and 0x7fffffff)%360
    Box(Modifier.size(if(small) 36.dp else 50.dp).clip(CircleShape)
        .background(Brush.linearGradient(listOf(Color.hsv(hue.toFloat(),.61f,.82f),Color.hsv((hue+26)%360f,.80f,.58f)))),
        contentAlignment=Alignment.Center){
        Text(name.take(1).uppercase(),color=Color.White,style=Cinema.type.title)
        photo?.let { Image(it.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop) }
    }
}
