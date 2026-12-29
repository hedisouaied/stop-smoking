package com.stopsmoking.app.core.gamification

/**
 * Level curve. Reaching level n takes 50 * n * (n - 1) XP in total:
 * level 2 = 100, level 3 = 300, level 4 = 600, level 5 = 1000. Each level costs 100 XP more
 * than the one before it.
 */
object Levels {
    fun xpForLevel(level: Int): Int = 50 * level * (level - 1)

    fun levelFor(totalXp: Int): Int {
        var level = 1
        while (xpForLevel(level + 1) <= totalXp) level++
        return level
    }

    fun progress(totalXp: Int): LevelProgress {
        val level = levelFor(totalXp)
        val floor = xpForLevel(level)
        val ceiling = xpForLevel(level + 1)
        return LevelProgress(level, totalXp, totalXp - floor, ceiling - floor)
    }
}

data class LevelProgress(val level: Int, val totalXp: Int, val xpIntoLevel: Int, val xpForNext: Int) {
    val fraction: Float get() = xpIntoLevel.toFloat() / xpForNext
    val remaining: Int get() = xpForNext - xpIntoLevel
}
