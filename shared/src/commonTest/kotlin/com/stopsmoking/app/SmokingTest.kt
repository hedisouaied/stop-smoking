package com.stopsmoking.app

import com.stopsmoking.app.core.gamification.DailyMission
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.domain.Journey
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.PartOfDay
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import com.stopsmoking.app.feature.smoking.domain.YearDay
import com.stopsmoking.app.feature.smoking.domain.yearBoard
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class SmokingRepositoryTest : PlatformTest() {
    private val clock = FakeClock(at("2027-01-01T08:00:00"))
    private val db = memoryDatabase()
    private val dao = db.smokingDao()
    private val progress = db.progressDao()
    private val xp = XpLedger(progress)
    private val repository = SmokingRepository(db, xp, clock)

    @AfterTest fun close() = db.close()

    private suspend fun stats() = SmokingStatsCalculator.compute(
        dao.allEvents(), dao.allAttempts(), clock.today().year, clock.now(), clock.zone(),
    )

    @Test fun `nothing is counted before the challenge starts`() = runTest {
        clock.advance(30.days)
        repository.settle()
        assertTrue(dao.allAttempts().isEmpty())
        assertNull(stats().smokeFreeRate)
        assertNull(stats().averagePerDay)
        assertNull(stats().currentStreak)
        assertEquals(0, progress.totalXp())
    }

    @Test fun `each cigarette is stored with its moment and ends the streak`() = runTest {
        repository.start()
        repeat(3) {
            clock.advance(2.days)
            repository.register()
            assertEquals(Duration.ZERO, stats().currentStreak)
            assertEquals(clock.now(), dao.lastEvent()!!.timestamp)
        }
        assertEquals(3, stats().cigarettes)
        assertEquals(3, stats().successfulStreaks)
        assertEquals(2.days, stats().averageInterval)
    }

    @Test fun `a cigarette keeps history longest streak and xp and clears the badges`() = runTest {
        repository.start()
        clock.advance(8.days)
        repository.settle()
        assertEquals(12, stats().milestonesNow)
        val earned = progress.totalXp()
        val badges = SmokeFreeMilestones.reached(8.days).sumOf { it.xp }
        assertEquals(badges + 8 * DailyMission.SMOKE_FREE_DAY.xp, earned)
        repository.register()
        assertEquals(0, stats().milestonesNow)
        assertEquals(earned, progress.totalXp())
        val (ended, active) = dao.allAttempts()
        assertEquals(StreakStatus.SUCCESSFUL, ended.status)
        assertEquals(7, ended.milestoneReached)
        assertEquals(StreakStatus.ACTIVE, active.status)
        clock.advance(3.hours)
        repository.register()
        assertEquals(8.days, stats().longestStreak)
        assertEquals(1, stats().successfulStreaks)
        assertEquals(1, stats().shorterStreaks)
    }

    @Test fun `hour badges are paid once and do not make a streak count as a full day`() = runTest {
        repository.start()
        clock.advance(5.hours)
        repeat(3) { repository.settle() }
        assertEquals(20, progress.totalXp())
        repository.register()
        assertEquals(StreakStatus.FAILED, dao.allAttempts().first().status)
        assertEquals(0, dao.allAttempts().first().milestoneReached)
    }

    @Test fun `badges paid by version 1_0_0 are not paid again after the update`() = runTest {
        val start = clock.now()
        val id = dao.insertAttempt(SmokeFreeAttempt(startDate = start, milestoneReached = 3))
        for ((days, amount) in listOf(1 to 20, 3 to 50)) xp.award("smoke-streak:$id:$days", amount, start)
        clock.advance(3.days)
        repository.settle()
        val keys = progress.allAwards().map { it.key }.filter { it.startsWith("smoke-streak") }
        assertEquals(listOf("1", "3", "1h", "2h", "4h", "8h", "16h", "2").map { "smoke-streak:$id:$it" }.toSet(), keys.toSet())
        assertEquals(8, keys.size)
    }

    @Test fun `records of version 1_0_0 stay but only cigarettes are counted`() = runTest {
        repository.start()
        for (category in listOf(SmokingCategory.CHICHA, SmokingCategory.VAPE)) {
            clock.advance(1.days)
            dao.insertEvent(SmokingEvent(timestamp = clock.now(), date = clock.today(), category = category))
        }
        clock.advance(1.days)
        repository.register()
        assertEquals(3, dao.allEvents().size)
        assertEquals(1, stats().cigarettes)
        assertEquals(1, stats().smokeFreeDays) // 1 January; the days with the older records were not smoke-free.
    }

    @Test fun `undo brings the streak back`() = runTest {
        repository.start()
        clock.advance(4.days)
        repository.settle()
        val before = dao.allAttempts()
        repository.register()
        clock.advance(10.minutes)
        assertTrue(repository.undoLast())
        assertEquals(before, dao.allAttempts())
        repository.register()
        clock.advance(61.minutes)
        assertFalse(repository.undoLast())
    }

    @Test fun `undoing a first cigarette leaves the challenge unstarted`() = runTest {
        repository.register()
        assertEquals(1, dao.allAttempts().size)
        assertTrue(repository.undoLast())
        assertTrue(dao.allAttempts().isEmpty())
    }

    @Test fun `smoke-free days exclude days with a cigarette`() = runTest {
        repository.start() // 1 January
        clock.set("2027-01-03T10:00:00")
        repeat(2) { repository.register() }
        clock.set("2027-01-05T10:00:00")
        repository.settle()
        assertEquals(5, stats().trackedDays)
        assertEquals(4, stats().smokeFreeDays)
        assertEquals(0.4, stats().averagePerDay!!, 0.001)
        val paid = progress.allAwards().map { it.key }.filter { it.startsWith("smoke-free") }
        assertEquals(listOf(1, 2, 4).map { "smoke-free@2027-01-0$it" }, paid)
    }

    @Test fun `a mission is paid once a day`() = runTest {
        repeat(2) { repository.complete(DailyMission.BREATHING) }
        assertEquals(15, progress.totalXp())
        assertEquals(listOf("breathe@2027-01-01"), xp.observeCompletedMissions(clock.today()).first())
        clock.advance(1.days)
        assertTrue(xp.observeCompletedMissions(clock.today()).first().isEmpty())
        repository.complete(DailyMission.BREATHING)
        assertEquals(30, progress.totalXp())
    }
}

