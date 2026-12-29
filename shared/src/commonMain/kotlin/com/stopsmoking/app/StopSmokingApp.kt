package com.stopsmoking.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stopsmoking.app.core.design.StopSmokingTheme
import com.stopsmoking.app.core.design.isDark
import com.stopsmoking.app.core.security.LocalAppLocked
import com.stopsmoking.app.core.settings.AppSettings
import com.stopsmoking.app.feature.settings.LockScreen

/** The whole interface, the same on Android and iOS. [system] adjusts what surrounds it: bars, app switcher. */
@Composable
fun StopSmokingApp(container: AppContainer, system: @Composable (settings: AppSettings, dark: Boolean) -> Unit) {
    // Null until read from disk: nothing personal is drawn before the lock state is known.
    val settings by container.settings.settings.collectAsStateWithLifecycle(null)
    val current = settings ?: return
    val dark = isDark(current.theme)
    system(current, dark)

    CompositionLocalProvider(LocalAppContainer provides container) {
        StopSmokingTheme(dark) {
            val unlocked by container.appLock.unlocked.collectAsStateWithLifecycle()
            val locked = current.lockEnabled && !unlocked
            // The app is first composed after the first unlock, then stays in place under the
            // lock screen so that open dialogs and file pickers survive.
            var opened by remember { mutableStateOf(false) }
            if (!locked) opened = true
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (opened) {
                    Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) {
                        CompositionLocalProvider(LocalAppLocked provides locked) {
                            AppNavigation()
                        }
                    }
                }
                if (locked) LockScreen(current)
            }
        }
    }
}
