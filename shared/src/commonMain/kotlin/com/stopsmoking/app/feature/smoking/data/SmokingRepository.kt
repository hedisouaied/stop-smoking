package com.stopsmoking.app.feature.smoking.data

import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.inTransaction
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.streak.StreakCalculator
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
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
    val spending = dao.observeSpending()
    val progress = progressDao.observeProgress()

    suspend fun start() = db.inTransaction {
        if (dao.activeAttempt() == null) dao.insertAttempt(SmokeFreeAttempt(startDate = clock.now()))
    }

    /** Pays milestones and finished smoke-free days. Safe to call any number of times. */
    suspend fun settle() = db.inTransaction { settleAt(clock.now()) }

    /** One event of any category ends the streak, files it in the history and starts a new one. */
    suspend fun register(category: SmokingCategory): Long = db.inTransaction {
        val now = clock.now()
        settleAt(now) // Bank what the ending streak earned first.
        val eventId = dao.insertEvent(
            SmokingEvent(timestamp = now, date = now.dateIn(clock.zone()), category = category),
        )
        dao.activeAttempt()?.let { attempt ->
            val duration = StreakCalculator.duration(attempt.startDate, now)
            val milestone = SmokeFreeMilestones.reached(duration).lastOrNull()?.days ?: 0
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

    /** Replaces the whole spending setup; an empty list switches the estimate off. */
    suspend fun setSpending(spending: List<SmokingSpending>) = db.inTransaction {
        require(spending.all { it.amountMillis > 0 })
        dao.clearSpending()
        dao.saveSpending(spending)
    }

    private suspend fun settleAt(now: Instant) {
        val attempt = dao.activeAttempt() ?: return
        val reached = SmokeFreeMilestones.reached(StreakCalculator.duration(attempt.startDate, now))
        reached.forEach {
            xp.award("smoke-streak:${attempt.id}:${it.days}", it.xp, attempt.startDate + it.days.days)
        }
        val best = reached.lastOrNull()?.days ?: 0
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
            .map { "smoke-free@$it" }
            .filter { it !in paid }
            .toList()
        xp.awardAll(unpaid, SMOKE_FREE_DAY_XP, now)
    }

    companion object {
        val UNDO_WINDOW: Duration = 1.hours
        const val SMOKE_FREE_DAY_XP = 20
    }
}
