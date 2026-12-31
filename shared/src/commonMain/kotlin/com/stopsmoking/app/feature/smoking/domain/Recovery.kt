package com.stopsmoking.app.feature.smoking.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The parts of the body shown on the dashboard, in that order. */
enum class Organ { LUNGS, HEART, BRAIN }

/** One point of the timeline, reached [after] that long without a cigarette. Its texts are in core/i18n and name the [organs]. */
class RecoveryPoint(val after: Duration, val sources: String, vararg val organs: Organ)

/** What is known in general about stopping cigarettes. Links: docs/TECHNICAL.md. */
object Recovery {
    val points = listOf(
        RecoveryPoint(20.minutes, "WHO, CDC, NHS", Organ.HEART),
        RecoveryPoint(1.hours, "NHS"),
        RecoveryPoint(2.hours, "NCI", Organ.BRAIN),
        RecoveryPoint(4.hours, "NHS", Organ.BRAIN),
        RecoveryPoint(8.hours, "NHS"),
        RecoveryPoint(12.hours, "WHO, NHS, CDC"),
        RecoveryPoint(1.days, "CDC, NHS, NCI", Organ.HEART),
        RecoveryPoint(2.days, "NHS"),
        RecoveryPoint(3.days, "NHS, NCI", Organ.LUNGS, Organ.BRAIN),
        RecoveryPoint(5.days, "CDC"),
        RecoveryPoint(7.days, "NHS, NCI", Organ.BRAIN),
        RecoveryPoint(14.days, "WHO, NHS", Organ.LUNGS),
        RecoveryPoint(21.days, "NHS, NCI", Organ.BRAIN),
        RecoveryPoint(28.days, "NHS"),
        RecoveryPoint(30.days, "WHO, CDC", Organ.LUNGS),
        RecoveryPoint(42.days, "Cochrane", Organ.BRAIN),
        RecoveryPoint(60.days, "WHO, NHS", Organ.LUNGS),
        RecoveryPoint(90.days, "WHO, NHS", Organ.LUNGS),
        RecoveryPoint(150.days, "ACS", Organ.LUNGS),
        RecoveryPoint(180.days, "Psychopharmacology 2013, NCI", Organ.BRAIN),
        RecoveryPoint(270.days, "NHS, WHO", Organ.LUNGS),
        RecoveryPoint(365.days, "WHO, NHS, CDC", Organ.HEART),
        RecoveryPoint(545.days, "CDC", Organ.HEART),
        RecoveryPoint(730.days, "CDC", Organ.HEART),
        RecoveryPoint(1095.days, "CDC", Organ.HEART),
        RecoveryPoint(1825.days, "CDC, WHO", Organ.BRAIN),
        RecoveryPoint(2190.days, "WHO, NHS, CDC", Organ.HEART),
        RecoveryPoint(3650.days, "WHO, NHS, CDC", Organ.LUNGS),
        RecoveryPoint(5475.days, "WHO, NHS, CDC", Organ.HEART),
        RecoveryPoint(7300.days, "CDC"),
    )

    /** The last point passed after [elapsed]; null during the first 20 minutes. */
    fun reached(elapsed: Duration): RecoveryPoint? = points.lastOrNull { elapsed >= it.after }
}

/** Where a streak stands among the points of the timeline. */
class Journey(private val elapsed: Duration) {
    /** The point being worked towards; the last one stays current once everything is reached. */
    val currentIndex: Int = Recovery.points.indexOfFirst { !isReached(it) }.takeIf { it >= 0 } ?: Recovery.points.lastIndex

    /** Null once everything is reached. */
    val next: RecoveryPoint? get() = Recovery.points[currentIndex].takeUnless(::isReached)

    val reachedCount: Int get() = Recovery.points.count(::isReached)

    fun isReached(point: RecoveryPoint): Boolean = elapsed >= point.after

    fun of(organ: Organ): OrganJourney {
        val points = Recovery.points.filter { organ in it.organs }
        val next = points.indexOfFirst { !isReached(it) }.let { if (it < 0) points.size else it }
        // One point back, so that something already won stays in view.
        val from = (next - 1).coerceIn(0, (points.size - SHOWN).coerceAtLeast(0))
        return OrganJourney(points.getOrNull(next), next, points.size, points.drop(from).take(SHOWN))
    }

    /** Whole days once it is two days or more: nobody counts the hours of a month. */
    fun timeLeft(point: RecoveryPoint): Duration =
        (point.after - elapsed).coerceAtLeast(Duration.ZERO).let { if (it >= 2.days) it.inWholeDays.days else it }

    /** The way from the point before: 0 until that one is reached, 1 once this one is. */
    fun fraction(point: RecoveryPoint): Float {
        val from = Recovery.points.lastOrNull { it.after < point.after }?.after ?: Duration.ZERO
        return ((elapsed - from) / (point.after - from)).toFloat().coerceIn(0f, 1f)
    }
}

/** [next] is null once every point of the organ is reached; [shown] are the points around it. */
class OrganJourney(val next: RecoveryPoint?, val reached: Int, val total: Int, val shown: List<RecoveryPoint>)

private const val SHOWN = 3
