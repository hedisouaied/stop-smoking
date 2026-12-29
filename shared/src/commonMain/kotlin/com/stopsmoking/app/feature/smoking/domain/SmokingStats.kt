package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.core.streak.MilestoneLadder
import com.stopsmoking.app.core.streak.StreakCalculator
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

object SmokeFreeMilestones : MilestoneLadder(
    listOf(
        Milestone(1, 20, "First day"),
        Milestone(3, 50, "Three days"),
        Milestone(7, 100, "One week"),
        Milestone(14, 150, "Two weeks"),
        Milestone(21, 200, "Three weeks"),
        Milestone(30, 300, "One month"),
        Milestone(60, 500, "Two months"),
        Milestone(90, 800, "Ninety days"),
        Milestone(180, 1500, "Half a year"),
        Milestone(365, 3000, "A full year"),
    ),
)

data class SmokingStats(
    val year: Int,
    val totalEvents: Int,
    val perCategory: Map<SmokingCategory, Int>,
    val currentStreak: Duration?,
    val longestStreak: Duration,
    val trackedDays: Int,
    val smokeFreeDays: Int,
    val averageInterval: Duration?,
    /** Streaks of at least one day, the running one included. All time. */
    val successfulStreaks: Int,
    /** Every streak ended by an event. All time. */
    val interruptedStreaks: Int,
    /** Milestones of the running streak. */
    val milestonesNow: Int,
) {
    val smokeFreeRate: Double? get() = if (trackedDays == 0) null else smokeFreeDays * 100.0 / trackedDays
}

/** Definitions: see docs/TECHNICAL.md. */
object SmokingStatsCalculator {

    fun compute(
        events: List<SmokingEvent>,
        attempts: List<SmokeFreeAttempt>,
        year: Int,
        now: Instant,
        zone: TimeZone,
    ): SmokingStats {
        val today = now.dateIn(zone)
        val yearEvents = events.filter { it.date.year == year }.sortedBy { it.timestamp }
        val start = trackingStart(events, attempts, zone)
        val first = start?.let { maxOf(LocalDate(year, 1, 1), it) }
        val last = minOf(LocalDate(year, 12, 31), today)
        val tracked = if (first == null || last < first) 0 else (last.toEpochDays() - first.toEpochDays() + 1).toInt()
        val eventDays = yearEvents.map { it.date }.distinct().count { first != null && it in first..last }

        val current = attempts.lastOrNull { it.status == StreakStatus.ACTIVE }
            ?.let { StreakCalculator.duration(it.startDate, now) }
        val milestones = current?.let { SmokeFreeMilestones.reached(it).size } ?: 0
        return SmokingStats(
            year = year,
            totalEvents = yearEvents.size,
            perCategory = SmokingCategory.entries.associateWith { c -> yearEvents.count { it.category == c } },
            currentStreak = current,
            longestStreak = maxOf(
                current ?: Duration.ZERO,
                (attempts.mapNotNull { it.durationMillis }.maxOrNull() ?: 0).milliseconds,
            ),
            trackedDays = tracked,
            smokeFreeDays = (tracked - eventDays).coerceAtLeast(0),
            averageInterval = if (yearEvents.size < 2) null else
                (yearEvents.last().timestamp - yearEvents.first().timestamp) / (yearEvents.size - 1),
            successfulStreaks = attempts.count { it.status == StreakStatus.SUCCESSFUL } + if (milestones > 0) 1 else 0,
            interruptedStreaks = attempts.count { it.status != StreakStatus.ACTIVE },
            milestonesNow = milestones,
        )
    }

    /** Null until the user starts the challenge or registers a first event. */
    fun trackingStart(events: List<SmokingEvent>, attempts: List<SmokeFreeAttempt>, zone: TimeZone): LocalDate? =
        listOfNotNull(
            attempts.minOfOrNull { it.startDate }?.dateIn(zone),
            events.minOfOrNull { it.date },
        ).minOrNull()
}

object MoneySaved {
    /**
     * Estimate for the running streak, in thousandths of the currency: the usual spending the user
     * entered, spread evenly over the smoke-free time. Null when nothing was entered.
     */
    fun estimate(spending: List<SmokingSpending>, smokeFree: Duration): Long? =
        spending.takeIf { it.isNotEmpty() }?.sumOf { of(it, smokeFree) }

    fun of(spending: SmokingSpending, smokeFree: Duration): Long =
        (spending.amountMillis * (smokeFree.inWholeMilliseconds / MILLIS_PER_DAY) / spending.period.days).toLong()

    private const val MILLIS_PER_DAY = 86_400_000.0
}
