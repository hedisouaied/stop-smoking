package com.stopsmoking.app.core.security

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

object Biometrics {
    fun available(context: Context): Boolean = can(context, BIOMETRIC_WEAK)

    /** True when neither a biometric nor a screen lock exists any more, so no prompt can succeed. */
    fun nothingEnrolled(context: Context): Boolean = !can(context, BIOMETRIC_WEAK or DEVICE_CREDENTIAL)

    /**
     * Shows the system prompt. With a PIN set, the prompt offers it as the way out; without one,
     * the phone's own screen lock is the fallback, so a damaged sensor never locks the user out.
     */
    fun prompt(context: Context, title: String, hasPin: Boolean, onSuccess: () -> Unit) {
        val builder = BiometricPrompt.Builder(context).setTitle(title)
        if (hasPin) {
            builder.setAllowedAuthenticators(BIOMETRIC_WEAK)
                .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> }
        } else {
            builder.setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
        }
        builder.build().authenticate(
            CancellationSignal(),
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            },
        )
    }

    private fun can(context: Context, authenticators: Int) =
        context.getSystemService(BiometricManager::class.java).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
}
