package com.stopsmoking.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopsmoking.app.AppContainer
import com.stopsmoking.app.core.backup.BackupException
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
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    // Held only between choosing the password and choosing the file.
    private var exportPassword: String? = null

    val state: StateFlow<AppSettings?> =
        settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTheme(theme: ThemePreference) = launch { settings.setTheme(theme) }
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
            messageChannel.send("The export was interrupted. Start it again.")
            return@launch
        }
        when (target.write(container.backup.export(password))) {
            SaveResult.SAVED -> messageChannel.send("Backup saved.")
            SaveResult.FAILED -> messageChannel.send("The file could not be written. Try another folder.")
            SaveResult.CANCELLED -> Unit
        }
    }

    fun restore(source: BackupSource, password: String) = launch {
        val bytes = source.read()
        val message = if (bytes == null) "The file could not be read. Nothing was changed." else try {
            container.backup.restore(bytes, password)
            container.smoking.settle()
            "Backup restored."
        } catch (e: BackupException) {
            "${e.message} Nothing was changed."
        }
        messageChannel.send(message)
    }

    fun clearAll() = launch {
        container.backup.clearEverything()
        container.smoking.settle()
        messageChannel.send("All data cleared.")
    }

    private fun launch(block: suspend CoroutineScope.() -> Unit) {
        viewModelScope.launch(block = block)
    }
}
