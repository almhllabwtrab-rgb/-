package com.bir.accounts.security

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom

data class TimerState(val farmerId: Long, val startElapsed: Long, val startWall: Long, val bootCount: Int)

/** كل البيانات الحساسة (مفتاح التشفير، PIN، الأسعار، حالة المؤقت) داخل EncryptedSharedPreferences. */
class SecureStore(ctx: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        ctx, "secure_prefs",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun dbPassphrase(): ByteArray {
        val existing = prefs.getString("db_key", null)
        if (existing != null) return Base64.decode(existing, Base64.NO_WRAP)
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        prefs.edit { putString("db_key", Base64.encodeToString(key, Base64.NO_WRAP)) }
        return key
    }

    fun hasPin() = prefs.contains("pin_hash")

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit {
            putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            putString("pin_hash", hash(salt, pin))
        }
    }

    fun checkPin(pin: String): Boolean {
        val salt = Base64.decode(prefs.getString("pin_salt", "") ?: "", Base64.NO_WRAP)
        return hash(salt, pin) == prefs.getString("pin_hash", null)
    }

    private fun hash(salt: ByteArray, pin: String): String =
        Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(salt + pin.toByteArray()), Base64.NO_WRAP)

    var hourPrice: Long
        get() = prefs.getLong("hour_price", 3000L)
        set(v) = prefs.edit { putLong("hour_price", v) }

    var ajalPrice: Long
        get() = prefs.getLong("ajal_price", 10000L)
        set(v) = prefs.edit { putLong("ajal_price", v) }

    fun loadTimer(): TimerState? =
        if (prefs.contains("t_farmer"))
            TimerState(
                prefs.getLong("t_farmer", 0), prefs.getLong("t_elapsed", 0),
                prefs.getLong("t_wall", 0), prefs.getInt("t_boot", -1)
            ) else null

    fun saveTimer(s: TimerState) = prefs.edit {
        putLong("t_farmer", s.farmerId); putLong("t_elapsed", s.startElapsed)
        putLong("t_wall", s.startWall); putInt("t_boot", s.bootCount)
    }

    fun clearTimer() = prefs.edit {
        remove("t_farmer"); remove("t_elapsed"); remove("t_wall"); remove("t_boot")
    }
}
