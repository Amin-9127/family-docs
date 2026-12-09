package com.aminx.familydocs.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.aminx.familydocs.security.Crypto
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

enum class LockMethod { FINGERPRINT, PIN, PASSWORD }

/** App settings backed by SharedPreferences and observable from Compose. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("fd_prefs", Context.MODE_PRIVATE)

    private fun bool(key: String, def: Boolean) = object : ReadWriteProperty<Any?, Boolean> {
        val s: MutableState<Boolean> = mutableStateOf(sp.getBoolean(key, def))
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s.value
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
            s.value = value; sp.edit().putBoolean(key, value).apply()
        }
    }

    private fun int(key: String, def: Int) = object : ReadWriteProperty<Any?, Int> {
        val s: MutableState<Int> = mutableStateOf(sp.getInt(key, def))
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s.value
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
            s.value = value; sp.edit().putInt(key, value).apply()
        }
    }

    private fun str(key: String) = object : ReadWriteProperty<Any?, String?> {
        val s: MutableState<String?> = mutableStateOf(sp.getString(key, null))
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s.value
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String?) {
            s.value = value; sp.edit().putString(key, value).apply()
        }
    }

    var onboarded by bool("onboarded", false)
    var fingerprint by bool("fingerprint", false)
    var requireTwo by bool("require_two", false)
    var hideRecents by bool("hide_recents", true)
    var darkMode by bool("dark_mode", true)
    var autoLockMinutes by int("auto_lock", 1)
    var reminderHour by int("reminder_hour", 9)
    private var pinHash by str("pin_hash")
    private var passHash by str("pass_hash")
    private var reminderCsv by str("default_reminders")

    val hasPin get() = pinHash != null
    val hasPassword get() = passHash != null

    var defaultReminders: List<Int>
        get() = (reminderCsv ?: "90,30,7").split(",").mapNotNull { it.trim().toIntOrNull() }
            .distinct().sortedDescending()
        set(v) { reminderCsv = v.distinct().sortedDescending().joinToString(",") }

    private fun makeHash(secret: String): String {
        val salt = Crypto.random(16)
        val h = Crypto.pbkdf2(secret, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + Base64.encodeToString(h, Base64.NO_WRAP)
    }

    private fun verify(secret: String, stored: String?): Boolean {
        stored ?: return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val h = Base64.decode(parts[1], Base64.NO_WRAP)
        return Crypto.constantEquals(Crypto.pbkdf2(secret, salt), h)
    }

    fun setPin(pin: String?) { pinHash = pin?.let { makeHash(it) } }
    fun setPassword(pass: String?) { passHash = pass?.let { makeHash(it) } }
    fun checkPin(pin: String) = verify(pin, pinHash)
    fun checkPassword(pass: String) = verify(pass, passHash)

    fun enabledMethods(): List<LockMethod> = buildList {
        if (fingerprint) add(LockMethod.FINGERPRINT)
        if (hasPin) add(LockMethod.PIN)
        if (hasPassword) add(LockMethod.PASSWORD)
    }

    fun requiredCount(): Int {
        val n = enabledMethods().size
        return if (requireTwo && n >= 2) 2 else minOf(1, n)
    }
}
