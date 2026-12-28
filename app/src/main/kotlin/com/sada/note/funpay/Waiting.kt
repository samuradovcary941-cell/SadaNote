package com.sada.note.funpay

import android.content.Context

internal object Waiting {
    private fun prefs(ctx: Context, profile: String) =
        ctx.getSharedPreferences("waiting_$profile", Context.MODE_PRIVATE)

    fun minutes(ctx: Context, profile: String) = prefs(ctx,profile).getInt("delay",10)
    fun setMinutes(ctx: Context, profile: String, n: Int) =
        prefs(ctx,profile).edit().putInt("delay",n).apply()

    @Synchronized
    fun update(ctx: Context, profile: String, id: String, incoming: Boolean) {
        val p = prefs(ctx,profile)
        if (!incoming) {
            p.edit().remove("since_$id").apply()
            if (p.contains("at_$id")) p.edit().remove("at_$id").apply()
            ctx.getSystemService(android.app.NotificationManager::class.java)
                .cancel("waiting_$profile", id.hashCode())
        } else if (!p.contains("at_$id")) {
            p.edit().putLong("since_$id",System.currentTimeMillis()).putLong("at_$id",System.currentTimeMillis()).apply()
        }
    }

    @Synchronized
    fun due(ctx: Context, profile: String, id: String): Long {
        val at = prefs(ctx,profile).getLong("at_$id",0L)
        if (at <= 0L) return 0L
        val elapsed = (System.currentTimeMillis() - at) / 60000L
        return if (elapsed >= minutes(ctx,profile)) elapsed else 0L
    }

    @Synchronized
    fun alerted(ctx: Context, profile: String, id: String) {
        val p = prefs(ctx,profile)
        if (p.contains("at_$id")) p.edit().putLong("at_$id",-1L).apply()
    }
}
