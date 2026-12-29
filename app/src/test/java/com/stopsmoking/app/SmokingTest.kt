package com.stopsmoking.app

import android.app.Application
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingCategory.CHICHA
import com.stopsmoking.app.feature.smoking.data.SmokingCategory.CIGARETTE
import com.stopsmoking.app.feature.smoking.data.SmokingCategory.VAPE
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.data.SpendingPeriod
import com.stopsmoking.app.feature.smoking.domain.LungStage
import com.stopsmoking.app.feature.smoking.domain.MoneySaved
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SmokingRepositoryTest {
    private val clock = FakeClock(at("2027-01-01T08:00:00"))
    private val db = memoryDatabase()
    private val dao = db.smokingDao()
    private val progress = db.progressDao()
    private val repository = SmokingRepository(db, XpLedger(progress), clock)

    @After fun close() = db.close()

    private suspend fun stats() = SmokingStatsCalculator.compute(
        dao.allEvents(), dao.allAttempts(), clock.today().year, clock.now(), clock.zone(),
    )

    @Test fun `nothing is counted before the challenge starts`() = runTest {
        clock.advance(Duration.ofDays(30))
        repository.settle()
        assertTrue(dao.allAttempts().isEmpty())
        assertNull(stats().smokeFreeRate)
        assertNull(stats().currentStreak)
        assertEquals(0, progress.totalXp())
    }

    @Test fun `each category is stored with its moment and ends the streak`() = runTest {
        repository.start()
        for (category in SmokingCategory.entries) {
            clock.advance(Duration.ofDays(2))
            repository.register(category)
            assertEquals(Duration.ZERO, stats().currentStreak)
            assertEquals(clock.now(), dao.lastEvent()!!.timestamp)
        }
        assertEquals(mapOf(CIGARETTE to 1, CHICHA to 1, VAPE to 1), stats().perCategory)
        assertEquals(3, stats().totalEvents)
        assertEquals(3, stats().interruptedStreaks)
        assertEquals(Duration.ofDays(2), stats().averageInterval)
    }

    @Test fun `an event keeps history, longest streak and xp, and clears the milestones`() = runTest {
        repository.start()
        clock.advance(Duration.ofDays(8))
        repository.settle()
        assertEquals(3, stats().milestonesNow)
        val xp = progress.totalXp()
        assertEquals(20 + 50 + 100 + 8 * SmokingRepository.SMOKE_FREE_DAY_XP, xp)
        repository.register(CIGARETTE)
        assertEquals(0, stats().milestonesNow)
        assertEquals(xp, progress.totalXp())
        val (ended, active) = dao.allAttempts()
        assertEquals(StreakStatus.SUCCESSFUL, ended.status)
        assertEquals(7, ended.milestoneReached)
        assertEquals(StreakStatus.ACTIVE, active.status)
        clock.advance(Duration.ofHours(3))
        repository.register(VAPE)
        assertEquals(Duration.ofDays(8), stats().longestStreak)
        assertEquals(1, stats().successfulStreaks)
        assertEquals(2, stats().interruptedStreaks)
    }

    @Test fun `milestones are the ten requested ones`() =
        assertEquals(listOf(1, 3, 7, 14, 21, 30, 60, 90, 180, 365), SmokeFreeMilestones.all.map { it.days })

    @Test fun `undo brings the streak back`() = runTest {
        repository.start()
        clock.advance(Duration.ofDays(4))
        repository.settle()
        val before = dao.allAttempts()
        repository.register(CHICHA)
        clock.advance(Duration.ofMinutes(10))
        assertTrue(repository.undoLast())
        assertEquals(before, dao.allAttempts())
        repository.register(CHICHA)
        clock.advance(Duration.ofMinutes(61))
        assertFalse(repository.undoLast())
    }

    @Test fun `undoing a first event leaves the challenge unstarted`() = runTest {
        repository.register(VAPE)
        assertEquals(1, dao.allAttempts().size)
        assertTrue(repository.undoLast())
        assertTrue(dao.allAttempts().isEmpty())
    }

    @Test fun `smoke-free days exclude days with an event`() = runTest {
        repository.start() // 1 January
        clock.set("2027-01-03T10:00:00")
        repository.register(CIGARETTE)
        repository.register(CIGARETTE)
        clock.set("2027-01-05T10:00:00")
        repository.settle()
        assertEquals(5, stats().trackedDays)
        assertEquals(4, stats().smokeFreeDays)
        val paid = progress.allAwards().map { it.key }.filter { it.startsWith("smoke-free") }
        assertEquals(listOf(1, 2, 4).map { "smoke-free@2027-01-0$it" }, paid)
    }

    @Test fun `earlier recoveries stay in the history with the point they reached`() = runTest {
        repository.start()
        clock.advance(Duration.ofHours(13)); repository.register(VAPE)
        clock.advance(Duration.ofDays(3)); repository.register(CIGARETTE)
        clock.advance(Duration.ofDays(20)); repository.register(CHICHA)
        val past = Recovery.previous(dao.allAttempts(), dao.allEvents(), clock.zone())
        assertEquals(listOf("2 to 12 weeks", null, "12 hours"), past.map { it.reached?.label })
        assertEquals(listOf(CHICHA, CIGARETTE, VAPE), past.map { it.endedBy })
    }
}

