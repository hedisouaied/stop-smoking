package com.stopsmoking.app.core.platform

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) =
    androidx.activity.compose.BackHandler(enabled, onBack)

@Composable
actual fun rememberLeaveApp(): () -> Unit {
    val context = LocalContext.current
    return { (context as? Activity)?.moveTaskToBack(true) }
}

@Composable
actual fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
actual fun rememberBackupSaver(onTarget: (BackupTarget?) -> Unit): (name: String) -> Unit {
    val files = LocalContext.current.applicationContext.contentResolver
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        onTarget(
            uri?.let {
                BackupTarget { bytes ->
                    withContext(Dispatchers.IO) {
                        try {
                            val stream = files.openOutputStream(uri, "wt")
                            stream?.use { it.write(bytes) }
                            if (stream != null) SaveResult.SAVED else SaveResult.FAILED
                        } catch (_: IOException) {
                            SaveResult.FAILED
                        }
                    }
                }
            },
        )
    }
    return { name -> launcher.launch(name) }
}

@Composable
actual fun rememberBackupOpener(onSource: (BackupSource?) -> Unit): () -> Unit {
    val files = LocalContext.current.applicationContext.contentResolver
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        onSource(
            uri?.let {
                BackupSource {
                    withContext(Dispatchers.IO) {
                        try {
                            files.openInputStream(uri)?.use { it.readBytes() }
                        } catch (_: IOException) {
                            null
                        }
                    }
                }
            },
        )
    }
    return { launcher.launch(arrayOf("*/*")) }
}
