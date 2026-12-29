package com.stopsmoking.app.core.security

import androidx.compose.runtime.Composable

interface Biometrics {
    /** Button on the PIN screen. */
    val useLabel: String

    /** Shown when no fingerprint or face is set up on the phone. */
    val setUpHint: String

    fun available(): Boolean

    /** True when neither a biometric nor a screen lock exists any more, so no prompt can succeed. */
    fun nothingEnrolled(): Boolean

    /**
     * Shows the system prompt. With a PIN set, the prompt offers it as the way out; without one,
     * the phone's own screen lock is the fallback, so a damaged sensor never locks the user out.
     */
    fun prompt(title: String, hasPin: Boolean, onSuccess: () -> Unit)
}

@Composable
expect fun rememberBiometrics(): Biometrics
