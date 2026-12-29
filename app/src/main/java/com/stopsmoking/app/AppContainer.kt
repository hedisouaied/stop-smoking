package com.stopsmoking.app

import android.app.Application
import android.content.Context
import com.stopsmoking.app.core.backup.BackupRepository
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.security.AppLock
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.settings.settingsStore
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.SystemAppClock
import com.stopsmoking.app.feature.smoking.data.SmokingRepository

/** Hand-written dependency graph: one instance of everything per process. */
class AppContainer(context: Context, val clock: AppClock = SystemAppClock) {
    private val database = StopSmokingDatabase.open(context)
    val settings = SettingsRepository(context.settingsStore)
    val smoking = SmokingRepository(database, XpLedger(database.progressDao()), clock)
    val backup = BackupRepository(database, settings)
    val appLock = AppLock(settings, clock)
}

class StopSmokingApplication : Application() {
    val container by lazy { AppContainer(this) }
}

val Context.appContainer: AppContainer get() = (applicationContext as StopSmokingApplication).container
