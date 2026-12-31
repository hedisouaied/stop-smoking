package com.stopsmoking.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stopsmoking.app.LocalAppContainer
import com.stopsmoking.app.core.backup.BackupCrypto
import com.stopsmoking.app.core.design.ListPanel
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.i18n.APP_NAME
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.notifications.rememberNotificationRequest
import com.stopsmoking.app.core.notifications.rememberNotificationSettings
import com.stopsmoking.app.core.platform.BackupSource
import com.stopsmoking.app.core.platform.rememberBackupOpener
import com.stopsmoking.app.core.platform.rememberBackupSaver
import com.stopsmoking.app.core.security.LocalAppLocked
import com.stopsmoking.app.core.security.rememberBiometrics
import com.stopsmoking.app.core.settings.ThemePreference
import kotlinx.coroutines.launch

private enum class Dialog { EXPORT, RESTORE, CLEAR, REMOVE_PIN }

@Composable
fun SettingsScreen(onBack: () -> Unit, onSetPin: () -> Unit) {
    val t = LocalStrings.current
    val container = LocalAppContainer.current
    val biometrics = rememberBiometrics()
    val model = viewModel { SettingsViewModel(container) }
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    var restoreFrom by remember { mutableStateOf<BackupSource?>(null) }

    LaunchedEffect(model, t) { model.messages.collect { snackbar.showSnackbar(it(t)) } }

    val saveFile = rememberBackupSaver { target -> model.export(target) }
    val openFile = rememberBackupOpener { source ->
        restoreFrom = source
        if (source != null) dialog = Dialog.RESTORE
    }

    val scope = rememberCoroutineScope()
    var allowed by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(lifecycle) {
        // Read again after a visit to the phone's settings.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { allowed = container.announcer.allowed() }
    }
    val openPhoneSettings = rememberNotificationSettings()
    val requestNotifications = rememberNotificationRequest { granted ->
        allowed = granted
        scope.launch {
            container.announcer.sync()
            if (!granted) {
                val answer = snackbar.showSnackbar(t.notificationsBlockedMessage, actionLabel = t.openSettings)
                if (answer == SnackbarResult.ActionPerformed) openPhoneSettings()
            }
        }
    }

    val s = state ?: return
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, contentWindowInsets = WindowInsets(0)) { padding ->
        Page(
            Modifier
                .padding(padding)
                .statusBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                IconButton(onBack, Modifier.offset(x = -Space.m)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t.back)
                }
                Text(
                    t.settings,
                    Modifier
                        .offset(x = -Space.m)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                )
            }

            SectionTitle(t.privacy)
            ListPanel {
                SwitchRow(t.pin, t.pinNote, s.pinEnabled) {
                    if (it) onSetPin() else dialog = Dialog.REMOVE_PIN
                }
                val biometric = biometrics.available()
                SwitchRow(
                    t.biometric,
                    when {
                        !biometric && !s.biometricEnabled -> biometrics.setUpHint
                        s.pinEnabled -> t.biometricWithPin
                        else -> t.biometricWithoutPin
                    },
                    s.biometricEnabled,
                    enabled = biometric || s.biometricEnabled,
                    last = true,
                ) { on ->
                    if (on) {
                        biometrics.prompt(t.biometricTurnOn, s.pinEnabled) {
                            model.setBiometric(true)
                        }
                    } else {
                        model.setBiometric(false)
                    }
                }
            }

            SectionTitle(t.notifications)
            ListPanel {
                SwitchRow(
                    t.notificationChannel,
                    if (s.notifications && !allowed) t.notificationsBlocked else t.notificationsNote,
                    s.notifications && allowed,
                    last = true,
                ) { on ->
                    model.setNotifications(on)
                    if (on && !allowed) requestNotifications()
                }
            }

            SectionTitle(t.language)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Language.entries.forEachIndexed { i, language ->
                    SegmentedButton(
                        selected = s.spoken == language,
                        onClick = { model.setLanguage(language) },
                        shape = SegmentedButtonDefaults.itemShape(i, Language.entries.size),
                    ) { Text(language.ownName, maxLines = 1, softWrap = false) }
                }
            }

            SectionTitle(t.appearance)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { i, theme ->
                    SegmentedButton(
                        selected = s.theme == theme,
                        onClick = { model.setTheme(theme) },
                        shape = SegmentedButtonDefaults.itemShape(i, ThemePreference.entries.size),
                    ) { Text(t.of(theme)) }
                }
            }

            SectionTitle(t.yourData)
            ListPanel {
                ActionRow(t.export, t.exportNote) { dialog = Dialog.EXPORT }
                ActionRow(t.restore, t.restoreNote) { openFile() }
                ActionRow(t.clear, t.clearNote, danger = true, last = true) {
                    dialog = Dialog.CLEAR
                }
            }
            Text(
                t.privacyNote,
                Modifier.padding(top = Space.l),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "$APP_NAME ${container.version}. ${t.tagline}",
                Modifier.padding(top = Space.s),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val close = { dialog = null }
    when (dialog.takeUnless { LocalAppLocked.current }) {
        Dialog.EXPORT -> PasswordDialog(
            title = t.exportTitle,
            body = t.exportText,
            confirm = t.exportConfirm,
            repeat = true,
            onDismiss = close,
        ) {
            close()
            model.prepareExport(it)
            saveFile("exsmoker-${container.clock.today()}.exsmoker")
        }
        Dialog.RESTORE -> PasswordDialog(
            title = t.restoreTitle,
            body = t.restoreText,
            confirm = t.restoreConfirm,
            repeat = false,
            onDismiss = close,
        ) { password ->
            close()
            restoreFrom?.let { model.restore(it, password) }
        }
        Dialog.CLEAR -> ConfirmDialog(
            t.clearTitle,
            t.clearText,
            t.clearConfirm,
            close,
        ) { model.clearAll(); close() }
        Dialog.REMOVE_PIN -> ConfirmDialog(
            t.removePinTitle,
            if (s.biometricEnabled) t.removePinKeepsBiometric else t.removePinOpen,
            t.removePinConfirm,
            close,
        ) { model.removePin(); close() }
        null -> Unit
    }
}

