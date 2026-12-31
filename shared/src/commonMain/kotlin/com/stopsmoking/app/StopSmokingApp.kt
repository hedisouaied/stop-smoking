package com.stopsmoking.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.stopsmoking.app.core.design.LoadingScreen
import com.stopsmoking.app.core.design.StopSmokingTheme
import com.stopsmoking.app.core.design.isDark
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.security.LocalAppLocked
import com.stopsmoking.app.core.settings.AppSettings
import com.stopsmoking.app.feature.settings.LockScreen
import com.stopsmoking.app.feature.smoking.ui.LocalAppViewModelOwner
import kotlinx.coroutines.delay

/** Long enough to see the lungs move, short enough not to be in the way. */
private const val LOADING_MILLIS = 1_500L

/** The whole interface, the same on Android and iOS. [system] adjusts what surrounds it: bars, app switcher. */
@Composable
fun StopSmokingApp(container: AppContainer, system: @Composable (settings: AppSettings, dark: Boolean) -> Unit) {
    // Null until read from disk: nothing personal is drawn before the lock state is known.
    val settings by container.settings.settings.collectAsStateWithLifecycle(null)
    // Saved, so that turning the phone does not show the loading screen again.
    var loading by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (loading) delay(LOADING_MILLIS)
        loading = false
    }
    // Starts over each time the app is opened, in case the permission changed meanwhile.
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(container, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { container.announcer.follow() }
    }
    val strings = settings?.strings ?: Language.ofPhone().strings
    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides if (strings.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(Modifier.fillMaxSize()) {
            settings?.let { LoadedApp(container, it, loading, system) }
            AnimatedVisibility(loading || settings == null, enter = EnterTransition.None, exit = fadeOut(tween(300))) {
                StopSmokingTheme(dark = true) { LoadingScreen() }
            }
        }
    }
}

@Composable
private fun LoadedApp(
    container: AppContainer,
    current: AppSettings,
    loading: Boolean,
    system: @Composable (settings: AppSettings, dark: Boolean) -> Unit,
) {
    val dark = isDark(current.theme)
    // The loading screen is dark in every theme.
    system(current, dark || loading)

    CompositionLocalProvider(
        LocalAppContainer provides container,
        LocalAppViewModelOwner provides LocalViewModelStoreOwner.current,
    ) {
        StopSmokingTheme(dark) {
            val unlocked by container.appLock.unlocked.collectAsStateWithLifecycle()
            val locked = current.lockEnabled && !unlocked
            // The app is first composed after the first unlock, then stays in place under the
            // lock screen so that open dialogs and file pickers survive.
            var opened by remember { mutableStateOf(false) }
            if (!locked) opened = true
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (opened) {
                    Box(if (locked || loading) Modifier.clearAndSetSemantics {} else Modifier) {
                        CompositionLocalProvider(LocalAppLocked provides locked) {
                            AppNavigation()
                        }
                    }
                }
                // Not before the loading screen is gone: it asks for the fingerprint as soon as it opens.
                if (locked && !loading) LockScreen(current)
            }
        }
    }
}
