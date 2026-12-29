package com.stopsmoking.app

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.NativeSQLiteDriver
import com.stopsmoking.app.core.data.StopSmokingDatabase

actual abstract class PlatformTest

actual fun memoryDatabaseBuilder(): RoomDatabase.Builder<StopSmokingDatabase> =
    Room.inMemoryDatabaseBuilder<StopSmokingDatabase>().setDriver(NativeSQLiteDriver())
