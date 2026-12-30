package com.stopsmoking.app.core.backup

import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.inTransaction
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.gamification.UserProgress
import com.stopsmoking.app.core.gamification.XpAward
import com.stopsmoking.app.core.settings.DAILY_LIMIT_MAX
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.data.SpendingPeriod
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Backup layout, kept apart from the Room entities so that the two can change separately. */
@Serializable
data class BackupData(
    val version: Int,
    val events: List<EventDto>,
    val attempts: List<AttemptDto>,
    /** Amounts entered in version 1.0.0. The app no longer shows them, but does not throw them away. */
    val spending: List<SpendingDto> = emptyList(),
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
@Serializable data class SettingsDto(val theme: String, val dailyLimit: Int? = null)

/** PIN and biometric choices are left out: a backup must not change who can open the app. */
class BackupRepository(private val db: StopSmokingDatabase, private val settings: SettingsRepository) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun export(password: String): ByteArray {
        val data = snapshot()
        return withContext(Dispatchers.Default) {
            BackupCrypto.encrypt(json.encodeToString(BackupData.serializer(), data).encodeToByteArray(), password)
        }
    }

    /** Reads and validates everything first; existing data is replaced only if all of it is valid. */
    suspend fun restore(file: ByteArray, password: String) {
        val data = withContext(Dispatchers.Default) {
            val plain = BackupCrypto.decrypt(file, password)
            try {
                Parsed(json.decodeFromString(BackupData.serializer(), plain.decodeToString()))
            } catch (e: IllegalArgumentException) { // includes SerializationException and unreadable dates
                throw BackupException("The backup content is not valid.", e)
            }
        }
        db.inTransaction {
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
        settings.setDailyLimit(data.dailyLimit)
    }

    suspend fun clearEverything() {
        db.inTransaction { deleteAll() }
        settings.clear()
    }

    // Room's clearAllTables() may not run inside a transaction, so the tables are emptied here.
    private suspend fun deleteAll() {
        db.smokingDao().run {
            clearAttempts()
            clearEvents()
            clearSpending()
        }
        db.progressDao().run {
            clearAwards()
            clearProgress()
        }
    }

    private suspend fun snapshot(): BackupData {
        val prefs = settings.current()
        return db.inTransaction {
            val smoking = db.smokingDao()
            BackupData(
                version = VERSION,
                events = smoking.allEvents().map {
                    EventDto(it.id, it.timestamp.toEpochMilliseconds(), it.date.toString(), it.category.name)
                },
                attempts = smoking.allAttempts().map {
                    AttemptDto(
                        it.id, it.startDate.toEpochMilliseconds(), it.endDate?.toEpochMilliseconds(), it.durationMillis,
                        it.status.name, it.milestoneReached, it.endedByEventId,
                    )
                },
                spending = smoking.allSpending().map { SpendingDto(it.category.name, it.amountMillis, it.period.name) },
                awards = db.progressDao().allAwards().map { AwardDto(it.key, it.amount, it.awardedAt.toEpochMilliseconds()) },
                settings = SettingsDto(prefs.theme.name, prefs.dailyLimit),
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
            SmokingEvent(it.id, Instant.fromEpochMilliseconds(it.at), LocalDate.parse(it.date), SmokingCategory.valueOf(it.category))
        }
        val attempts = data.attempts.map {
            SmokeFreeAttempt(
                it.id, Instant.fromEpochMilliseconds(it.start), it.end?.let(Instant::fromEpochMilliseconds), it.duration,
                StreakStatus.valueOf(it.status), it.milestone, it.eventId,
            )
        }
        val spending = data.spending.map {
            require(it.amount > 0)
            SmokingSpending(SmokingCategory.valueOf(it.category), it.amount, SpendingPeriod.valueOf(it.period))
        }
        val awards = data.awards.map {
            require(it.amount > 0)
            XpAward(key = it.key, amount = it.amount, awardedAt = Instant.fromEpochMilliseconds(it.at))
        }
        val theme = ThemePreference.valueOf(data.settings.theme)
        val dailyLimit = data.settings.dailyLimit?.also { require(it in 0..DAILY_LIMIT_MAX) }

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
