package com.stopsmoking.app.core.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.room.immediateTransaction
import androidx.room.migration.Migration
import androidx.room.useWriterConnection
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
@ConstructedBy(StopSmokingDatabaseConstructor::class)
abstract class StopSmokingDatabase : RoomDatabase() {
    abstract fun smokingDao(): SmokingDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val VERSION = 1
        const val NAME = "stop-smoking.db"

        /**
         * Every schema change needs one entry here, written against the exported JSON in
         * shared/schemas. Destructive fallback is deliberately not configured: a missing migration
         * fails loudly instead of wiping history. CoreTest checks the chain.
         */
        val MIGRATIONS: Array<Migration> = arrayOf()
    }
}

/** Room generates the implementation for each platform. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object StopSmokingDatabaseConstructor : RoomDatabaseConstructor<StopSmokingDatabase> {
    override fun initialize(): StopSmokingDatabase
}

fun RoomDatabase.Builder<StopSmokingDatabase>.open(): StopSmokingDatabase =
    addMigrations(*StopSmokingDatabase.MIGRATIONS).build()

/** Everything in [block] is stored together or not at all. */
suspend fun <T> StopSmokingDatabase.inTransaction(block: suspend () -> T): T =
    useWriterConnection { connection -> connection.immediateTransaction { block() } }
