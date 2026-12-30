@file:OptIn(ExperimentalForeignApi::class)

package com.stopsmoking.app

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.open
import com.stopsmoking.app.core.notifications.IosNotifications
import com.stopsmoking.app.core.platform.windowScene
import com.stopsmoking.app.core.settings.ThemePreference
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelAlert
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime_nsec_np

private val container by lazy { iosContainer() }
private val curtain by lazy { Curtain() }

/** Entry point for the Swift side: the whole app as one view controller. */
fun mainViewController(): UIViewController {
    curtain
    lateinit var controller: UIViewController
    controller = ComposeUIViewController {
        StopSmokingApp(container) { settings, _ ->
            LaunchedEffect(settings.theme) {
                // Also decides whether the clock and battery are drawn light or dark.
                controller.view.window?.overrideUserInterfaceStyle = when (settings.theme) {
                    ThemePreference.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
                    ThemePreference.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
                    ThemePreference.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
                }
            }
            LaunchedEffect(settings.lockEnabled) { curtain.enabled = settings.lockEnabled }
        }
    }
    return controller
}

private fun iosContainer(): AppContainer {
    val folder = dataFolder()
    return AppContainer(
        Room.databaseBuilder<StopSmokingDatabase>("$folder/${StopSmokingDatabase.NAME}").setDriver(BundledSQLiteDriver()).open(),
        PreferenceDataStoreFactory.createWithPath { "$folder/settings.preferences_pb".toPath() },
        NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
        IosNotifications(),
    )
}

/** Private to the app and left out of iCloud and computer backups, like on Android. */
private fun dataFolder(): String {
    val files = NSFileManager.defaultManager
    val support = files.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null)
    val folder: NSURL = checkNotNull(support?.URLByAppendingPathComponent("StopSmoking")) { "No storage available" }
    files.createDirectoryAtURL(folder, withIntermediateDirectories = true, attributes = null, error = null)
    folder.setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
    return checkNotNull(folder.path)
}

/** Tells the lock when the app is left, and hides a locked app in the app switcher. */
private class Curtain {
    var enabled = false
    private var window: UIWindow? = null

    init {
        // Keeps counting while the phone sleeps, and the user cannot turn it back.
        fun elapsedMillis() = (clock_gettime_nsec_np(CLOCK_MONOTONIC.toUInt()) / 1_000_000u).toLong()
        on(UIApplicationDidEnterBackgroundNotification) { container.appLock.onBackground(elapsedMillis()) }
        on(UIApplicationWillEnterForegroundNotification) { container.appLock.onForeground(elapsedMillis()) }
        on(UIApplicationWillResignActiveNotification) { if (enabled) close() }
        on(UIApplicationDidBecomeActiveNotification) { open() }
    }

    private fun close() {
        val scene = windowScene() ?: return
        window = UIWindow(windowScene = scene).apply {
            windowLevel = UIWindowLevelAlert + 1
            backgroundColor = UIColor(red = 15 / 255.0, green = 26 / 255.0, blue = 21 / 255.0, alpha = 1.0)
            rootViewController = UIViewController()
            hidden = false
        }
    }

    private fun open() {
        window?.hidden = true
        window = null
    }

    private fun on(name: String?, action: () -> Unit) {
        NSNotificationCenter.defaultCenter.addObserverForName(name, null, NSOperationQueue.mainQueue) { action() }
    }
}
