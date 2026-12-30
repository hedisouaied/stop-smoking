package com.stopsmoking.app.feature.smoking.data

import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.inTransaction
import com.stopsmoking.app.core.gamification.DailyMission
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.streak.StreakCalculator
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus

/**
 * Nothing runs until the user starts the challenge or registers a first event, so nobody collects smoke-free days without asking for them.
 */
class SmokingRepository(
    private val db: StopSmokingDatabase,
    private val xp: XpLedger,
    private val clock: AppClock,
) {
    private val dao = db.smokingDao()
    private val progressDao = db.progressDao()

    val events = dao.observeEvents()
    val attempts = dao.observeAttempts()
    val progress = progressDao.observeProgress()

    suspend fun start() = db.inTransaction {
        if (dao.activeAttempt() == null) dao.insertAttempt(SmokeFreeAttempt(startDate = clock.now()))
    }

    /** Start of the running streak; null when there is none. */
    suspend fun activeStart(): Instant? = dao.activeAttempt()?.startDate

    /** Pays milestones and finished smoke-free days. Safe to call any number of times. */
    suspend fun settle() = db.inTransaction { settleAt(clock.now()) }

    /** A cigarette ends the streak, files it in the history and starts a new one. */
    suspend fun register(): Long = db.inTransaction {
        val now = clock.now()
        settleAt(now) // Bank what the ending streak earned first.
        val eventId = dao.insertEvent(
            SmokingEvent(timestamp = now, date = now.dateIn(clock.zone()), category = SmokingCategory.CIGARETTE),
        )
        dao.activeAttempt()?.let { attempt ->
            val duration = StreakCalculator.duration(attempt.startDate, now)
            val milestone = SmokeFreeMilestones.reached(duration).lastOrNull()?.wholeDays ?: 0
            dao.updateAttempt(
                attempt.copy(
                    endDate = now,
                    durationMillis = duration.inWholeMilliseconds,
                    status = if (milestone > 0) StreakStatus.SUCCESSFUL else StreakStatus.FAILED,
                    milestoneReached = milestone,
                    endedByEventId = eventId,
                ),
            )
        }
        dao.insertAttempt(SmokeFreeAttempt(startDate = now))
        eventId
    }

    /** Removes the latest event if it is younger than [UNDO_WINDOW] and resumes the streak it ended. */
    suspend fun undoLast(): Boolean = db.inTransaction {
        val now = clock.now()
        val event = dao.lastEvent() ?: return@inTransaction false
        if (now - event.timestamp > UNDO_WINDOW) return@inTransaction false
        dao.activeAttempt()?.let { dao.deleteAttempt(it.id) }
        // Without an ended attempt this event had started the challenge, which is undone with it.
        dao.attemptEndedBy(event.id)?.let {
            dao.updateAttempt(
                it.copy(
                    endDate = null,
                    durationMillis = null,
                    status = StreakStatus.ACTIVE,
                    milestoneReached = 0,
                    endedByEventId = null,
                ),
            )
        }
        dao.deleteEvent(event.id)
        settleAt(now)
        true
    }

    suspend fun complete(mission: DailyMission) = db.inTransaction {
        xp.award(mission.key(clock.today()), mission.xp, clock.now())
    }

    private suspend fun settleAt(now: Instant) {
        val attempt = dao.activeAttempt() ?: return
        val reached = SmokeFreeMilestones.reached(StreakCalculator.duration(attempt.startDate, now))
        reached.forEach {
            xp.award("smoke-streak:${attempt.id}:${it.key}", it.xp, attempt.startDate + it.after)
        }
        val best = reached.lastOrNull()?.wholeDays ?: 0
        if (best != attempt.milestoneReached) dao.updateAttempt(attempt.copy(milestoneReached = best))
        payFinishedDays(now)
    }

    private suspend fun payFinishedDays(now: Instant) {
        val zone = clock.zone()
        val events = dao.allEvents()
        val start = SmokingStatsCalculator.trackingStart(events, dao.allAttempts(), zone) ?: return
        val today = now.dateIn(zone)
        val smoked = events.mapTo(HashSet()) { it.date }
        val paid = progressDao.allAwards().mapTo(HashSet()) { it.key }
        val unpaid = generateSequence(start) { it + DatePeriod(days = 1) }
            .takeWhile { it < today }
            .filter { it !in smoked }
            .map(DailyMission.SMOKE_FREE_DAY::key)
            .filter { it !in paid }
            .toList()
        xp.awardAll(unpaid, DailyMission.SMOKE_FREE_DAY.xp, now)
    }

    companion object {
        val UNDO_WINDOW: Duration = 1.hours
    }
}
