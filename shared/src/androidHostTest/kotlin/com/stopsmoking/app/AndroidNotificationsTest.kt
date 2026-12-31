package com.stopsmoking.app

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.stopsmoking.app.core.i18n.English
import com.stopsmoking.app.core.notifications.AndroidNotifications
import com.stopsmoking.app.core.notifications.Planned
import com.stopsmoking.app.feature.smoking.domain.announcements
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

class AndroidNotificationsTest : PlatformTest() {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val phone = AndroidNotifications(app)

    @Test fun `shows what is due and sets one alarm for the next`() = runTest {
        val start = at("2027-01-01T08:00:00")
        val plan = English.announcements().map { Planned(start + it.after, it) }
        phone.plan(plan.take(3).map { it.announcement }, plan.drop(3), English)
        phone.plan(emptyList(), plan.drop(3), English)
        assertEquals(3, manager.size())
        val first = manager.getNotification(plan.first().announcement.id, 0)
        assertEquals("Recovery: Heart rate comes down", first.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(plan[3].at.toEpochMilliseconds(), alarms.scheduledAlarms.single().triggerAtMs)
        phone.plan(emptyList(), emptyList(), English)
        assertNull(alarms.peekNextScheduledAlarm())
    }

    @Test fun `the alarm is exact and still set when the phone forbids exact ones`() = runTest {
        val next = English.announcements().take(1).map { Planned(at("2027-01-01T08:20:00"), it) }
        for ((allowed, window) in listOf(true to 0L, false to -1L)) { // -1 lets Android choose the moment.
            ShadowAlarmManager.setCanScheduleExactAlarms(allowed)
            phone.plan(emptyList(), next, English)
            val alarm = alarms.scheduledAlarms.single()
            assertEquals(next.single().at.toEpochMilliseconds(), alarm.triggerAtMs)
            assertEquals(window, alarm.windowLengthMs)
        }
    }
}
