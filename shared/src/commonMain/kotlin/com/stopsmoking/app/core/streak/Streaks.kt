package com.stopsmoking.app.core.streak

import kotlin.time.Duration
import kotlin.time.Instant

enum class StreakStatus {
    /** Running now. At most one attempt per module has this status. */
    ACTIVE,

    /** Ended after reaching at least one milestone. */
    SUCCESSFUL,

    /** Ended before the first milestone. */
    FAILED,
}

/**
 * A streak milestone; [xp] is paid once per streak attempt that reaches it. [key] is part of the
 * stored XP ledger, so it must never change for a milestone that already exists.
 */
data class Milestone(val after: Duration, val label: String, val title: String, val xp: Int) {
    val wholeDays: Int get() = after.inWholeDays.toInt()
    val key: String get() = if (wholeDays > 0) "$wholeDays" else "${after.inWholeHours}h"
}

/** The ordered milestones of one module. */
open class MilestoneLadder(val all: List<Milestone>) {
    fun reached(duration: Duration) = all.filter { duration >= it.after }
    fun next(duration: Duration) = all.firstOrNull { duration < it.after }

    fun progress(start: Instant, now: Instant): StreakProgress {
        val elapsed = StreakCalculator.duration(start, now)
        val next = next(elapsed)
        return StreakProgress(
            elapsed = elapsed,
            previous = reached(elapsed).lastOrNull(),
            next = next,
            fractionOfNext = next?.let { (elapsed / it.after).toFloat() } ?: 1f,
        )
    }
}

/**
 * Streak length is real elapsed time between two instants, so one streak day is exactly 24 hours.
 * Changing timezone or passing a daylight-saving change neither adds nor removes time.
 */
object StreakCalculator {
    fun duration(start: Instant, end: Instant): Duration =
        (end - start).coerceAtLeast(Duration.ZERO)
}

data class StreakProgress(
    val elapsed: Duration,
    val previous: Milestone?,
    val next: Milestone?,
    /** How much of the way to the next milestone the whole streak has covered, 0..1. */
    val fractionOfNext: Float,
)
