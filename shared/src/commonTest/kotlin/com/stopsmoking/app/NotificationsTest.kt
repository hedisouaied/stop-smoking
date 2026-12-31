package com.stopsmoking.app

import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.notifications.Announcer
import com.stopsmoking.app.core.notifications.PhoneNotifications
import com.stopsmoking.app.core.notifications.Planned
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.domain.Announcement
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.announcements
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class NotificationsTest : PlatformTest() {
    private class FakePhone : PhoneNotifications {
        var allowed = true
        val shown = mutableListOf<String>()
        var upcoming = emptyList<Planned>()
        override suspend fun allowed() = allowed
        override suspend fun plan(missed: List<Announcement>, upcoming: List<Planned>, strings: Strings) {
            shown += missed.map { it.id }
            this.upcoming = upcoming
        }
    }

    private val clock = FakeClock(at("2027-01-01T08:00:00"))
    private val db = memoryDatabase()
    private val smoking = SmokingRepository(db, XpLedger(db.progressDao()), clock)
    private val settings = SettingsRepository(temporaryStore())
    private val phone = FakePhone()
    private val announcer = Announcer(smoking, settings, phone, clock)

    @AfterTest fun close() = db.close()

    @Test fun `every badge and every phase has one notification and iOS can hold them all`() {
        for (language in Language.entries) {
            val all = language.strings.announcements()
            assertEquals(SmokeFreeMilestones.all.size + Recovery.points.size, all.size)
            assertEquals(all.size, all.map { it.id }.toSet().size)
            assertTrue(all.size <= 64)
            assertTrue(all.all { it.title.isNotBlank() && it.text.isNotBlank() })
        }
    }

    @Test fun `nothing is planned before a streak runs`() = runTest {
        announcer.sync()
        assertTrue(phone.upcoming.isEmpty())
    }

    @Test fun `each one is shown once at its time`() = runTest {
        val start = clock.now()
        smoking.start()
        announcer.sync()
        assertEquals(58, phone.upcoming.size)
        assertEquals(start + 20.minutes, phone.upcoming.first().at)
        clock.advance(20.minutes)
        repeat(2) { announcer.sync() }
        assertEquals(listOf("phase-20"), phone.shown)
        clock.advance(100.minutes) // The phone was off for a while.
        announcer.sync()
        assertEquals(listOf("phase-20", "badge-1h", "phase-60", "badge-2h", "phase-120"), phone.shown)
        assertEquals(start + 4.hours, phone.upcoming.first().at)
    }

    @Test fun `another language replaces the texts of the plan but shows nothing again`() = runTest {
        smoking.start()
        settings.setLanguage(Language.FRENCH)
        clock.advance(20.minutes)
        announcer.sync()
        assertEquals("Récupération\u00A0: Le nettoyage commence", phone.upcoming.first { it.announcement.id == "phase-60" }.announcement.title)
        val before = phone.shown.size
        settings.setLanguage(Language.ARABIC)
        announcer.sync()
        assertEquals("التعافي: بداية التنظيف", phone.upcoming.first { it.announcement.id == "phase-60" }.announcement.title)
        assertEquals(before, phone.shown.size)
    }

    @Test fun `a cigarette plans the new streak and undo brings the old plan back`() = runTest {
        val start = clock.now()
        smoking.start()
        clock.advance(2.days)
        announcer.sync()
        assertTrue(phone.shown.isEmpty()) // An older streak does not replay its past.
        smoking.register()
        announcer.sync()
        assertEquals(clock.now() + 20.minutes, phone.upcoming.first().at)
        clock.advance(5.minutes)
        smoking.undoLast()
        announcer.sync()
        assertEquals(start + 3.days, phone.upcoming.first().at)
        assertTrue(phone.shown.isEmpty())
    }

    @Test fun `switched off or blocked means nothing is planned or caught up later`() = runTest {
        smoking.start()
        announcer.sync()
        settings.setNotifications(false)
        announcer.sync()
        assertTrue(phone.upcoming.isEmpty())
        clock.advance(1.days)
        settings.setNotifications(true)
        phone.allowed = false
        announcer.sync()
        assertTrue(phone.upcoming.isEmpty())
        phone.allowed = true
        announcer.sync()
        assertEquals(2.days, phone.upcoming.first().announcement.after)
        assertTrue(phone.shown.isEmpty())
    }
}
