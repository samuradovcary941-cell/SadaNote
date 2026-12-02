package com.sada.note.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.sada.note.MainActivity
import com.sada.note.R
import java.time.ZoneId

/**
 * "Time to list the account" at 10:00 on the day an account's waiting period ends (the web app's
 * LocalNotifications). Alarms are rebuilt from the data after every change and after a reboot.
 */
object Reminders {
    private const val CHANNEL = "ready"
    private const val PREFS = "reminders"

    /** Texts are saved so a reboot can reschedule in the language they were made in. */
    data class Texts(val title: String, val body: String, val accountWord: String)

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Accounts that will get a reminder in the future. */
    fun pending(store: Store): List<Pair<Account, Long>> {
        val now = System.currentTimeMillis()
        return store.accounts.filter { it.status == Status.Wait && it.hasTimer }.mapNotNull { a ->
            val at = a.dueDay(store.waitDays)?.atTime(10, 0)?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
            at?.takeIf { it > now }?.let { a to it }
        }
    }

    fun sync(context: Context, store: Store, texts: Texts? = null) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val t = texts?.also {
            prefs.edit().putString("title", it.title).putString("body", it.body).putString("acc", it.accountWord).apply()
        } ?: Texts(
            prefs.getString("title", null) ?: return,
            prefs.getString("body", null) ?: return,
            prefs.getString("acc", null) ?: return,
        )
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        prefs.getStringSet("ids", emptySet())?.forEach { alarms.cancel(intent(context, it, null, null)) }
        val jobs = pending(store)
        jobs.forEach { (a, at) ->
            val pi = intent(context, a.id, t.title, a.name(t.accountWord) + ": " + t.body)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        prefs.edit().putStringSet("ids", jobs.map { it.first.id }.toSet()).apply()
    }

    private fun code(id: String): Int {
        var h = 0
        for (c in id) h = h * 31 + c.code
        return h
    }

    private fun intent(context: Context, id: String, title: String?, body: String?): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).setAction("com.sada.note.READY.$id")
        if (title != null) i.putExtra("title", title).putExtra("body", body).putExtra("id", code(id))
        return PendingIntent.getBroadcast(context, code(id), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun show(context: Context, id: Int, title: String, body: String) {
        if (!canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFF2A100.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(android.app.Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        Reminders.show(context, intent.getIntExtra("id", 1), title, intent.getStringExtra("body").orEmpty())
    }
}

/** Alarms are cleared on reboot; rebuild them. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Reminders.sync(context, Store.get(context))
        }
    }
}
