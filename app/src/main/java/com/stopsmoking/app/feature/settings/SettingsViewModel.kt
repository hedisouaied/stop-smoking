package com.stopsmoking.app.feature.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopsmoking.app.AppContainer
import com.stopsmoking.app.core.backup.BackupException
import com.stopsmoking.app.core.settings.AppSettings
import com.stopsmoking.app.core.settings.ThemePreference
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val container: AppContainer,
    private val files: ContentResolver,
) : ViewModel() {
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

    fun removePin() = launch { settings.removePin() }

    fun prepareExport(password: String) {
        exportPassword = password
    }

    fun export(target: Uri?) = launch {
        val password = exportPassword
        exportPassword = null
        if (target == null) return@launch
        if (password == null) {
            messageChannel.send("The export was interrupted. Start it again.")
            return@launch
        }
        val saved = try {
            val bytes = container.backup.export(password)
            withContext(Dispatchers.IO) { files.openOutputStream(target, "wt")?.use { it.write(bytes) } != null }
        } catch (_: IOException) {
            false
        }
        messageChannel.send(if (saved) "Backup saved." else "The file could not be written. Try another folder.")
    }

    fun restore(source: Uri, password: String) = launch {
        val message = try {
            val bytes = withContext(Dispatchers.IO) { files.openInputStream(source)?.use { it.readBytes() } }
                ?: throw IOException()
            container.backup.restore(bytes, password)
            container.smoking.settle()
            "Backup restored."
        } catch (e: BackupException) {
            "${e.message} Nothing was changed."
        } catch (_: IOException) {
            "The file could not be read. Nothing was changed."
        }
        messageChannel.send(message)
    }

    fun clearAll() = launch {
        container.backup.clearEverything()
        container.smoking.settle()
        messageChannel.send("All data cleared.")
    }

    private fun launch(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) {
        viewModelScope.launch(block = block)
    }
}
