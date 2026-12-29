package com.stopsmoking.app.core.data

import androidx.room.TypeConverter
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * Instants are stored as UTC epoch milliseconds, calendar dates as ISO text (yyyy-MM-dd).
 * A date is the local date at the moment of recording, so travelling to another timezone
 * never moves an old record to another day. ISO text also sorts chronologically.
 */
class Converters {
    @TypeConverter fun instantToLong(value: Instant?): Long? = value?.toEpochMilliseconds()
    @TypeConverter fun longToInstant(value: Long?): Instant? = value?.let(Instant::fromEpochMilliseconds)
    @TypeConverter fun dateToText(value: LocalDate?): String? = value?.toString()
    @TypeConverter fun textToDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }
}
