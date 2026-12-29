package com.stopsmoking.app

import android.app.Application
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.stopsmoking.app.core.data.StopSmokingDatabase
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
actual abstract class PlatformTest

actual fun memoryDatabaseBuilder(): RoomDatabase.Builder<StopSmokingDatabase> =
    Room.inMemoryDatabaseBuilder<StopSmokingDatabase>(ApplicationProvider.getApplicationContext<Application>())
        .setDriver(AndroidSQLiteDriver())
