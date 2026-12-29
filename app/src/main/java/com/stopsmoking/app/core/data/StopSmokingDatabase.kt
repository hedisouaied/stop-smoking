package com.stopsmoking.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import com.stopsmoking.app.core.gamification.ProgressDao
import com.stopsmoking.app.core.gamification.UserProgress
import com.stopsmoking.app.core.gamification.XpAward
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingDao
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingSpending

@Database(
    entities = [
        SmokingEvent::class,
        SmokeFreeAttempt::class,
        SmokingSpending::class,
        UserProgress::class,
        XpAward::class,
    ],
    version = StopSmokingDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class StopSmokingDatabase : RoomDatabase() {
    abstract fun smokingDao(): SmokingDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val VERSION = 1
        const val NAME = "stop-smoking.db"

        /**
         * Every schema change needs one entry here, written against the exported JSON in
         * app/schemas. Destructive fallback is deliberately not configured: a missing migration
         * fails loudly instead of wiping history. CoreTest checks the chain.
         */
        val MIGRATIONS: Array<Migration> = arrayOf()

        fun open(context: Context): StopSmokingDatabase =
            Room.databaseBuilder(context, StopSmokingDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
