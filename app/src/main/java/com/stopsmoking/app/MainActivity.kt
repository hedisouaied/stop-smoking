package com.stopsmoking.app

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import com.stopsmoking.app.feature.settings.LockScreen

class MainActivity : ComponentActivity() {
    private val lock by lazy { appContainer.appLock }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Null until read from disk: nothing personal is drawn before the lock state is known.
            val settings by appContainer.settings.settings.collectAsStateWithLifecycle(null)
            val current = settings ?: return@setContent
            val dark = isDark(current.theme)
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            LaunchedEffect(current.lockEnabled) { setRecentsScreenshotEnabled(!current.lockEnabled) }

            StopSmokingTheme(dark) {
                val unlocked by lock.unlocked.collectAsStateWithLifecycle()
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

    override fun onStart() {
        super.onStart()
        lock.onForeground(SystemClock.elapsedRealtime())
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) lock.onBackground(SystemClock.elapsedRealtime())
    }
}
