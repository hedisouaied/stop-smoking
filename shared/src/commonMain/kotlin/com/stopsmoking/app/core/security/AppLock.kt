package com.stopsmoking.app.core.security

import androidx.compose.runtime.staticCompositionLocalOf
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.time.AppClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed interface PinResult {
    data object Correct : PinResult
    data class Wrong(val attemptsLeft: Int) : PinResult
    data class Blocked(val seconds: Long) : PinResult
}

/** True while the lock screen covers the app. Dialogs are separate windows and must hide themselves. */
val LocalAppLocked = staticCompositionLocalOf { false }

/** Holds whether this process is unlocked. A new process always starts locked. */
class AppLock(private val settings: SettingsRepository, private val clock: AppClock) {
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var leftAt: Long? = null

    fun unlock() {
        _unlocked.value = true
    }

    /** [elapsedMillis] is monotonic time since boot, which the user cannot turn back. */
    fun onBackground(elapsedMillis: Long) {
        leftAt = elapsedMillis
    }

    fun onForeground(elapsedMillis: Long) {
        val left = leftAt ?: return
        if (elapsedMillis - left > GRACE_MILLIS) _unlocked.value = false
        leftAt = null
    }

    suspend fun tryPin(pin: String): PinResult {
        val state = settings.pinState()
        val now = clock.now().toEpochMilliseconds()
        if (now < state.lockedUntilMillis) return PinResult.Blocked(secondsUntil(state.lockedUntilMillis, now))
        val matches = withContext(Dispatchers.Default) { state.hash?.matches(pin) ?: false }
        if (matches) {
            settings.setPinFailures(0, 0)
            unlock()
            return PinResult.Correct
        }
        val failures = state.failedAttempts + 1
        // From the fifth failure on: 30 s, then doubling up to 32 minutes.
        val pause = if (failures < FREE_ATTEMPTS) 0 else 30_000L shl (failures - FREE_ATTEMPTS).coerceAtMost(6)
        settings.setPinFailures(failures, if (pause == 0L) 0 else now + pause)
        return if (pause == 0L) PinResult.Wrong(FREE_ATTEMPTS - failures) else PinResult.Blocked(pause / 1000)
    }

    private fun secondsUntil(until: Long, now: Long) = (until - now + 999) / 1000

    private companion object {
        const val GRACE_MILLIS = 15_000L
        const val FREE_ATTEMPTS = 5
    }
}
