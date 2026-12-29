package com.stopsmoking.app.core.backup

import androidx.room.withTransaction
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.gamification.UserProgress
import com.stopsmoking.app.core.gamification.XpAward
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.data.SpendingPeriod
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Backup layout, kept apart from the Room entities so that the two can change separately. */
@Serializable
data class BackupData(
    val version: Int,
    val events: List<EventDto>,
    val attempts: List<AttemptDto>,
    val spending: List<SpendingDto>,
    val awards: List<AwardDto>,
    val settings: SettingsDto,
)

@Serializable data class EventDto(val id: Long, val at: Long, val date: String, val category: String)

@Serializable
data class AttemptDto(
    val id: Long, val start: Long, val end: Long?, val duration: Long?, val status: String,
    val milestone: Int, val eventId: Long?,
)

@Serializable data class SpendingDto(val category: String, val amount: Long, val period: String)
@Serializable data class AwardDto(val key: String, val amount: Int, val at: Long)
@Serializable data class SettingsDto(val theme: String, val currency: String)

/** PIN and biometric choices are left out: a backup must not change who can open the app. */
class BackupRepository(private val db: StopSmokingDatabase, private val settings: SettingsRepository) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun export(password: String): ByteArray {
        val data = snapshot()
        return withContext(Dispatchers.Default) {
            BackupCrypto.encrypt(json.encodeToString(BackupData.serializer(), data).toByteArray(), password)
        }
    }

    /** Reads and validates everything first; existing data is replaced only if all of it is valid. */
    suspend fun restore(file: ByteArray, password: String) {
        val data = withContext(Dispatchers.Default) {
            val plain = BackupCrypto.decrypt(file, password)
            try {
                Parsed(json.decodeFromString(BackupData.serializer(), plain.decodeToString()))
            } catch (e: IllegalArgumentException) { // includes SerializationException
                throw BackupException("The backup content is not valid.", e)
            } catch (e: DateTimeException) {
                throw BackupException("The backup content is not valid.", e)
            }
        }
        db.withTransaction {
            deleteAll()
            db.smokingDao().run {
                insertEvents(data.events)
                insertAttempts(data.attempts)
                saveSpending(data.spending)
            }
            db.progressDao().run {
                insertAwards(data.awards)
                val total = data.awards.sumOf { it.amount }
                saveProgress(UserProgress(totalXp = total, currentLevel = Levels.levelFor(total)))
            }
        }
        settings.setTheme(data.theme)
        settings.setCurrency(data.currency)
    }

    suspend fun clearEverything() {
        db.withTransaction { deleteAll() }
        settings.clear()
    }

    // Room's clearAllTables() may not run inside a transaction, so the tables are emptied here.
    private fun deleteAll() {
        val sql = db.openHelper.writableDatabase
        listOf("smoke_free_attempt", "smoking_event", "smoking_spending", "xp_award", "user_progress")
            .forEach { sql.execSQL("DELETE FROM $it") }
    }

    private suspend fun snapshot(): BackupData {
        val prefs = settings.current()
        return db.withTransaction {
            val smoking = db.smokingDao()
            BackupData(
                version = VERSION,
                events = smoking.allEvents().map {
                    EventDto(it.id, it.timestamp.toEpochMilli(), it.date.toString(), it.category.name)
                },
                attempts = smoking.allAttempts().map {
                    AttemptDto(
                        it.id, it.startDate.toEpochMilli(), it.endDate?.toEpochMilli(), it.durationMillis,
                        it.status.name, it.milestoneReached, it.endedByEventId,
                    )
                },
                spending = smoking.allSpending().map { SpendingDto(it.category.name, it.amountMillis, it.period.name) },
                awards = db.progressDao().allAwards().map { AwardDto(it.key, it.amount, it.awardedAt.toEpochMilli()) },
                settings = SettingsDto(prefs.theme.name, prefs.currency),
            )
        }
    }

    private companion object {
        const val VERSION = 1
    }

    private class Parsed(data: BackupData) {
        init {
            require(data.version in 1..VERSION) { "Unknown backup version" }
        }

        val events = data.events.map {
            SmokingEvent(it.id, Instant.ofEpochMilli(it.at), LocalDate.parse(it.date), SmokingCategory.valueOf(it.category))
        }
        val attempts = data.attempts.map {
            SmokeFreeAttempt(
                it.id, Instant.ofEpochMilli(it.start), it.end?.let(Instant::ofEpochMilli), it.duration,
                StreakStatus.valueOf(it.status), it.milestone, it.eventId,
            )
        }
        val spending = data.spending.map {
            require(it.amount > 0)
            SmokingSpending(SmokingCategory.valueOf(it.category), it.amount, SpendingPeriod.valueOf(it.period))
        }
        val awards = data.awards.map {
            require(it.amount > 0)
            XpAward(key = it.key, amount = it.amount, awardedAt = Instant.ofEpochMilli(it.at))
        }
        val theme = ThemePreference.valueOf(data.settings.theme)
        val currency = data.settings.currency.also { require(it.isNotBlank() && it.length <= 5) }

        init {
            require(events.distinctBy { it.id }.size == events.size)
            require(attempts.distinctBy { it.id }.size == attempts.size)
            require(attempts.count { it.status == StreakStatus.ACTIVE } <= 1)
            require(attempts.all { (it.status == StreakStatus.ACTIVE) == (it.endDate == null) })
            require(attempts.all { a -> a.endedByEventId == null || events.any { it.id == a.endedByEventId } })
            require(awards.distinctBy { it.key }.size == awards.size)
        }
    }
}
