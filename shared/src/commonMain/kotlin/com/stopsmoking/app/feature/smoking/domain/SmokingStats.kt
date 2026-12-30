package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.streak.StreakCalculator
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.core.time.plusDays
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth

data class DayStat(val date: LocalDate, val cigarettes: Int, val tracked: Boolean)

data class MonthStat(
    val month: YearMonth,
    val cigarettes: Int,
    val trackedDays: Int,
    /** Percentage fewer cigarettes than the month before; negative means more. Null when not comparable. */
    val reductionPercent: Double?,
    val closed: Boolean,
)

enum class PartOfDay(val label: String, val hours: IntRange) {
    MORNING("Morning", 5..11),
    AFTERNOON("Afternoon", 12..17),
    EVENING("Evening", 18..22),
    NIGHT("Night", 23..28), // Until 5 in the morning.
}

data class SmokingStats(
    val year: Int,
    val cigarettes: Int,
    /** Null until the challenge starts. */
    val currentStreak: Duration?,
    val longestStreak: Duration,
    val trackedDays: Int,
    val smokeFreeDays: Int,
    val averagePerDay: Double?,
    val averageInterval: Duration?,
    val averageStreak: Duration?,
    /** Streaks that ended this year after at least one day, and before it. */
    val successfulStreaks: Int,
    val shorterStreaks: Int,
    /** Badges of the running streak. */
    val milestonesNow: Int,
    val months: List<MonthStat>,
    val currentMonth: MonthStat?,
    val partsOfDay: Map<PartOfDay, Int>,
    val perYear: Map<Int, Int>,
) {
    val smokeFreeRate: Double? get() = if (trackedDays == 0) null else smokeFreeDays * 100.0 / trackedDays
}

/**
 * All figures of the app: pure functions of the stored records and the clock. Definitions: docs/TECHNICAL.md.
 * Counts are of cigarettes. Older records of another kind still make a day count as not smoke-free.
 */
object SmokingStatsCalculator {

    fun compute(
        events: List<SmokingEvent>,
        attempts: List<SmokeFreeAttempt>,
        year: Int,
        now: Instant,
        zone: TimeZone,
    ): SmokingStats {
        val today = now.dateIn(zone)
        val start = trackingStart(events, attempts, zone)
        val cigarettes = events.filter { it.category == SmokingCategory.CIGARETTE }
        val yearCigarettes = cigarettes.filter { it.date.year == year }.sortedBy { it.timestamp }

        val first = start?.let { maxOf(LocalDate(year, 1, 1), it) }
        val last = minOf(LocalDate(year, 12, 31), today)
        val tracked = if (first == null) 0 else daysInclusive(first, last)
        val smokedDays = events.map { it.date }.distinct().count { first != null && it in first..last }

        val current = attempts.lastOrNull { it.status == StreakStatus.ACTIVE }
            ?.let { StreakCalculator.duration(it.startDate, now) }
        val ended = attempts.filter { it.endDate != null && it.endDate.dateIn(zone).year == year }
        val months = (1..12).map { month(YearMonth(year, it), cigarettes, start, today) }

        return SmokingStats(
            year = year,
            cigarettes = yearCigarettes.size,
            currentStreak = current,
            longestStreak = maxOf(
                current ?: Duration.ZERO,
                (attempts.mapNotNull { it.durationMillis }.maxOrNull() ?: 0).milliseconds,
            ),
            trackedDays = tracked,
            smokeFreeDays = (tracked - smokedDays).coerceAtLeast(0),
            averagePerDay = if (tracked == 0) null else yearCigarettes.size.toDouble() / tracked,
            averageInterval = if (yearCigarettes.size < 2) null else
                (yearCigarettes.last().timestamp - yearCigarettes.first().timestamp) / (yearCigarettes.size - 1),
            averageStreak = ended.mapNotNull { it.durationMillis }.takeIf { it.isNotEmpty() }
                ?.let { it.average().toLong().milliseconds },
            successfulStreaks = ended.count { it.status == StreakStatus.SUCCESSFUL },
            shorterStreaks = ended.count { it.status == StreakStatus.FAILED },
            milestonesNow = current?.let { SmokeFreeMilestones.reached(it).size } ?: 0,
            months = months,
            currentMonth = months.firstOrNull { it.month == today.yearMonth },
            partsOfDay = PartOfDay.entries.associateWith { part ->
                yearCigarettes.count {
                    val hour = it.timestamp.toLocalDateTime(zone).hour
                    hour in part.hours || hour + 24 in part.hours
                }
            },
            perYear = ((start ?: today).year..maxOf(today.year, (start ?: today).year)).associateWith { y ->
                cigarettes.count { it.date.year == y }
            },
        )
    }

    /** Null until the user starts the challenge or registers a first cigarette. */
    fun trackingStart(events: List<SmokingEvent>, attempts: List<SmokeFreeAttempt>, zone: TimeZone): LocalDate? =
        listOfNotNull(
            attempts.minOfOrNull { it.startDate }?.dateIn(zone),
            events.minOfOrNull { it.date },
        ).minOrNull()

    /** The last [count] days up to and including [today], oldest first. */
    fun lastDays(count: Int, events: List<SmokingEvent>, start: LocalDate?, today: LocalDate): List<DayStat> {
        val perDay = events.filter { it.category == SmokingCategory.CIGARETTE }.groupingBy { it.date }.eachCount()
        return (count - 1 downTo 0).map { back ->
            val date = today.plusDays(-back)
            DayStat(date, perDay[date] ?: 0, tracked = start != null && date >= start)
        }
    }

    private fun month(month: YearMonth, cigarettes: List<SmokingEvent>, start: LocalDate?, today: LocalDate) = MonthStat(
        month = month,
        cigarettes = cigarettes.count { it.date.yearMonth == month },
        trackedDays = if (start == null) 0 else daysInclusive(maxOf(month.firstDay, start), minOf(month.lastDay, today)),
        reductionPercent = start?.let { reduction(month, cigarettes, it, today) },
        closed = month < today.yearMonth,
    )

    /**
     * Reduction = (previous - this) / previous * 100.
     * The running month is compared with the same number of days of the previous month, so a month
     * that has barely begun does not look like an improvement. Null when the previous month was
     * not tracked in full or had no cigarettes (there is nothing to reduce from).
     */
    private fun reduction(month: YearMonth, cigarettes: List<SmokingEvent>, start: LocalDate, today: LocalDate): Double? {
        val previous = month.minusMonth()
        if (month > today.yearMonth || start > previous.firstDay) return null
        val cutOff = if (month == today.yearMonth) minOf(today.day, previous.numberOfDays) else previous.numberOfDays
        val before = cigarettes.count { it.date.yearMonth == previous && it.date.day <= cutOff }
        if (before == 0) return null
        return (before - cigarettes.count { it.date.yearMonth == month }) * 100.0 / before
    }

    private fun daysInclusive(first: LocalDate, last: LocalDate): Int =
        if (last < first) 0 else (last.toEpochDays() - first.toEpochDays() + 1).toInt()
}
