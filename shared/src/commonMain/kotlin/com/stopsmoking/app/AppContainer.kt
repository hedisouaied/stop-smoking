package com.stopsmoking.app

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.stopsmoking.app.core.backup.BackupRepository
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.notifications.Announcer
import com.stopsmoking.app.core.notifications.PhoneNotifications
import com.stopsmoking.app.core.security.AppLock
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.SystemAppClock
import com.stopsmoking.app.feature.smoking.data.SmokingRepository

/** Hand-written dependency graph: one instance of everything per process. */
class AppContainer(
    database: StopSmokingDatabase,
    settingsStore: DataStore<Preferences>,
    /** Version name shown in the settings. */
    val version: String,
    notifications: PhoneNotifications,
    val clock: AppClock = SystemAppClock,
) {
    val settings = SettingsRepository(settingsStore)
    val xp = XpLedger(database.progressDao())
    val smoking = SmokingRepository(database, xp, clock)
    val backup = BackupRepository(database, settings)
    val announcer = Announcer(smoking, settings, notifications, clock)
    val appLock = AppLock(settings, clock)
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer provided") }
