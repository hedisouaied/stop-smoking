package com.stopsmoking.app

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.stopsmoking.app.core.notifications.AndroidNotifications
import com.stopsmoking.app.core.notifications.Planned
import com.stopsmoking.app.feature.smoking.domain.Announcements
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows.shadowOf

class AndroidNotificationsTest : PlatformTest() {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val phone = AndroidNotifications(app)

    @Test fun `shows what is due and sets one alarm for the next`() = runTest {
        val start = at("2027-01-01T08:00:00")
        val plan = Announcements.all.map { Planned(start + it.after, it) }
        phone.plan(plan.take(3).map { it.announcement }, plan.drop(3))
        phone.plan(emptyList(), plan.drop(3))
        assertEquals(3, manager.size())
        val first = manager.getNotification(plan.first().announcement.id, 0)
        assertEquals("Recovery: Heart rate comes down", first.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(plan[3].at.toEpochMilliseconds(), alarms.scheduledAlarms.single().triggerAtMs)
        phone.plan(emptyList(), emptyList())
        assertNull(alarms.peekNextScheduledAlarm())
    }
}
