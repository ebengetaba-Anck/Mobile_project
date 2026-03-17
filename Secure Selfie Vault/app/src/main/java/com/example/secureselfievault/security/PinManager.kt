package com.example.secureselfievault.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest

/**
 * Manages the app-specific PIN stored encrypted in EncryptedSharedPreferences.
 * The PIN is hashed with SHA-256 before storage — never stored in plain text.
 */
class PinManager(context: Context) {

    private val masterKey = MasterKey.Builder(context, "VaultPinKey")
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "vault_pin_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isPinSet(): Boolean = prefs.contains(KEY_PIN_HASH)

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, hash(pin)).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return stored == hash(pin)
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).apply()
    }

    /** Returns true if the biometric setup screen has already been shown once. */
    fun isBiometricSetupDone(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_SETUP_DONE, false)

    /** Call once after the user passes through SetupBiometricScreen. */
    fun markBiometricSetupDone() {
        prefs.edit().putBoolean(KEY_BIOMETRIC_SETUP_DONE, true).apply()
    }

    private fun hash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_PIN_HASH             = "pin_hash"
        private const val KEY_BIOMETRIC_SETUP_DONE = "biometric_setup_done"
    }
}
