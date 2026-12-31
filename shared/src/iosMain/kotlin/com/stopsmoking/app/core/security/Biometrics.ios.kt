@file:OptIn(ExperimentalForeignApi::class)

package com.stopsmoking.app.core.security

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.i18n.Strings
import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicy
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberBiometrics(): Biometrics {
    val strings = LocalStrings.current
    return remember(strings) { IosBiometrics(strings) }
}

private class IosBiometrics(private val strings: Strings) : Biometrics {
    // The type is only known after asking whether the policy can be evaluated.
    private val name = LAContext().run {
        canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, null)
        if (biometryType == LABiometryTypeFaceID) "Face ID" else "Touch ID"
    }

    override val useLabel = strings.useBiometric(name)
    override val setUpHint = strings.turnOnBiometric(name)

    override fun available(): Boolean = can(LAPolicyDeviceOwnerAuthenticationWithBiometrics)

    override fun nothingEnrolled(): Boolean = !can(LAPolicyDeviceOwnerAuthentication)

    override fun prompt(title: String, hasPin: Boolean, onSuccess: () -> Unit) {
        val context = LAContext()
        if (hasPin) context.localizedFallbackTitle = strings.usePin
        val policy = if (hasPin) LAPolicyDeviceOwnerAuthenticationWithBiometrics else LAPolicyDeviceOwnerAuthentication
        context.evaluatePolicy(policy, title) { success, _ ->
            if (success) dispatch_async(dispatch_get_main_queue()) { onSuccess() }
        }
    }

    private fun can(policy: LAPolicy) = LAContext().canEvaluatePolicy(policy, null)
}
