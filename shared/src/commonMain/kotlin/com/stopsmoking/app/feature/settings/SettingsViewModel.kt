package com.stopsmoking.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopsmoking.app.AppContainer
import com.stopsmoking.app.core.backup.BackupException
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.platform.BackupSource
import com.stopsmoking.app.core.platform.BackupTarget
import com.stopsmoking.app.core.platform.SaveResult
import com.stopsmoking.app.core.settings.AppSettings
import com.stopsmoking.app.core.settings.ThemePreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settings
    private val messageChannel = Channel<(Strings) -> String>(Channel.BUFFERED)

    /** Each picks its text from the language in use. */
    val messages: Flow<(Strings) -> String> = messageChannel.receiveAsFlow()

    // Held only between choosing the password and choosing the file.
    private var exportPassword: String? = null

    val state: StateFlow<AppSettings?> =
        settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTheme(theme: ThemePreference) = launch { settings.setTheme(theme) }
    fun setLanguage(language: Language) = launch { settings.setLanguage(language) }
    fun setBiometric(enabled: Boolean) = launch {
        if (enabled) container.appLock.unlock()
        settings.setBiometric(enabled)
    }

    fun setNotifications(enabled: Boolean) = launch { settings.setNotifications(enabled) }

    fun removePin() = launch { settings.removePin() }

    fun prepareExport(password: String) {
        exportPassword = password
    }

    fun export(target: BackupTarget?) = launch {
        val password = exportPassword
        exportPassword = null
        if (target == null) return@launch
        if (password == null) {
            messageChannel.send { it.exportInterrupted }
            return@launch
        }
        when (target.write(container.backup.export(password))) {
            SaveResult.SAVED -> messageChannel.send { it.exportSaved }
            SaveResult.FAILED -> messageChannel.send { it.exportFailed }
            SaveResult.CANCELLED -> Unit
        }
    }

    fun restore(source: BackupSource, password: String) = launch {
        val bytes = source.read()
        val message: (Strings) -> String = if (bytes == null) ({ it.restoreUnreadable }) else try {
            container.backup.restore(bytes, password)
            container.smoking.settle()
            ({ it.restored })
        } catch (e: BackupException) {
            ({ it.of(e.problem) })
        }
        messageChannel.send(message)
    }

    fun clearAll() = launch {
        container.backup.clearEverything()
        container.smoking.settle()
        messageChannel.send { it.cleared }
    }

    private fun launch(block: suspend CoroutineScope.() -> Unit) {
        viewModelScope.launch(block = block)
    }
}
