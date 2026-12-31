package com.stopsmoking.app.core.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.feature.smoking.domain.Announcement
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** iOS keeps the whole plan and shows each notification itself. It holds at most 64 per app. */
class IosNotifications : PhoneNotifications {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    // The center does not keep its delegate alive.
    private val foreground = ShowInForeground()

    init {
        center.delegate = foreground
    }

    override suspend fun allowed(): Boolean = suspendCancellableCoroutine { waiting ->
        center.getNotificationSettingsWithCompletionHandler {
            waiting.resume(it?.authorizationStatus == UNAuthorizationStatusAuthorized)
        }
    }

    override suspend fun plan(missed: List<Announcement>, upcoming: List<Planned>, strings: Strings) {
        center.removeAllPendingNotificationRequests()
        val now = Clock.System.now()
        upcoming.forEach { (at, announcement) ->
            val content = UNMutableNotificationContent().apply {
                setTitle(announcement.title)
                setBody(announcement.text)
                setSound(UNNotificationSound.defaultSound)
            }
            val seconds = (at - now).toDouble(DurationUnit.SECONDS).coerceAtLeast(1.0)
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(announcement.id, content, trigger), null)
        }
    }
}

/** Without this, iOS stays silent while the app is open. */
private class ShowInForeground : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) = withCompletionHandler(
        UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound,
    )
}

@Composable
actual fun rememberNotificationRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onResult)
    return {
        UNUserNotificationCenter.currentNotificationCenter()
            .requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
                dispatch_async(dispatch_get_main_queue()) { current(granted) }
            }
    }
}

@Composable
actual fun rememberNotificationSettings(): () -> Unit = {
    NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
        UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
