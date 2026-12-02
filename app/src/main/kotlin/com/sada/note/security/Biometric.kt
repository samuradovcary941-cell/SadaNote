package com.sada.note.security

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Fingerprint / face sign-in through the platform BiometricPrompt (Android 9+), so no extra
 * library or FragmentActivity is needed.
 */
object Biometric {
    fun available(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
            val m = context.getSystemService(BiometricManager::class.java)
            m?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
            val m = context.getSystemService(BiometricManager::class.java)
            @Suppress("DEPRECATION")
            m?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        else -> false
    }

    /** Shows the system prompt. Returns true only when the user was recognized. */
    suspend fun authenticate(context: Context, title: String, negative: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return suspendCancellableCoroutine { cont ->
            val executor = context.mainExecutor
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            val prompt = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setNegativeButton(negative, executor) { _, _ -> if (cont.isActive) cont.resume(false) }
                .build()
            runCatching {
                prompt.authenticate(
                    signal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (cont.isActive) cont.resume(false)
                        }
                    },
                )
            }.onFailure { if (cont.isActive) cont.resume(false) }
        }
    }
}
