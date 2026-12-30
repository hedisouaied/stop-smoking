@file:OptIn(ExperimentalForeignApi::class)

package com.stopsmoking.app.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.coroutines.resume
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject
import platform.posix.memcpy

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

@Composable
actual fun rememberLeaveApp(): () -> Unit = {}

@Composable
actual fun KeepScreenOn() = DisposableEffect(Unit) {
    UIApplication.sharedApplication.idleTimerDisabled = true
    onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
}

@Composable
actual fun rememberBackupSaver(onTarget: (BackupTarget?) -> Unit): (name: String) -> Unit {
    val current by rememberUpdatedState(onTarget)
    val picker = remember { FilePicker() }
    return { name -> current(BackupTarget { bytes -> picker.save(name, bytes) }) }
}

@Composable
actual fun rememberBackupOpener(onSource: (BackupSource?) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onSource)
    val picker = remember { FilePicker() }
    return {
        picker.show(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true)) { url ->
            current(url?.let { BackupSource { withContext(Dispatchers.Default) { read(it) } } })
        }
    }
}

/** The system's Files sheet. */
private class FilePicker {
    // UIKit does not keep its delegates alive, so the running one is held here.
    private var delegate: Delegate? = null

    suspend fun save(name: String, bytes: ByteArray): SaveResult {
        val file = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(name) ?: return SaveResult.FAILED
        if (!withContext(Dispatchers.Default) { bytes.toData().writeToURL(file, atomically = true) }) return SaveResult.FAILED
        return try {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { waiting ->
                    val shown = show(UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true)) { url ->
                        waiting.resume(if (url != null) SaveResult.SAVED else SaveResult.CANCELLED)
                    }
                    if (!shown) waiting.resume(SaveResult.FAILED)
                }
            }
        } finally {
            NSFileManager.defaultManager.removeItemAtURL(file, null)
        }
    }

    /** False when there is no window to show it on; [onResult] is then never called. */
    fun show(picker: UIDocumentPickerViewController, onResult: (NSURL?) -> Unit): Boolean {
        val host = topController() ?: return false
        delegate = Delegate {
            delegate = null
            onResult(it)
        }
        picker.delegate = delegate
        host.presentViewController(picker, animated = true, completion = null)
        return true
    }

    private class Delegate(private val onResult: (NSURL?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) =
            onResult(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onResult(null)
    }
}

internal fun windowScene(): UIWindowScene? =
    UIApplication.sharedApplication.connectedScenes.firstNotNullOfOrNull { it as? UIWindowScene }

private fun topController(): UIViewController? {
    val windows = windowScene()?.windows?.filterIsInstance<UIWindow>().orEmpty()
    var top = (windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull())?.rootViewController
    while (true) top = top?.presentedViewController ?: return top
}

/** The picker hands over a private copy, which is removed once read. */
private fun read(url: NSURL): ByteArray? {
    val bytes = NSData.dataWithContentsOfURL(url)?.toBytes()
    NSFileManager.defaultManager.removeItemAtURL(url, null)
    return bytes
}

@OptIn(BetaInteropApi::class)
private fun ByteArray.toData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

private fun NSData.toBytes(): ByteArray = ByteArray(length.toInt()).also { target ->
    if (target.isNotEmpty()) target.usePinned { memcpy(it.addressOf(0), bytes, length) }
}