class RecoveryTest {
    private val start = at("2027-01-31T10:00:00")
    private fun after(duration: Duration) = Recovery.state(start, start + duration, TUNIS)

    @Test fun `points are reached at the exact time and not before`() {
        assertNull(after(Duration.ofMinutes(20).minusMillis(1)).current)
        assertEquals("20 minutes", after(Duration.ofMinutes(20)).current!!.label)
        assertEquals("12 hours", after(Duration.ofHours(12)).current!!.label)
        assertEquals("48 to 72 hours", after(Duration.ofHours(48)).current!!.label)
        assertEquals("2 to 12 weeks", after(Duration.ofDays(14)).current!!.label)
    }

    @Test fun `months and years follow the calendar`() {
        assertEquals("1 to 9 months", Recovery.state(start, at("2027-02-28T10:00:00"), TUNIS).current!!.label)
        assertEquals("1 to 9 months", Recovery.state(start, at("2028-01-31T09:59:59"), TUNIS).current!!.label)
        assertEquals("1 year", Recovery.state(start, at("2028-01-31T10:00:00"), TUNIS).current!!.label)
        val end = Recovery.state(start, at("2042-01-31T10:00:00"), TUNIS)
        assertEquals("15 years", end.current!!.label)
        assertNull(end.next)
        assertEquals(1f, end.fraction, 0f)
    }

    @Test fun `next point and remaining time`() {
        val s = after(Duration.ofHours(6))
        assertEquals("12 hours", s.next!!.label)
        assertEquals(Duration.ofHours(6), s.remaining)
        assertEquals((6 * 60 - 20) / (12 * 60 - 20f), s.fraction, 0.001f)
    }

    @Test fun `four illustrations in order`() {
        assertEquals(LungStage.START, after(Duration.ZERO).stage)
        assertEquals(LungStage.EARLY, after(Duration.ofDays(2)).stage)
        assertEquals(LungStage.PROGRESSIVE, after(Duration.ofDays(20)).stage)
        assertEquals(LungStage.LONG_TERM, after(Duration.ofDays(366)).stage)
    }
}

class MoneySavedTest {
    @Test fun `estimate spreads the usual spending over the smoke-free time`() {
        val spending = listOf(
            SmokingSpending(CIGARETTE, 8_500, SpendingPeriod.DAY),
            SmokingSpending(CHICHA, 14_000, SpendingPeriod.WEEK),
        )
        assertEquals(8_500L * 7 + 14_000, MoneySaved.estimate(spending, Duration.ofDays(7)))
        assertEquals(0L, MoneySaved.estimate(spending, Duration.ZERO))
        assertEquals(4_250L + 1_000, MoneySaved.estimate(spending, Duration.ofHours(12)))
    }

    @Test fun `a year of monthly spending is twelve months`() =
        assertEquals(12.0, MoneySaved.of(SmokingSpending(VAPE, 1_000, SpendingPeriod.MONTH), Duration.ofHours(8766)) / 1000.0, 0.001)

    @Test fun `no figures without the user's own amounts`() =
        assertNull(MoneySaved.estimate(emptyList(), Duration.ofDays(100)))
}