class BadgesTest {
    @Test fun `the 28 requested badges in order`() {
        val hours = listOf(1, 2, 4, 8, 16).map { it.hours }
        val days = listOf(1, 2, 3, 4, 5, 6, 7, 14, 21, 30, 60, 90, 120, 150, 180, 240, 300, 365, 455, 545, 730, 1460, 3650).map { it.days }
        assertEquals(hours + days, SmokeFreeMilestones.all.map { it.after })
        assertEquals(28, SmokeFreeMilestones.all.map { it.key }.toSet().size)
    }

    @Test fun `progress runs to the next badge`() {
        val start = at("2027-01-01T00:00:00")
        val s = SmokeFreeMilestones.progress(start, start + 3.hours)
        assertEquals(2.hours, s.previous!!.after)
        assertEquals(4.hours, s.next!!.after)
        assertEquals(0.75f, s.fractionOfNext, 0.001f)
        assertNull(SmokeFreeMilestones.progress(start, start + 3650.days).next)
    }
}

class RecoveryTest {
    @Test fun `thirty points in order each with a source`() {
        assertEquals(30, Recovery.points.size)
        assertEquals(Recovery.points.map { it.after }.distinct().sorted(), Recovery.points.map { it.after })
        assertTrue(Recovery.points.all { it.sources.isNotBlank() })
    }

    @Test fun `points are reached at the exact time and not before`() {
        assertNull(Recovery.reached(20.minutes - 1.milliseconds))
        assertEquals(20.minutes, Recovery.reached(20.minutes)!!.after)
        assertEquals(3650.days, Recovery.reached(3650.days)!!.after)
    }

