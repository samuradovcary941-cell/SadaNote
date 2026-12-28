package com.sada.note.funpay

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** One signed-in FunPay account. [id] is a short hash of the key, so the key itself is never used as a name. */
data class FpProfile(val id: String, val key: String, val name: String)

/**
 * golden_key of every FunPay account and the Telegram bot token are stored encrypted
 * (Android Keystore), not as plain text.
 */
object SecureStore {
    fun gemini(ctx:Context)=prefs(ctx).getString("gemini",null).orEmpty()
    fun setGemini(ctx:Context,s:String?)=prefs(ctx).edit().putString("gemini",s).apply()
    fun cloud(ctx:Context)=prefs(ctx).getString("cloud",null)
    fun setCloud(ctx:Context,s:String?)=prefs(ctx).edit().putString("cloud",s).apply()
    @Volatile
    private var cached: SharedPreferences? = null

    private fun prefs(ctx: Context): SharedPreferences = cached ?: synchronized(this) {
        cached ?: EncryptedSharedPreferences.create(
            ctx.applicationContext, "funpay_secure",
            MasterKey.Builder(ctx.applicationContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        ).also { cached = it }
    }

    fun idOf(key: String): String =
        MessageDigest.getInstance("SHA-256").digest(key.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }.take(10)

    /** All FunPay accounts. A single golden_key saved by an older version becomes the first account. */
    fun profiles(ctx: Context): List<FpProfile> {
        val p = prefs(ctx)
        val raw = p.getString("profiles", null)
        if (raw != null) {
            return runCatching {
                val a = JSONArray(raw)
                (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    FpProfile(o.getString("id"), o.getString("key"), o.optString("name"))
                }
            }.getOrDefault(emptyList())
        }
        val old = p.getString("golden_key", null)?.trim().orEmpty()
        if (old.isEmpty()) return emptyList()
        val list = listOf(FpProfile(idOf(old), old, ""))
        saveProfiles(ctx, list)
        return list
    }

    fun saveProfiles(ctx: Context, list: List<FpProfile>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("key", it.key).put("name", it.name)) }
        prefs(ctx).edit().putString("profiles", a.toString()).remove("golden_key").apply()
    }

    fun botToken(ctx: Context): String? = prefs(ctx).getString("bot_token", null)
    fun botChat(ctx: Context): String? = prefs(ctx).getString("bot_chat", null)
    fun setBot(ctx: Context, token: String, chatId: String) =
        prefs(ctx).edit().putString("bot_token", token.trim()).putString("bot_chat", chatId.trim()).apply()
}
