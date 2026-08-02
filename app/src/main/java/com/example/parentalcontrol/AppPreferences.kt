package com.example.parentalcontrol

import android.content.Context
import androidx.core.content.edit

/**
 * Simple SharedPreferences wrapper.
 * NOTE: For production, replace with androidx.security EncryptedSharedPreferences
 * so the PIN hash and whitelist are stored encrypted at rest.
 */
class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("parental_prefs", Context.MODE_PRIVATE)

    fun isLockModeEnabled(): Boolean = prefs.getBoolean(KEY_LOCK_MODE, false)

    fun setLockModeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_LOCK_MODE, enabled) }
    }

    fun getWhitelistedApps(): Set<String> =
        prefs.getStringSet(KEY_WHITELIST, emptySet()) ?: emptySet()

    fun setWhitelistedApps(apps: Set<String>) {
        prefs.edit { putStringSet(KEY_WHITELIST, apps) }
    }

    fun setPinHash(hash: String) {
        prefs.edit { putString(KEY_PIN_HASH, hash) }
    }

    fun getPinHash(): String? = prefs.getString(KEY_PIN_HASH, null)

    companion object {
        private const val KEY_LOCK_MODE = "lock_mode"
        private const val KEY_WHITELIST = "whitelist"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
