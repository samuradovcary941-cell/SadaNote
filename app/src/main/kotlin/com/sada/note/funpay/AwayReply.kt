package com.sada.note.funpay

import android.content.Context
import java.security.MessageDigest

/** A deliberate away switch, separate for every seller. One automatic response per chat per session. */
internal object AwayReply {
    const val DEFAULT = "Здравствуйте! Сейчас меня нет на месте. Я отвечу вам, как только вернусь. Спасибо за ожидание!"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("away_reply", Context.MODE_PRIVATE)
    fun active(ctx: Context, profile: String) = prefs(ctx).getLong("session_$profile", 0L)
    fun message(ctx: Context, profile: String) = prefs(ctx).getString("text_$profile", DEFAULT).orEmpty()
    fun save(ctx: Context, profile: String, enabled: Boolean, text: String) {
        val p = prefs(ctx)
        val session = active(ctx, profile)
        val edit = p.edit().putString("text_$profile", text.trim())
        if (enabled && session == 0L) {
            p.all.keys.filter { it.startsWith("sent_${profile}_") }.forEach { edit.remove(it) }
            edit.putLong("session_$profile", System.currentTimeMillis())
        } else if (!enabled) edit.remove("session_$profile")
        edit.apply()
    }
    // Serialize manual and automatic sends across the UI and background clients.
    private val gates = Array(64) { kotlinx.coroutines.sync.Mutex() }
    fun gate(profile:String,chat:String) = gates[(profile.hashCode() xor chat.hashCode()) and 63]
    private fun marker(profile:String,chat:String) = "manual_${profile}_$chat"
    fun handled(ctx:Context,profile:String,chat:String) =
        prefs(ctx).getBoolean(marker(profile,chat),false)
    fun markHandled(ctx:Context,profile:String,chat:String) {
        if (!handled(ctx,profile,chat)) prefs(ctx).edit().putBoolean(marker(profile,chat),true).apply()
    }

    /** Persist before sending, so a crash or ambiguous network result never retries blindly. */
    @Synchronized
    fun reserve(ctx: Context, profile: String, chat: String, session: Long): Boolean {
        if (session == 0L || active(ctx, profile) != session || handled(ctx,profile,chat)) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(chat.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val key = "sent_${profile}_$digest"
        val p = prefs(ctx)
        if (p.getLong(key, 0L) == session) return false
        return p.edit().putLong(key, session).commit()
    }
}
