@file:OptIn(ExperimentalForeignApi::class)

package com.stopsmoking.app.core.security

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicy
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberBiometrics(): Biometrics = remember { IosBiometrics() }

private class IosBiometrics : Biometrics {
    // The type is only known after asking whether the policy can be evaluated.
    private val name = LAContext().run {
        canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, null)
        if (biometryType == LABiometryTypeFaceID) "Face ID" else "Touch ID"
    }

    override val useLabel = "Use $name"
    override val setUpHint = "Turn on $name for this app in the iPhone's settings first"

    override fun available(): Boolean = can(LAPolicyDeviceOwnerAuthenticationWithBiometrics)

    override fun nothingEnrolled(): Boolean = !can(LAPolicyDeviceOwnerAuthentication)

    override fun prompt(title: String, hasPin: Boolean, onSuccess: () -> Unit) {
        val context = LAContext()
        if (hasPin) context.localizedFallbackTitle = "Use PIN"
        val policy = if (hasPin) LAPolicyDeviceOwnerAuthenticationWithBiometrics else LAPolicyDeviceOwnerAuthentication
        context.evaluatePolicy(policy, title) { success, _ ->
            if (success) dispatch_async(dispatch_get_main_queue()) { onSuccess() }
        }
    }

    private fun can(policy: LAPolicy) = LAContext().canEvaluatePolicy(policy, null)
}
