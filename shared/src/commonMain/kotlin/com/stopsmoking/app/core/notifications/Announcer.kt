package com.stopsmoking.app.core.notifications

import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.domain.announcements
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps the phone's planned notifications in step with the running streak. */
class Announcer(
    private val smoking: SmokingRepository,
    private val settings: SettingsRepository,
    private val phone: PhoneNotifications,
    private val clock: AppClock,
) {
    private val mutex = Mutex()

    suspend fun allowed(): Boolean = phone.allowed()

    /** Plans once, then again whenever a streak starts, ends or resumes, or the switch or the language changes. */
    suspend fun follow() = combine(
        smoking.attempts.map { all -> all.lastOrNull { it.status == StreakStatus.ACTIVE }?.startDate },
        settings.settings.map { it.notifications to it.spoken },
        ::Pair,
    ).distinctUntilChanged().collect { sync() }

    /** Safe to call any number of times. Finishes even when the app is being left. */
    suspend fun sync() = withContext(NonCancellable) {
        mutex.withLock {
            val start = smoking.activeStart()
            val wanted = settings.current()
            val strings = wanted.strings
            if (start == null || !wanted.notifications || !phone.allowed()) {
                settings.setAnnounced(null)
                phone.plan(emptyList(), emptyList(), strings)
                return@withLock
            }
            val now = clock.now()
            // A streak seen for the first time, such as one from a backup, does not replay its past.
            val until = settings.announced()?.takeIf { it.start == start }?.until ?: now
            val planned = strings.announcements().map { Planned(start + it.after, it) }
            phone.plan(
                missed = planned.filter { it.at > until && it.at <= now }.map { it.announcement },
                upcoming = planned.filter { it.at > now },
                strings = strings,
            )
            settings.setAnnounced(Announced(start, now))
        }
    }
}
