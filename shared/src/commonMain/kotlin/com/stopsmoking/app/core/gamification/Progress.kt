package com.stopsmoking.app.core.gamification

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/** One row holding the running totals. Rebuilt from [XpAward] on change. */
@Entity(tableName = "user_progress")
data class UserProgress(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val currentLevel: Int = 1,
)

/**
 * Append-only XP ledger. [key] names the achievement being paid for (for example
 * "streak:12:7"), and its unique index makes every award payable once only.
 */
@Entity(tableName = "xp_award", indices = [Index("key", unique = true)])
data class XpAward(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val amount: Int,
    val awardedAt: Instant,
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM user_progress WHERE id = 1")
    fun observeProgress(): Flow<UserProgress?>

    @Query("SELECT * FROM user_progress WHERE id = 1")
    suspend fun progress(): UserProgress?

    @Upsert
    suspend fun saveProgress(progress: UserProgress)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAward(award: XpAward): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_award")
    suspend fun totalXp(): Int

    @Query("SELECT * FROM xp_award ORDER BY id")
    suspend fun allAwards(): List<XpAward>

    @Query("SELECT `key` FROM xp_award WHERE `key` LIKE '%@' || :suffix")
    fun observeKeysEndingWith(suffix: String): Flow<List<String>>

    @Insert
    suspend fun insertAwards(awards: List<XpAward>)

    @Query("DELETE FROM xp_award")
    suspend fun clearAwards()

    @Query("DELETE FROM user_progress")
    suspend fun clearProgress()
}
