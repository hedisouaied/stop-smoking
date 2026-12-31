package com.stopsmoking.app.feature.smoking.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** One point of the timeline, reached [after] that long without a cigarette. Its texts are in core/i18n. */
class RecoveryPoint(val after: Duration, val sources: String)

/** What is known in general about stopping cigarettes. Links: docs/TECHNICAL.md. */
object Recovery {
    val points = listOf(
        RecoveryPoint(20.minutes, "WHO, CDC, NHS"),
        RecoveryPoint(1.hours, "NHS"),
        RecoveryPoint(2.hours, "NCI"),
        RecoveryPoint(4.hours, "NHS"),
        RecoveryPoint(8.hours, "NHS"),
        RecoveryPoint(12.hours, "WHO, NHS, CDC"),
        RecoveryPoint(1.days, "CDC, NHS, NCI"),
        RecoveryPoint(2.days, "NHS"),
        RecoveryPoint(3.days, "NHS, NCI"),
        RecoveryPoint(5.days, "CDC"),
        RecoveryPoint(7.days, "NHS, NCI"),
        RecoveryPoint(14.days, "WHO, NHS"),
        RecoveryPoint(21.days, "NHS, NCI"),
        RecoveryPoint(28.days, "NHS"),
        RecoveryPoint(30.days, "WHO, CDC"),
        RecoveryPoint(42.days, "Cochrane"),
        RecoveryPoint(60.days, "WHO, NHS"),
        RecoveryPoint(90.days, "WHO, NHS"),
        RecoveryPoint(150.days, "ACS"),
        RecoveryPoint(180.days, "Psychopharmacology 2013, NCI"),
        RecoveryPoint(270.days, "NHS, WHO"),
        RecoveryPoint(365.days, "WHO, NHS, CDC"),
        RecoveryPoint(545.days, "CDC"),
        RecoveryPoint(730.days, "CDC"),
        RecoveryPoint(1095.days, "CDC"),
        RecoveryPoint(1825.days, "CDC, WHO"),
        RecoveryPoint(2190.days, "WHO, NHS, CDC"),
        RecoveryPoint(3650.days, "WHO, NHS, CDC"),
        RecoveryPoint(5475.days, "WHO, NHS, CDC"),
        RecoveryPoint(7300.days, "CDC"),
    )

    /** The last point passed after [elapsed]; null during the first 20 minutes. */
    fun reached(elapsed: Duration): RecoveryPoint? = points.lastOrNull { elapsed >= it.after }
}

/** Where a streak stands among the points of the timeline. */
class Journey(private val elapsed: Duration) {
    /** The point being worked towards; the last one stays current once everything is reached. */
    val currentIndex: Int = Recovery.points.indexOfFirst { !isReached(it) }.takeIf { it >= 0 } ?: Recovery.points.lastIndex

    /** The current point and up to two after it. */
    val ahead: List<IndexedValue<RecoveryPoint>> get() = Recovery.points.withIndex().drop(currentIndex).take(3)

    fun isReached(point: RecoveryPoint): Boolean = elapsed >= point.after

    /** The way from the point before: 0 until that one is reached, 1 once this one is. */
    fun fraction(point: RecoveryPoint): Float {
        val from = Recovery.points.lastOrNull { it.after < point.after }?.after ?: Duration.ZERO
        return ((elapsed - from) / (point.after - from)).toFloat().coerceIn(0f, 1f)
    }
}
