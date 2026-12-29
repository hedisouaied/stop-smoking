package com.stopsmoking.app

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.security.AppLock
import com.stopsmoking.app.core.security.PinHash
import com.stopsmoking.app.core.security.PinResult
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.feature.smoking.ui.parseAmount
import java.io.File
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class CoreTest {
    @Test fun `level curve`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 5), listOf(0, 99, 100, 299, 300, 1000).map(Levels::levelFor))
        val p = Levels.progress(150)
        assertEquals(50, p.xpIntoLevel)
        assertEquals(200, p.xpForNext)
    }

    @Test fun `durations read naturally`() {
        assertEquals("0 min", Format.duration(Duration.ZERO))
        assertEquals("2 h 5 min", Format.duration(Duration.ofMinutes(125)))
        assertEquals("3 d", Format.duration(Duration.ofDays(3)))
        assertEquals("12 d 4 h", Format.duration(Duration.ofHours(292)))
        assertEquals("–", Format.duration(null))
    }

    @Test fun `amounts are read with a point or a comma`() {
        assertEquals(listOf(8_500L, 8_500L, 12_000L, 1L), listOf("8.5", "8,500", "12", "0.001").map(::parseAmount))
        assertEquals(listOf(null, null, null, null), listOf("", "-3", "1.2345", "abc").map(::parseAmount))
        assertEquals("1,234.500 TND", Format.money(1_234_500, "TND"))
        assertEquals("12.50 EUR", Format.money(12_500, "EUR"))
    }

    @Test fun `every schema step has a migration`() {
        val steps = StopSmokingDatabase.MIGRATIONS.map { it.startVersion to it.endVersion }
        assertEquals((1 until StopSmokingDatabase.VERSION).map { it to it + 1 }, steps)
    }

    @Test fun `pin hashes`() {
        val stored = PinHash.decode(PinHash.create("204719").encoded())
        assertTrue(stored.matches("204719"))
        assertFalse(stored.matches("204718"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppLockTest {
    @get:Rule val folder = TemporaryFolder()
    private val clock = FakeClock(at("2027-01-01T08:00:00"))
    private val settings by lazy {
        SettingsRepository(PreferenceDataStoreFactory.create { File(folder.root, "lock.preferences_pb") })
    }
    private val lock by lazy { AppLock(settings, clock) }

    @Test fun `five wrong pins cause a pause that also blocks the right one`() = runTest {
        settings.setPin(PinHash.create("111111"))
        repeat(4) { assertEquals(PinResult.Wrong(4 - it), lock.tryPin("000000")) }
        assertEquals(PinResult.Blocked(30), lock.tryPin("000000"))
        assertEquals(PinResult.Blocked(30), lock.tryPin("111111"))
        assertFalse(lock.unlocked.value)
        clock.advance(Duration.ofSeconds(31))
        assertEquals(PinResult.Correct, lock.tryPin("111111"))
        assertTrue(lock.unlocked.value)
    }

    @Test fun `leaving the app locks it after a short grace period`() {
        lock.unlock()
        lock.onBackground(0)
        lock.onForeground(10_000)
        assertTrue(lock.unlocked.value)
        lock.onBackground(20_000)
        lock.onForeground(60_000)
        assertFalse(lock.unlocked.value)
    }
}
