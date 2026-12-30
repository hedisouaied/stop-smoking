package com.stopsmoking.app.core.time

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

fun Instant.dateIn(zone: TimeZone): LocalDate = toLocalDateTime(zone).date

fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

fun LocalDate.lengthOfYear(): Int = LocalDate(year, 12, 31).dayOfYear

/** Single source of "now" and of the device timezone, so tests can control both. */
interface AppClock {
    fun now(): Instant
    fun zone(): TimeZone
    fun today(): LocalDate = now().dateIn(zone())
}

object SystemAppClock : AppClock {
    override fun now(): Instant = Clock.System.now()

    // Read on every call: the system updates the default when the user changes timezone.
    override fun zone(): TimeZone = TimeZone.currentSystemDefault()
}

/** A reading of the clock, taken once so that one screen never mixes two moments. */
data class Moment(val now: Instant, val zone: TimeZone) {
    val today: LocalDate get() = now.dateIn(zone)
}

fun AppClock.moment() = Moment(now(), zone())

/**
 * Minute ticks that also bring stored state up to date, in the background: screens show what is
 * stored at once, and the database flows deliver whatever [settle] changes.
 */
fun AppClock.settlingTicks(scope: CoroutineScope, settle: suspend () -> Unit): Flow<Moment> =
    minuteTicks().onEach { scope.launch { settle() } }

/** Emits immediately, then at the start of each minute; drives live streaks and day changes. */
fun AppClock.minuteTicks(): Flow<Moment> = flow {
    while (true) {
        val moment = moment()
        emit(moment)
        delay(60_000 - moment.now.toEpochMilliseconds().mod(60_000L))
    }
}
