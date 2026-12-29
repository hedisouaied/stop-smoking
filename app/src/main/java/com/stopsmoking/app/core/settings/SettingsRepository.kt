package com.stopsmoking.app.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.stopsmoking.app.core.security.PinHash
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemePreference { DARK, LIGHT, SYSTEM }

data class AppSettings(
    val theme: ThemePreference = ThemePreference.DARK,
    val biometricEnabled: Boolean = false,
    val pinEnabled: Boolean = false,
    /** Shown beside amounts of money; the app never converts anything. */
    val currency: String = "TND",
) {
    val lockEnabled: Boolean get() = biometricEnabled || pinEnabled
}

data class PinState(val hash: PinHash?, val failedAttempts: Int, val lockedUntilMillis: Long)

val Context.settingsStore: DataStore<Preferences> by preferencesDataStore("settings")

class SettingsRepository(private val store: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            theme = ThemePreference.entries.firstOrNull { it.name == p[THEME] } ?: ThemePreference.DARK,
            biometricEnabled = p[BIOMETRIC] ?: false,
            pinEnabled = p[PIN_HASH] != null,
            currency = p[CURRENCY] ?: AppSettings().currency,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setTheme(theme: ThemePreference) = set { it[THEME] = theme.name }
    suspend fun setBiometric(enabled: Boolean) = set { it[BIOMETRIC] = enabled }
    suspend fun setCurrency(code: String) = set { it[CURRENCY] = code }

    suspend fun setPin(hash: PinHash) = set {
        it[PIN_HASH] = hash.encoded()
        it[PIN_FAILURES] = 0
        it[PIN_LOCKED_UNTIL] = 0
    }

    suspend fun removePin() = set {
        it.remove(PIN_HASH)
        it.remove(PIN_FAILURES)
        it.remove(PIN_LOCKED_UNTIL)
    }

    suspend fun pinState(): PinState = store.data.first().let { p ->
        PinState(p[PIN_HASH]?.let(PinHash::decode), p[PIN_FAILURES] ?: 0, p[PIN_LOCKED_UNTIL] ?: 0)
    }

    suspend fun setPinFailures(count: Int, lockedUntilMillis: Long) = set {
        it[PIN_FAILURES] = count
        it[PIN_LOCKED_UNTIL] = lockedUntilMillis
    }

    suspend fun clear() = set { it.clear() }

    private suspend fun set(change: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        store.edit { change(it) }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_FAILURES = intPreferencesKey("pin_failures")
        val PIN_LOCKED_UNTIL = longPreferencesKey("pin_locked_until")
        val CURRENCY = stringPreferencesKey("currency")
    }
}
