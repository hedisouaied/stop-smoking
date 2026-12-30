package com.stopsmoking.app.core.gamification

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** XP is only ever added; nothing in the app removes an award. */
class XpLedger(private val dao: ProgressDao) {

    /** Call inside a transaction. Returns true when this award had not been paid before. */
    suspend fun award(key: String, amount: Int, at: Instant): Boolean =
        awardAll(listOf(key), amount, at) == 1

    /** Pays [amount] for each key not paid before and updates the totals once. Returns how many. */
    suspend fun awardAll(keys: List<String>, amount: Int, at: Instant): Int {
        require(amount > 0)
        val paid = keys.count { dao.insertAward(XpAward(key = it, amount = amount, awardedAt = at)) != -1L }
        if (paid > 0) {
            val total = dao.totalXp()
            val current = dao.progress() ?: UserProgress()
            dao.saveProgress(current.copy(totalXp = total, currentLevel = Levels.levelFor(total)))
        }
        return paid
    }

    fun observeCompletedMissions(date: LocalDate): Flow<List<String>> = dao.observeKeysEndingWith(date.toString())
}

/** Daily missions: small positive actions, each paid at most once per calendar day. */
enum class DailyMission(val id: String, val xp: Int) {
    COMMITMENT("commit", 10),
    BREATHING("breathe", 15),

    /** Paid for every finished day without a cigarette. The id is the one version 1.0.0 stored. */
    SMOKE_FREE_DAY("smoke-free", 20);

    fun key(date: LocalDate) = "$id@$date"
}
