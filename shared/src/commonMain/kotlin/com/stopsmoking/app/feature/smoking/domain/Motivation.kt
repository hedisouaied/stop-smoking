package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.i18n.Strings
import kotlinx.datetime.LocalDate

/** The line under the streak: one a day, always the same one for the same day. */
fun Strings.lineFor(date: LocalDate, smokedToday: Boolean): String =
    if (smokedToday) afterCigarette else motivation[date.toEpochDays().mod(motivation.size)]
