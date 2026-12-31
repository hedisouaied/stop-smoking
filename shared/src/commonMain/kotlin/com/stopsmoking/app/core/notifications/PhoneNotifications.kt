package com.stopsmoking.app.core.notifications

import androidx.compose.runtime.Composable
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.feature.smoking.domain.Announcement
import kotlin.time.Instant

data class Planned(val at: Instant, val announcement: Announcement)

/** The notification system of the phone. Everything is local: no server and no internet. */
interface PhoneNotifications {
    /** Whether the user lets this app show notifications. */
    suspend fun allowed(): Boolean

    /**
     * Replaces the whole plan. [missed] came due since the last plan. iOS has shown those itself;
     * Android shows them now, because there this call is what the alarm triggers. [strings] is the language in use.
     */
    suspend fun plan(missed: List<Announcement>, upcoming: List<Planned>, strings: Strings)
}

/** Returns a function that asks for permission; the system decides whether a question appears. */
@Composable
expect fun rememberNotificationRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit

/** Returns a function that opens this app's page in the phone's settings. */
@Composable
expect fun rememberNotificationSettings(): () -> Unit
