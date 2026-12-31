package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.i18n.Strings
import kotlin.time.Duration

/** One notification: sent when a streak has lasted [after]. [id] is unique, so nothing appears twice. */
data class Announcement(val id: String, val after: Duration, val title: String, val text: String)

/** One for every badge and one for every phase of the recovery timeline, in the order they are reached. */
fun Strings.announcements(): List<Announcement> = (
    SmokeFreeMilestones.all.map {
        val text = of(it)
        Announcement("badge-${it.key}", it.after, badgeNotificationTitle(text.title), badgeNotificationText(text.label, it.xp))
    } + Recovery.points.map {
        val text = of(it)
        Announcement(
            "phase-${it.after.inWholeMinutes}", it.after,
            phaseNotificationTitle(text.title), phaseNotificationText(text.label, text.text),
        )
    }
    ).sortedBy { it.after }
