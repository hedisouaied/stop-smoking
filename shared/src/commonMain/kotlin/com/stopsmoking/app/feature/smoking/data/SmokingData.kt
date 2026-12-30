package com.stopsmoking.app.feature.smoking.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.stopsmoking.app.core.streak.StreakStatus
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * The app registers cigarettes only. The other two were offered by version 1.0.0 and stay here so that
 * records and backups made with it still open.
 */
enum class SmokingCategory { CIGARETTE, CHICHA, VAPE }

/** One smoking event; each one ends the running smoke-free streak. */
@Entity(tableName = "smoking_event", indices = [Index("timestamp"), Index("date")])
data class SmokingEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Instant,
    val date: LocalDate,
    val category: SmokingCategory,
)

@Entity(
    tableName = "smoke_free_attempt",
    foreignKeys = [
        ForeignKey(
            entity = SmokingEvent::class,
            parentColumns = ["id"],
            childColumns = ["endedByEventId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("endedByEventId"), Index("status")],
)
data class SmokeFreeAttempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startDate: Instant,
    val endDate: Instant? = null,
    val durationMillis: Long? = null,
    val status: StreakStatus = StreakStatus.ACTIVE,
    /** Longest milestone of at least a day that was reached, in days; 0 when none was. */
    val milestoneReached: Int = 0,
    val endedByEventId: Long? = null,
)

enum class SpendingPeriod { DAY, WEEK, MONTH }

/** What the user of version 1.0.0 said they used to spend. Kept, no longer shown. */
@Entity(tableName = "smoking_spending")
data class SmokingSpending(
    @PrimaryKey val category: SmokingCategory,
    /** Thousandths of the currency unit: the dinar has three decimals. */
    val amountMillis: Long,
    val period: SpendingPeriod,
)

@Dao
interface SmokingDao {
    @Query("SELECT * FROM smoking_event ORDER BY timestamp, id")
    fun observeEvents(): Flow<List<SmokingEvent>>

    @Query("SELECT * FROM smoking_event ORDER BY timestamp, id")
    suspend fun allEvents(): List<SmokingEvent>

    @Query("SELECT * FROM smoking_event ORDER BY id DESC LIMIT 1")
    suspend fun lastEvent(): SmokingEvent?

    @Insert suspend fun insertEvent(event: SmokingEvent): Long

    @Query("DELETE FROM smoking_event WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Query("SELECT * FROM smoke_free_attempt ORDER BY id")
    fun observeAttempts(): Flow<List<SmokeFreeAttempt>>

    @Query("SELECT * FROM smoke_free_attempt ORDER BY id")
    suspend fun allAttempts(): List<SmokeFreeAttempt>

    @Query("SELECT * FROM smoke_free_attempt WHERE status = 'ACTIVE' ORDER BY id DESC LIMIT 1")
    suspend fun activeAttempt(): SmokeFreeAttempt?

    @Query("SELECT * FROM smoke_free_attempt WHERE endedByEventId = :eventId")
    suspend fun attemptEndedBy(eventId: Long): SmokeFreeAttempt?

    @Insert suspend fun insertAttempt(attempt: SmokeFreeAttempt): Long
    @Update suspend fun updateAttempt(attempt: SmokeFreeAttempt)

    @Query("DELETE FROM smoke_free_attempt WHERE id = :id")
    suspend fun deleteAttempt(id: Long)

    @Query("SELECT * FROM smoking_spending")
    suspend fun allSpending(): List<SmokingSpending>

    @Upsert suspend fun saveSpending(spending: List<SmokingSpending>)

    @Query("DELETE FROM smoking_spending")
    suspend fun clearSpending()

    @Query("DELETE FROM smoke_free_attempt")
    suspend fun clearAttempts()

    @Query("DELETE FROM smoking_event")
    suspend fun clearEvents()

    @Insert suspend fun insertEvents(events: List<SmokingEvent>)
    @Insert suspend fun insertAttempts(attempts: List<SmokeFreeAttempt>)
}
