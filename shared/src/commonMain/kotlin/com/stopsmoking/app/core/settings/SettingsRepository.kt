package com.stopsmoking.app.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.notifications.Announced
import com.stopsmoking.app.core.security.PinHash
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemePreference { DARK, LIGHT, SYSTEM }

const val DAILY_LIMIT_MAX = 99

data class AppSettings(
    val theme: ThemePreference = ThemePreference.LIGHT,
    val biometricEnabled: Boolean = false,
    val pinEnabled: Boolean = false,
    /** The most cigarettes the user allows themselves in a day; null when no limit is set. */
    val dailyLimit: Int? = null,
    /** Wanted by the user; the phone must allow them as well. */
    val notifications: Boolean = true,
    /** The permission question has been shown once without the user asking for it. */
    val notificationsAsked: Boolean = false,
    /** Null follows the phone. */
    val language: Language? = null,
) {
    val spoken: Language get() = language ?: Language.ofPhone()
    val strings: Strings get() = spoken.strings
    val lockEnabled: Boolean get() = biometricEnabled || pinEnabled
}

data class PinState(val hash: PinHash?, val failedAttempts: Int, val lockedUntilMillis: Long)

class SettingsRepository(private val store: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            theme = ThemePreference.entries.firstOrNull { it.name == p[THEME] } ?: AppSettings().theme,
            biometricEnabled = p[BIOMETRIC] ?: false,
            pinEnabled = p[PIN_HASH] != null,
            dailyLimit = p[DAILY_LIMIT],
            notifications = p[NOTIFICATIONS] ?: true,
            notificationsAsked = p[NOTIFICATIONS_ASKED] ?: false,
            language = Language.entries.firstOrNull { it.code == p[LANGUAGE] },
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setTheme(theme: ThemePreference) = set { it[THEME] = theme.name }
    suspend fun setLanguage(language: Language) = set { it[LANGUAGE] = language.code }
    suspend fun setBiometric(enabled: Boolean) = set { it[BIOMETRIC] = enabled }
    suspend fun setDailyLimit(limit: Int?) = set { if (limit == null) it.remove(DAILY_LIMIT) else it[DAILY_LIMIT] = limit }

    suspend fun setNotifications(enabled: Boolean) = set { it[NOTIFICATIONS] = enabled }
    suspend fun setNotificationsAsked() = set { it[NOTIFICATIONS_ASKED] = true }

    suspend fun announced(): Announced? = store.data.first().let { p ->
        val start = p[ANNOUNCED_START] ?: return null
        Announced(Instant.fromEpochMilliseconds(start), Instant.fromEpochMilliseconds(p[ANNOUNCED_UNTIL] ?: return null))
    }

    suspend fun setAnnounced(value: Announced?) = set {
        if (value == null) {
            it.remove(ANNOUNCED_START)
            it.remove(ANNOUNCED_UNTIL)
        } else {
            it[ANNOUNCED_START] = value.start.toEpochMilliseconds()
            it[ANNOUNCED_UNTIL] = value.until.toEpochMilliseconds()
        }
    }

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

    private suspend fun set(change: (MutablePreferences) -> Unit) {
        store.edit { change(it) }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_FAILURES = intPreferencesKey("pin_failures")
        val PIN_LOCKED_UNTIL = longPreferencesKey("pin_locked_until")
        val DAILY_LIMIT = intPreferencesKey("daily_limit")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val NOTIFICATIONS_ASKED = booleanPreferencesKey("notifications_asked")
        val ANNOUNCED_START = longPreferencesKey("announced_start")
        val ANNOUNCED_UNTIL = longPreferencesKey("announced_until")
    }
}
