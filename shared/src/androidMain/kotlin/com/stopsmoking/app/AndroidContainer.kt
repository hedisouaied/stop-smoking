package com.stopsmoking.app

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.data.open
import com.stopsmoking.app.core.notifications.AndroidNotifications

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore("settings")

/** The application object, for code that Android starts without a screen. */
interface ContainerOwner {
    val container: AppContainer
}

/** Same files as before the app was shared with iOS, so an update keeps every record. */
fun androidContainer(context: Context, version: String) = AppContainer(
    Room.databaseBuilder<StopSmokingDatabase>(context, StopSmokingDatabase.NAME).setDriver(AndroidSQLiteDriver()).open(),
    context.settingsStore,
    version,
    AndroidNotifications(context),
)
