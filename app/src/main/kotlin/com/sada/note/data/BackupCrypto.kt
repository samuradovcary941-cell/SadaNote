package com.sada.note.data

import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected backup files, byte-compatible with the original web app:
 *
 *   key  = PBKDF2-HMAC-SHA256(UTF-8 password, 16-byte salt, 200 000 iterations) → 256 bits
 *   data = AES-256-GCM(key, 12-byte IV, JSON {accounts, rate, fee, fix, dict}), 128-bit tag appended
 *   file = {"app":"pubg-backup","v":1,"salt":b64,"iv":b64,"data":b64}
 */
object BackupCrypto {
    private const val ITERATIONS = 200_000
    private const val FORMAT = "pubg-backup"

    class BadBackup : Exception()

    class Payload(
        val accounts: List<Account>,
        val rate: Double?,
        val fee: Double?,
        val fix: Double?,
        val dict: Map<String, String>,
    )

    fun encrypt(accounts: List<Account>, money: Money, dict: Map<String, String>, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val plain = JSONObject()
            .put("accounts", JSONArray().apply { accounts.forEach { put(it.toJson()) } })
            .put("rate", money.rate)
            .put("fee", money.fee)
            .put("fix", money.fix)
            .put("dict", JSONObject(dict))
            .toString()
            .toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(deriveKey(password, salt), "AES"), GCMParameterSpec(128, iv))
        val data = cipher.doFinal(plain)
        val b64 = Base64.getEncoder()
        return JSONObject()
            .put("app", FORMAT)
            .put("v", 1)
            .put("salt", b64.encodeToString(salt))
            .put("iv", b64.encodeToString(iv))
            .put("data", b64.encodeToString(data))
            .toString()
    }

    /** @throws BadBackup on a wrong password, a damaged file or a file of another app. */
    fun decrypt(text: String, password: String): Payload = try {
        val o = JSONObject(text)
        if (o.optString("app") != FORMAT) throw BadBackup()
        val b64 = Base64.getDecoder()
        val salt = b64.decode(o.getString("salt"))
        val iv = b64.decode(o.getString("iv"))
        val data = b64.decode(o.getString("data"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(deriveKey(password, salt), "AES"), GCMParameterSpec(128, iv))
        val inner = JSONObject(String(cipher.doFinal(data), Charsets.UTF_8))
        val arr = inner.optJSONArray("accounts") ?: throw BadBackup()
        Payload(
            accounts = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Account::fromJson) },
            rate = inner.optDouble("rate").takeIf { it.isFinite() && it > 0 },
            fee = inner.optDouble("fee").takeIf { it.isFinite() && it >= 0 && it < 100 },
            fix = inner.optDouble("fix").takeIf { it.isFinite() && it >= 0 },
            dict = inner.optJSONObject("dict")?.let { j -> j.keys().asSequence().associateWith { j.optString(it) } }.orEmpty(),
        )
    } catch (e: BadBackup) {
        throw e
    } catch (e: Exception) {
        throw BadBackup()
    }

    /**
     * PBKDF2 written out by hand so the password is always encoded as UTF-8, exactly like the
     * browser's TextEncoder (JCE providers differ on how they turn a char[] into bytes).
     * One 32-byte block is all a 256-bit key needs.
     */
    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        // An empty password is rejected by SecretKeySpec; callers treat that as a wrong password.
        mac.init(SecretKeySpec(password.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        mac.update(salt)
        mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal()
        val out = u.copyOf()
        repeat(ITERATIONS - 1) {
            u = mac.doFinal(u)
            for (i in out.indices) out[i] = (out[i].toInt() xor u[i].toInt()).toByte()
        }
        return out
    }
}
