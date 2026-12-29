package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import java.time.Duration
import java.time.Instant
import java.time.Period
import java.time.ZoneId
import java.time.temporal.TemporalAmount

/** The four illustrations. They picture the general timeline, never the user's own lungs. */
enum class LungStage(val label: String, val caption: String) {
    START("Starting point", "Smoke leaves tar and irritated, swollen airways."),
    EARLY("Early recovery", "No new smoke comes in. The airways begin to calm down."),
    PROGRESSIVE("Progressive recovery", "The lining recovers and clears mucus better."),
    LONG_TERM("Long-term recovery", "Years without smoke keep lowering the risks."),
}

/**
 * One point of the published timeline for people who stop smoking tobacco.
 * [after] is applied on the calendar, so "1 year" is the same date a year later.
 */
data class RecoveryPoint(
    val label: String,
    val after: TemporalAmount,
    val title: String,
    val detail: String,
    val sources: String,
    val stage: LungStage,
) {
    fun at(start: Instant, zone: ZoneId): Instant = start.atZone(zone).plus(after).toInstant()
}

data class RecoveryState(
    val start: Instant,
    val elapsed: Duration,
    /** Last point passed; null during the first 20 minutes. */
    val current: RecoveryPoint?,
    val next: RecoveryPoint?,
    val nextAt: Instant?,
    val remaining: Duration?,
    /** Progress from the last point to the next one, 0..1. */
    val fraction: Float,
) {
    val stage: LungStage get() = current?.stage ?: LungStage.START
    val passed: Int get() = current?.let { Recovery.points.indexOf(it) + 1 } ?: 0
}

object Recovery {
    /** Checked in December 2026 against WHO, NHS, CDC and the American Cancer Society. */
    val points = listOf(
        RecoveryPoint(
            "20 minutes", Duration.ofMinutes(20),
            "Heart rate and blood pressure",
            "Your heart rate begins to return toward normal and your blood pressure begins to fall.",
            "WHO, CDC", LungStage.START,
        ),
        RecoveryPoint(
            "12 hours", Duration.ofHours(12),
            "Carbon monoxide",
            "Carbon monoxide in the blood drops toward normal, so the blood can carry more oxygen. " +
                "WHO gives 12 hours, the NHS about 24, and CDC several days.",
            "WHO, NHS, CDC", LungStage.START,
        ),
        RecoveryPoint(
            "48 to 72 hours", Duration.ofHours(48),
            "Nicotine, taste and breathing",
            "Most nicotine has left the body. Taste and smell may improve, and breathing may start to feel " +
                "easier. Cravings are often strongest in these first days.",
            "NHS", LungStage.EARLY,
        ),
        RecoveryPoint(
            "2 to 12 weeks", Period.ofDays(14),
            "Circulation and lung function",
            "Circulation improves and lung function can increase. Physical activity may become easier.",
            "WHO, NHS", LungStage.PROGRESSIVE,
        ),
        RecoveryPoint(
            "1 to 9 months", Period.ofMonths(1),
            "Coughing and mucus clearing",
            "Coughing and shortness of breath may decrease. The tiny hairs that move mucus out of the airways " +
                "recover, which helps the lungs clean themselves.",
            "WHO, American Cancer Society", LungStage.PROGRESSIVE,
        ),
        RecoveryPoint(
            "1 year", Period.ofYears(1),
            "Heart disease risk",
            "The risk of coronary heart disease is about half that of someone who still smokes. " +
                "That is the WHO and NHS figure; CDC places the halving at 3 to 6 years.",
            "WHO, NHS, CDC", LungStage.LONG_TERM,
        ),
        RecoveryPoint(
            "10 years", Period.ofYears(10),
            "Lung cancer risk",
            "The added risk of lung cancer falls to about half that of someone who still smokes. " +
                "CDC gives 10 to 15 years.",
            "WHO, NHS, CDC", LungStage.LONG_TERM,
        ),
        RecoveryPoint(
            "15 years", Period.ofYears(15),
            "Heart disease risk, long term",
            "The risk of coronary heart disease comes close to that of someone who has never smoked.",
            "WHO, NHS, CDC", LungStage.LONG_TERM,
        ),
    )

    fun state(start: Instant, now: Instant, zone: ZoneId): RecoveryState {
        val dated = points.map { it to it.at(start, zone) }
        val current = dated.lastOrNull { it.second <= now }
        val next = dated.firstOrNull { it.second > now }
        val from = current?.second ?: start
        return RecoveryState(
            start = start,
            elapsed = Duration.between(start, now).coerceAtLeast(Duration.ZERO),
            current = current?.first,
            next = next?.first,
            nextAt = next?.second,
            remaining = next?.let { Duration.between(now, it.second) },
            fraction = next?.let {
                (Duration.between(from, now).toMillis().toDouble() / Duration.between(from, it.second).toMillis())
                    .toFloat().coerceIn(0f, 1f)
            } ?: 1f,
        )
    }

    /** Earlier recoveries, newest first, each with the last point it had passed. */
    fun previous(attempts: List<SmokeFreeAttempt>, events: List<SmokingEvent>, zone: ZoneId): List<PastRecovery> {
        val byId = events.associateBy { it.id }
        return attempts.sortedBy { it.id }.let { all ->
            all.mapIndexedNotNull { i, attempt ->
                val end = attempt.endDate ?: return@mapIndexedNotNull null
                if (attempt.status == StreakStatus.ACTIVE) return@mapIndexedNotNull null
                // The event that ended the previous attempt is the one this recovery started from.
                val from = all.getOrNull(i - 1)?.endedByEventId?.let(byId::get)?.category
                PastRecovery(
                    attempt = attempt,
                    startedAfter = from,
                    endedBy = attempt.endedByEventId?.let(byId::get)?.category,
                    // The tobacco timeline says nothing about time since vaping.
                    reached = if (from == SmokingCategory.VAPE) null else state(attempt.startDate, end, zone).current,
                )
            }.asReversed()
        }
    }
}

data class PastRecovery(
    val attempt: SmokeFreeAttempt,
    val startedAfter: SmokingCategory?,
    val endedBy: SmokingCategory?,
    val reached: RecoveryPoint?,
)
