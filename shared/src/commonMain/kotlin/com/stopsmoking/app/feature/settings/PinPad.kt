package com.stopsmoking.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.LocalAppContainer
import com.stopsmoking.app.core.design.BloomShape
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.platform.BackHandler
import com.stopsmoking.app.core.platform.rememberLeaveApp
import com.stopsmoking.app.core.security.PinHash
import com.stopsmoking.app.core.security.PinResult
import com.stopsmoking.app.core.security.rememberBiometrics
import com.stopsmoking.app.core.settings.AppSettings
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Covers the whole app until the user proves who they are. */
@Composable
fun LockScreen(settings: AppSettings) {
    val t = LocalStrings.current
    val biometrics = rememberBiometrics()
    val leaveApp = rememberLeaveApp()
    val lock = LocalAppContainer.current.appLock
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    fun askBiometric() {
        when {
            biometrics.available() || (!settings.pinEnabled && !biometrics.nothingEnrolled()) ->
                biometrics.prompt(t.unlockTitle, settings.pinEnabled, lock::unlock)
            // The phone itself has no lock left and there is no PIN: nothing could ever unlock this.
            !settings.pinEnabled -> lock.unlock()
        }
    }
    // Back leaves the app instead of moving through the screens hidden underneath.
    BackHandler(onBack = leaveApp)
    LaunchedEffect(Unit) { if (settings.biometricEnabled) askBiometric() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (settings.pinEnabled) {
            PinPad(
                title = t.enterPin,
                message = message,
                enabled = !checking,
                extraAction = if (settings.biometricEnabled && biometrics.available()) {
                    biometrics.useLabel to ::askBiometric
                } else {
                    null
                },
                onComplete = { pin ->
                    checking = true
                    scope.launch {
                        message = when (val result = lock.tryPin(pin)) {
                            PinResult.Correct -> null
                            is PinResult.Wrong ->
                                t.wrongPin(result.attemptsLeft)
                            is PinResult.Blocked ->
                                t.pinBlocked(t.duration((result.seconds + 59).seconds))
                        }
                        checking = false
                    }
                },
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Mark()
                Text(t.locked, Modifier.padding(Space.xl), style = MaterialTheme.typography.headlineSmall)
                TextButton(::askBiometric) { Text(t.unlock) }
            }
        }
    }
}

/** Choosing a PIN: type it twice. */
@Composable
fun PinSetupScreen(onDone: () -> Unit) {
    val t = LocalStrings.current
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(t.pinNoRecovery) }
    PinPad(
        title = if (first == null) t.choosePin(PinHash.PIN_LENGTH) else t.repeatPin,
        message = message,
        extraAction = t.cancel to onDone,
        onComplete = { pin ->
            when (first) {
                null -> {
                    first = pin
                    message = null
                }
                pin -> scope.launch {
                    // Whoever sets the PIN is already inside.
                    container.appLock.unlock()
                    container.settings.setPin(withContext(Dispatchers.Default) { PinHash.create(pin) })
                    onDone()
                }
                else -> {
                    first = null
                    message = t.pinsDifferent
                }
            }
        },
    )
}

@Composable
private fun Mark() = MascotFigure(88.dp)

@Composable
private fun PinPad(
    title: String,
    message: String?,
    onComplete: (String) -> Unit,
    enabled: Boolean = true,
    extraAction: Pair<String, () -> Unit>? = null,
) {
    val t = LocalStrings.current
    var pin by remember { mutableStateOf("") }
    fun press(digit: Char) {
        if (!enabled || pin.length >= PinHash.PIN_LENGTH) return
        pin += digit
        if (pin.length == PinHash.PIN_LENGTH) {
            onComplete(pin)
            pin = ""
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Mark()
        Text(title, Modifier.padding(top = Space.xl), style = MaterialTheme.typography.headlineSmall)
        Row(
            Modifier
                .padding(vertical = Space.xl)
                .clearAndSetSemantics { contentDescription = t.digitsEntered(pin.length, PinHash.PIN_LENGTH) },
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            repeat(PinHash.PIN_LENGTH) { i ->
                val fresh = MaterialTheme.signals.fresh
                val outline = MaterialTheme.colorScheme.outline
                Spacer(
                    Modifier
                        .size(16.dp)
                        .then(
                            if (i < pin.length) Modifier.background(fresh, BloomShape)
                            else Modifier.border(1.5.dp, outline, CircleShape),
                        ),
                )
            }
        }
        Text(
            if (enabled) message.orEmpty() else t.checking,
            Modifier
                .padding(bottom = Space.l)
                .semantics { liveRegion = LiveRegionMode.Polite },
            minLines = 2,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // A keypad runs from left to right in every language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            listOf("123", "456", "789", " 0<").forEach { row ->
                Row(Modifier.padding(bottom = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                    row.forEach { key ->
                        when (key) {
                            ' ' -> Spacer(Modifier.size(72.dp))
                            '<' -> Key({ pin = pin.dropLast(1) }, Modifier.semantics { contentDescription = t.delete }) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, null)
                            }
                            else -> Key({ press(key) }) { Text("$key", style = MaterialTheme.typography.headlineMedium) }
                        }
                    }
                }
            }
        }
        extraAction?.let { (label, action) -> TextButton(action) { Text(label) } }
    }
}

@Composable
private fun Key(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(onClick, modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