    @Test fun `the journey starts at the first point and stays at the last`() {
        assertEquals(0, Journey(Duration.ZERO).currentIndex)
        assertEquals(12.hours, Journey(8.hours).next?.after)
        val end = Journey(9000.days)
        assertEquals(29, end.currentIndex)
        assertEquals(null, end.next)
        assertEquals(1f, end.fraction(Recovery.points.last()))
        assertEquals(0.5f, Journey(10.hours).fraction(Recovery.points[5]), 0.001f)
    }

    @Test fun `each organ shows its own points around the next one`() {
        val start = Journey(Duration.ZERO).of(Organ.LUNGS)
        assertEquals(listOf(3.days, 14.days, 30.days), start.shown.map { it.after })
        assertEquals(0, start.reached)
        val month = Journey(31.days).of(Organ.LUNGS)
        assertEquals(60.days, month.next?.after)
        assertEquals(listOf(30.days, 60.days, 90.days), month.shown.map { it.after })
        for (organ in Organ.entries) {
            val end = Journey(9000.days).of(organ)
            assertNull(end.next)
            assertEquals(end.total, end.reached)
            assertEquals(3, end.shown.size)
        }
    }

    @Test fun `the time left counts hours only near the end`() {
        assertEquals(9.days, Journey(20.days + 5.hours).timeLeft(Recovery.points[14]))
        assertEquals(7.hours, Journey(29.days + 17.hours).timeLeft(Recovery.points[14]))
        assertEquals(Duration.ZERO, Journey(40.days).timeLeft(Recovery.points[14]))
    }
}

class SmokingStatsTest {
    private var id = 0L
    private fun smoked(local: String) = at(local).let { SmokingEvent(++id, it, LocalDate.parse(local.take(10)), SmokingCategory.CIGARETTE) }
    private fun compute(events: List<SmokingEvent>, now: String) = SmokingStatsCalculator.compute(
        events, listOf(SmokeFreeAttempt(id = 1, startDate = at("2027-01-01T00:00:00"))), 2027, at(now), TUNIS,
    )

    @Test fun `a running month is compared with the same days of the month before`() {
        val events = List(10) { smoked("2027-01-05T1$it:00:00") } + smoked("2027-01-30T10:00:00") + List(4) { smoked("2027-02-02T1$it:00:00") }
        val s = compute(events, "2027-02-10T12:00:00")
        assertEquals(60.0, s.currentMonth!!.reductionPercent!!, 0.001)
        assertEquals(listOf(11, 4), s.months.take(2).map { it.cigarettes })
        assertNull(s.months[0].reductionPercent)
    }

    @Test fun `parts of the day cover all 24 hours`() {
        val events = List(24) { smoked("2027-01-02T${it.toString().padStart(2, '0')}:30:00") }
        val parts = compute(events, "2027-01-03T12:00:00").partsOfDay
        assertEquals(mapOf(PartOfDay.MORNING to 7, PartOfDay.AFTERNOON to 6, PartOfDay.EVENING to 5, PartOfDay.NIGHT to 6), parts)
    }

    @Test fun `the last days mark what was not tracked`() {
        val days = SmokingStatsCalculator.lastDays(3, listOf(smoked("2027-01-02T10:00:00")), LocalDate(2027, 1, 2), LocalDate(2027, 1, 3))
        assertEquals(listOf(0, 1, 0), days.map { it.cigarettes })
        assertEquals(listOf(false, true, true), days.map { it.tracked })
    }

    @Test fun `the year board separates free and smoked days`() {
        val board = yearBoard(2027, LocalDate(2027, 1, 2), LocalDate(2027, 1, 4), setOf(LocalDate(2027, 1, 3)))
        assertEquals(listOf(YearDay.BLANK, YearDay.FREE, YearDay.SMOKED, YearDay.FREE, YearDay.BLANK), board.take(5))
        assertEquals(365, board.size)
    }
}
