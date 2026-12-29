package com.stopsmoking.app.core.security

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberBiometrics(): Biometrics {
    val context = LocalContext.current
    return remember(context) { AndroidBiometrics(context) }
}

private class AndroidBiometrics(private val context: Context) : Biometrics {
    override val useLabel = "Use fingerprint"
    override val setUpHint = "Add a fingerprint in the phone's settings first"

    override fun available(): Boolean = can(BIOMETRIC_WEAK)

    override fun nothingEnrolled(): Boolean = !can(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)

    override fun prompt(title: String, hasPin: Boolean, onSuccess: () -> Unit) {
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

    private fun can(authenticators: Int) =
        context.getSystemService(BiometricManager::class.java).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
}
