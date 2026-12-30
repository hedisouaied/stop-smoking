package com.stopsmoking.app.core.design

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toLocalDateTime

/** The interface is in English, so dates are formatted in English on every device language. */
object Format {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val shortMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sept", "Oct", "Nov", "Dec",
    )

    const val NONE = "–"

    fun month(value: YearMonth): String = months[value.month.ordinal]

    fun monthYear(value: YearMonth): String = "${month(value)} ${value.year}"

    /** "3 Jan 2027" */
    fun shortDate(value: LocalDate): String = "${value.day} ${shortMonths[value.month.ordinal]} ${value.year}"

    /** "3 Jan 2027, 21:15" */
    fun dateTime(value: Instant, zone: TimeZone): String =
        "${shortDate(value.toLocalDateTime(zone).date)}, ${clock(value, zone)}"

    /** "21:15" */
    fun clock(value: Instant, zone: TimeZone): String = value.toLocalDateTime(zone).run {
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    }

    fun percent(value: Double?): String = value?.let { "${it.roundToInt()}%" } ?: NONE

    /** At most one decimal: "2", "2.5". Values are never negative. */
    fun decimal(value: Double?): String {
        val tenths = ((value ?: return NONE) * 10).roundToLong()
        return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    /** Two largest units: "12 d 4 h", "4 h 10 min", "3 min". */
    fun duration(value: Duration?): String = value?.toComponents { days, hours, minutes, _, _ ->
        when {
            days > 0 && hours > 0 -> "$days d $hours h"
            days > 0 -> "$days d"
            hours > 0 && minutes > 0 -> "$hours h $minutes min"
            hours > 0 -> "$hours h"
            else -> "$minutes min"
        }
    } ?: NONE

    fun plural(count: Int, one: String, many: String = one + "s"): String = "$count ${if (count == 1) one else many}"

    fun reduction(value: Double?): String = when {
        value == null -> NONE
        value.roundToInt() == 0 -> "No change"
        value > 0 -> "${value.roundToInt()}% fewer"
        else -> "${abs(value).roundToInt()}% more"
    }
}
