package com.sada.note.data

import android.content.Context
import android.net.Uri
import com.sada.note.funpay.SecureStore
import java.util.concurrent.*

internal object CloudCopy {
    private val executor=Executors.newSingleThreadScheduledExecutor()
    private var job:ScheduledFuture<*>?=null
    @Synchronized fun schedule(ctx:Context,store:Store){
        val prefs=ctx.getSharedPreferences("cloud",0)
        val uri=prefs.getString("uri",null) ?: return
        job?.cancel(false)
        val accounts=store.accounts
        val money=store.money
        val dict=store.dict
        job=executor.schedule(Runnable {
            if(uri!=prefs.getString("uri",null)) return@Runnable
            val msg=runCatching {
                val password=SecureStore.cloud(ctx) ?: error("password")
                val bytes=BackupCrypto.encrypt(accounts,money,dict,password).toByteArray()
                checkNotNull(ctx.contentResolver.openOutputStream(Uri.parse(uri),"wt")).use { it.write(bytes) }
                "Сохранено · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date())
            }.getOrDefault("Ошибка записи. Проверьте доступ к файлу.")
            prefs.edit().putString("status",msg).apply()
        },4,TimeUnit.SECONDS)
    }
}
