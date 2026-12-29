package com.stopsmoking.app.core.gamification

import kotlin.time.Instant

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
}
