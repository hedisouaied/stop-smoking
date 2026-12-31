package com.stopsmoking.app.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.stopsmoking.app.ContainerOwner
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.feature.smoking.domain.Announcement
import com.stopsmoking.shared.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** One alarm at a time, for the next announcement; when it rings, [AchievementReceiver] plans again. */
class AndroidNotifications(private val context: Context) : PhoneNotifications {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override suspend fun allowed(): Boolean = manager.areNotificationsEnabled()

    override suspend fun plan(missed: List<Announcement>, upcoming: List<Planned>, strings: Strings) {
        // Known to the system again on every plan, so that its name follows the language.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, strings.notificationChannel, NotificationManager.IMPORTANCE_DEFAULT),
        )
        missed.forEach(::show)
        val alarm = PendingIntent.getBroadcast(
            context, 0, Intent(context, AchievementReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val next = upcoming.minByOrNull { it.at }
        // Both kinds ring while the phone sleeps. Android may hold back an inexact one for up to an hour.
        when {
            next == null -> alarms.cancel(alarm)
            alarms.canScheduleExactAlarms() ->
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at.toEpochMilliseconds(), alarm)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at.toEpochMilliseconds(), alarm)
        }
    }

    private fun show(announcement: Announcement) {
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        manager.notify(
            announcement.id, 0,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(0xFF187246.toInt())
                .setContentTitle(announcement.title)
                .setContentText(announcement.text)
                .setStyle(Notification.BigTextStyle().bigText(announcement.text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val CHANNEL = "achievements"
    }
}

/** Woken by the alarm, and after a restart or an app update, which both erase alarms. */
class AchievementReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as ContainerOwner).container
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                container.announcer.sync()
            } finally {
                pending.finish()
            }
        }
    }
}

@Composable
actual fun rememberNotificationRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

@Composable
actual fun rememberNotificationSettings(): () -> Unit {
    val context = LocalContext.current
    return {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
}
