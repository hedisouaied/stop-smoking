package com.stopsmoking.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.RoomDatabase
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.open
import com.stopsmoking.app.core.time.AppClock
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import okio.FileSystem
import okio.SYSTEM

val TUNIS: TimeZone = TimeZone.of("Africa/Tunis")

fun at(local: String, zone: TimeZone = TUNIS): Instant = LocalDateTime.parse(local).toInstant(zone)

class FakeClock(var instant: Instant, var zoneId: TimeZone = TUNIS) : AppClock {
    override fun now() = instant
    override fun zone() = zoneId
    fun advance(duration: Duration) { instant += duration }
    fun set(local: String) { instant = at(local, zoneId) }
}

/** Base of tests that touch the database or files; Android needs its simulated system for them. */
expect abstract class PlatformTest()

expect fun memoryDatabaseBuilder(): RoomDatabase.Builder<StopSmokingDatabase>

fun memoryDatabase(): StopSmokingDatabase = memoryDatabaseBuilder().open()

fun temporaryStore(): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath {
    FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "stop-smoking-${Random.nextLong().toULong()}.preferences_pb"
}
