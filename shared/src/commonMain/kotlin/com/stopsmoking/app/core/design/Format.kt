package com.stopsmoking.app.core.design

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.DateTimeFormatBuilder
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

/** The interface is in English, so dates are formatted in English on every device language. */
object Format {
    private val months = MonthNames("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sept", "Oct", "Nov", "Dec")

    /** "4 Mar 2027" */
    val shortDate: DateTimeFormat<LocalDateTime> = LocalDateTime.Format { date() }

    /** "4 Mar 2027, 18:05" */
    val dateTime: DateTimeFormat<LocalDateTime> = LocalDateTime.Format { date(); chars(", "); time() }

    /** "18:05" */
    val clock: DateTimeFormat<LocalDateTime> = LocalDateTime.Format { time() }

    private fun DateTimeFormatBuilder.WithDateTime.date() {
        day(Padding.NONE); char(' '); monthName(months); char(' '); year()
    }

    private fun DateTimeFormatBuilder.WithDateTime.time() {
        hour(); char(':'); minute()
    }

    const val NONE = "–"

    /** Two largest units: "12 d 4 h", "4 h 10 min", "3 min". */
    fun duration(value: Duration?): String {
        if (value == null) return NONE
        return value.toComponents { days, hours, minutes, _, _ ->
            when {
                days > 0 && hours > 0 -> "$days d $hours h"
                days > 0 -> "$days d"
                hours > 0 && minutes > 0 -> "$hours h $minutes min"
                hours > 0 -> "$hours h"
                else -> "$minutes min"
            }
        }
    }

    fun plural(count: Int, one: String, many: String = one + "s"): String = "$count ${if (count == 1) one else many}"

    /** Thousandths of a currency unit: "1,234.500 TND". */
    fun money(thousandths: Long, currency: String): String =
        number(thousandths, if (currency in threeDecimals) 3 else 2) + " " + currency

    /** For estimates: whole units from 10 up, one decimal below, so no figure looks exact. */
    fun roundMoney(thousandths: Long, currency: String): String =
        number(thousandths, if (thousandths >= 10_000) 0 else 1) + " " + currency

    /** Amounts are never negative; halves round up. */
    private fun number(thousandths: Long, decimals: Int): String {
        val step = when (decimals) { 0 -> 1000; 1 -> 100; 2 -> 10; else -> 1 }
        val rounded = (thousandths + step / 2) / step * step
        val whole = (rounded / 1000).toString().reversed().chunked(3).joinToString(",").reversed()
        if (decimals == 0) return whole
        return whole + "." + (rounded % 1000).toString().padStart(3, '0').take(decimals)
    }

    private val threeDecimals = setOf("TND", "BHD", "IQD", "JOD", "KWD", "LYD", "OMR")
}

fun Instant.format(zone: TimeZone, format: DateTimeFormat<LocalDateTime>): String = format.format(toLocalDateTime(zone))
