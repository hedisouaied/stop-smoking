package com.stopsmoking.app

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.stopsmoking.app.feature.settings.PinSetupScreen
import com.stopsmoking.app.feature.settings.SettingsScreen
import com.stopsmoking.app.feature.smoking.ui.BreathingScreen
import com.stopsmoking.app.feature.smoking.ui.SmokingScreen

private const val MAIN = "main"
private const val BREATHE = "breathe"
private const val SETTINGS = "settings"
private const val PIN_SETUP = "settings/pin"

/** The four tabs live in one screen; breathing, settings and PIN setup open on top of it. */
@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    fun open(route: String) = nav.navigate(route) { launchSingleTop = true }

    NavHost(
        nav,
        startDestination = MAIN,
        enterTransition = { fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(120)) },
    ) {
        composable(MAIN) { SmokingScreen(onBreathe = { open(BREATHE) }, onSettings = { open(SETTINGS) }) }
        composable(BREATHE) { BreathingScreen(onClose = { nav.popBackStack(BREATHE, inclusive = true) }) }
        composable(SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack(SETTINGS, inclusive = true) },
                onSetPin = { open(PIN_SETUP) },
            )
        }
        composable(PIN_SETUP) { PinSetupScreen(onDone = { nav.popBackStack(PIN_SETUP, inclusive = true) }) }
    }
}
