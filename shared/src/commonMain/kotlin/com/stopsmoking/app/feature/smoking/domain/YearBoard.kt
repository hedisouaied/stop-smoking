package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.time.plusDays
import kotlinx.datetime.LocalDate

enum class YearDay {
    /** Before tracking began, or still to come. */
    BLANK,
    SMOKED,
    FREE,
}

/** The state of every day of [year], in order. */
fun yearBoard(year: Int, trackingStart: LocalDate, today: LocalDate, eventDates: Set<LocalDate>): List<YearDay> =
    generateSequence(LocalDate(year, 1, 1)) { it.plusDays(1) }
        .takeWhile { it.year == year }
        .map { date ->
            when {
                date < trackingStart || date > today -> YearDay.BLANK
                date in eventDates -> YearDay.SMOKED
                else -> YearDay.FREE
            }
        }
        .toList()
