package com.stopsmoking.app.core.design

import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The interface is in English, so dates are formatted in English on every device language. */
object Format {
    private val locale = Locale.UK
    val longDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
    val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    val dateTime: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    val month: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", locale)
    val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val clock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)

    const val NONE = "–"

    fun percent(value: Double?): String = value?.let { "${it.roundToInt()}%" } ?: NONE

    fun decimal(value: Double?): String = value?.let { String.format(locale, "%.1f", it).removeSuffix(".0") } ?: NONE

    /** Two largest units: "12 d 4 h", "4 h 10 min", "3 min". */
    fun duration(value: Duration?): String {
        if (value == null) return NONE
        val days = value.toDays()
        val hours = value.toHoursPart()
        val minutes = value.toMinutesPart()
        return when {
            days > 0 && hours > 0 -> "$days d $hours h"
            days > 0 -> "$days d"
            hours > 0 && minutes > 0 -> "$hours h $minutes min"
            hours > 0 -> "$hours h"
            else -> "$minutes min"
        }
    }

    fun plural(count: Int, one: String, many: String = one + "s"): String = "$count ${if (count == 1) one else many}"

    fun reduction(value: Double?): String = when {
        value == null -> NONE
        value.roundToInt() == 0 -> "No change"
        value > 0 -> "${value.roundToInt()}% fewer"
        else -> "${abs(value).roundToInt()}% more"
    }

    /** Thousandths of a currency unit: "1,234.500 TND". */
    fun money(thousandths: Long, currency: String): String {
        val decimals = if (currency in threeDecimals) 3 else 2
        return String.format(locale, "%,.${decimals}f", thousandths / 1000.0) + " " + currency
    }

    /** For estimates: whole units from 10 up, one decimal below, so no figure looks exact. */
    fun roundMoney(thousandths: Long, currency: String): String =
        String.format(locale, if (thousandths >= 10_000) "%,.0f" else "%.1f", thousandths / 1000.0) + " " + currency

    private val threeDecimals = setOf("TND", "BHD", "IQD", "JOD", "KWD", "LYD", "OMR")
}
