package com.stopsmoking.app.core.streak

import java.time.Duration
import java.time.Instant

enum class StreakStatus {
    /** Running now. At most one attempt per module has this status. */
    ACTIVE,

    /** Ended after reaching at least one milestone. */
    SUCCESSFUL,

    /** Ended before the first milestone. */
    FAILED,
}

/** A streak milestone; [xp] is paid once per streak attempt that reaches it. */
data class Milestone(val days: Int, val xp: Int, val title: String)

/** The ordered milestones of one module. */
open class MilestoneLadder(val all: List<Milestone>) {
    fun reached(duration: Duration) = all.filter { duration >= Duration.ofDays(it.days.toLong()) }
    fun next(duration: Duration) = all.firstOrNull { duration < Duration.ofDays(it.days.toLong()) }

    fun progress(start: Instant, now: Instant): StreakProgress {
        val elapsed = StreakCalculator.duration(start, now)
        val next = next(elapsed)
        val previousDays = reached(elapsed).lastOrNull()?.days ?: 0
        val fraction = if (next == null) {
            1f
        } else {
            val from = Duration.ofDays(previousDays.toLong()).toMillis()
            val to = Duration.ofDays(next.days.toLong()).toMillis()
            ((elapsed.toMillis() - from).toDouble() / (to - from)).toFloat()
        }
        return StreakProgress(
            elapsed = elapsed,
            previousMilestoneDays = previousDays,
            next = next,
            fractionToNext = fraction,
            remaining = next?.let { Duration.ofDays(it.days.toLong()) - elapsed },
        )
    }
}

/**
 * Streak length is real elapsed time between two instants, so one streak day is exactly 24 hours.
 * Changing timezone or passing a daylight-saving change neither adds nor removes time.
 */
object StreakCalculator {
    fun duration(start: Instant, end: Instant): Duration =
        Duration.between(start, end).coerceAtLeast(Duration.ZERO)
}

data class StreakProgress(
    val elapsed: Duration,
    val previousMilestoneDays: Int,
    val next: Milestone?,
    /** Progress between the previous milestone and the next one, 0..1. */
    val fractionToNext: Float,
    val remaining: Duration?,
)
