package com.stopsmoking.app

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.time.AppClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

val TUNIS: ZoneId = ZoneId.of("Africa/Tunis")

fun at(local: String, zone: ZoneId = TUNIS): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()

class FakeClock(var instant: Instant, var zoneId: ZoneId = TUNIS) : AppClock {
    override fun now() = instant
    override fun zone() = zoneId
    fun advance(duration: Duration) { instant += duration }
    fun set(local: String) { instant = at(local, zoneId) }
}

fun memoryDatabase(): StopSmokingDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), StopSmokingDatabase::class.java)
        .allowMainThreadQueries()
        .build()