@Composable
private fun RowText(title: String, detail: String, modifier: Modifier, danger: Boolean = false) {
    Column(modifier) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean = true,
    last: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled, Role.Switch, onValueChange = onChange)
            .heightIn(min = 64.dp)
            .padding(vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        RowText(title, detail, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ActionRow(
    title: String,
    detail: String,
    value: String? = null,
    danger: Boolean = false,
    last: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        RowText(title, detail, Modifier.weight(1f), danger)
        if (value != null) Text(value, style = MaterialTheme.typography.titleLarge)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ConfirmDialog(title: String, body: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(confirm) }
        },
        dismissButton = { TextButton(onDismiss) { Text(LocalStrings.current.cancel) } },
    )
}

@Composable
private fun PasswordDialog(
    title: String,
    body: String,
    confirm: String,
    repeat: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val t = LocalStrings.current
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val longEnough = password.length >= BackupCrypto.MIN_PASSWORD
    val valid = longEnough && (!repeat || password == again)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                Text(body)
                PasswordField(t.password, password, t.passwordHint(BackupCrypto.MIN_PASSWORD), false) { password = it }
                if (repeat) {
                    val different = again.isNotEmpty() && again != password
                    PasswordField(t.passwordRepeat, again, if (different) t.passwordDifferent else "", different) {
                        again = it
                    }
                }
            }
        },
        confirmButton = { TextButton({ onConfirm(password) }, enabled = valid) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text(LocalStrings.current.cancel) } },
    )
}

@Composable
private fun PasswordField(label: String, value: String, hint: String, error: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = { Text(hint) },
        isError = error,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )
}
