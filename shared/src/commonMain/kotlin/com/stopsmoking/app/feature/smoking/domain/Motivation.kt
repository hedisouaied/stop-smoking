package com.stopsmoking.app.feature.smoking.domain

import kotlinx.datetime.LocalDate

/** The line under the streak: one a day, always the same one for the same day. */
object Motivation {
    const val TAGLINE = "Your body deserves better."

    /** Answers a cigarette smoked today, whatever the day's line would have been. */
    const val AFTER_CIGARETTE = "Don't restart tomorrow. Restart now."

    val lines = listOf(
        TAGLINE,
        "A craving is loud. That doesn't make it important.",
        "You don't have to quit forever today. Just skip the next one.",
        "You have outlasted every craving you didn't light.",
        "Bored and craving feel similar. Check which one it is.",
        "\"Just one\" has never once been just one.",
        "The cigarette will still be there tomorrow. So will your reasons to skip it.",
        "Your lungs work all day for you. Give them an easy shift.",
        "Coffee tastes better than you remember. Give it a few days.",
        "Leave the lighter at home. It won't miss you.",
        "One cigarette ends a streak. It doesn't erase the days before it.",
        "Every hour without smoke is an hour your body uses.",
    )

    fun lineFor(date: LocalDate, smokedToday: Boolean): String =
        if (smokedToday) AFTER_CIGARETTE else lines[date.toEpochDays().mod(lines.size)]
}
