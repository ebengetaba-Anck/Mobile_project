package com.example.secureselfievault.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

sealed class AuthResult {
    object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Cancelled : AuthResult()
}

enum class BiometricStatus {
    AVAILABLE,           // empreintes enregistrées, prêt
    NOT_ENROLLED,        // appareil compatible mais aucune empreinte enregistrée
    NOT_SUPPORTED,       // matériel absent
    UNAVAILABLE          // temporairement indisponible
}

class BiometricAuthManager(private val context: Context) {

    fun getBiometricStatus(): BiometricStatus {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS              -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED   -> BiometricStatus.NOT_SUPPORTED
            else                                            -> BiometricStatus.UNAVAILABLE
        }
    }

    fun isBiometricAvailable(): Boolean = getBiometricStatus() == BiometricStatus.AVAILABLE

    /**
     * Launches biometric prompt — BIOMETRIC_STRONG only, no device credential fallback.
     * The system dialog handles the actual fingerprint/face sensor reading.
     * onResult(Success) is only called when the hardware confirms a valid biometric match.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "Secure Selfie Vault",
        subtitle: String = "Place your finger on the sensor",
        negativeButtonText: String = "Use PIN",
        onResult: (AuthResult) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(context)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                // Real hardware confirmation — not spoofable
                onResult(AuthResult.Success)
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED      -> onResult(AuthResult.Cancelled)
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onResult(AuthResult.Cancelled)
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                        onResult(AuthResult.Error("Too many attempts. Use PIN."))
                    else -> onResult(AuthResult.Error(errString.toString()))
                }
            }
            override fun onAuthenticationFailed() {
                // Fingerprint not recognized — system shows error and retries automatically
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText(negativeButtonText)
            .build()

        BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }
}
