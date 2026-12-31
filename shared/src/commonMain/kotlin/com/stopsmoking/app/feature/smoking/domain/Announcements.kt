package com.stopsmoking.app.feature.smoking.domain

import kotlin.time.Duration

/** One notification: sent when a streak has lasted [after]. [id] is unique, so nothing appears twice. */
data class Announcement(val id: String, val after: Duration, val title: String, val text: String)

/** One for every badge and one for every phase of the recovery timeline, in the order they are reached. */
object Announcements {
    val all: List<Announcement> = (
        SmokeFreeMilestones.all.map {
            Announcement("badge-${it.key}", it.after, "Badge earned: ${it.title}", "${it.label} without a cigarette, worth ${it.xp} XP.")
        } + Recovery.points.map {
            Announcement("phase-${it.after.inWholeMinutes}", it.after, "Recovery: ${it.title}", "${it.label} smoke-free. ${it.text}")
        }
        ).sortedBy { it.after }
}
