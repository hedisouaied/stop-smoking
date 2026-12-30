package com.stopsmoking.app.core.platform

import androidx.compose.runtime.Composable

/** Android's back button or gesture. An iPhone has none, so nothing happens there. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Sends the app to the background; does nothing on iOS, where apps may not do that. */
@Composable
expect fun rememberLeaveApp(): () -> Unit

/** The screen stays lit while this is shown. */
@Composable
expect fun KeepScreenOn()

enum class SaveResult { SAVED, FAILED, CANCELLED }

/** Where a backup goes. Android has already asked for the place; iOS asks once the file exists. */
fun interface BackupTarget {
    suspend fun write(bytes: ByteArray): SaveResult
}

/** A file the user picked; null when it cannot be read. */
fun interface BackupSource {
    suspend fun read(): ByteArray?
}

/** Returns a function that asks where to save the file named by its argument. Null means cancelled. */
@Composable
expect fun rememberBackupSaver(onTarget: (BackupTarget?) -> Unit): (name: String) -> Unit

/** Returns a function that asks for a file to open. Null means cancelled. */
@Composable
expect fun rememberBackupOpener(onSource: (BackupSource?) -> Unit): () -> Unit
