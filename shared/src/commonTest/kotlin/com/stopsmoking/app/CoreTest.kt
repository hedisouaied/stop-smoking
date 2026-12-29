package com.stopsmoking.app

import com.stopsmoking.app.core.data.StopSmokingDatabase
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.format
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.security.AppLock
import com.stopsmoking.app.core.security.PinHash
import com.stopsmoking.app.core.security.PinResult
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.feature.smoking.ui.parseAmount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class CoreTest {
    @Test fun `level curve`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 5), listOf(0, 99, 100, 299, 300, 1000).map(Levels::levelFor))
        val p = Levels.progress(150)
        assertEquals(50, p.xpIntoLevel)
        assertEquals(200, p.xpForNext)
    }

    @Test fun `durations read naturally`() {
        assertEquals("0 min", Format.duration(Duration.ZERO))
        assertEquals("2 h 5 min", Format.duration(125.minutes))
        assertEquals("3 d", Format.duration(3.days))
        assertEquals("12 d 4 h", Format.duration(292.hours))
        assertEquals("–", Format.duration(null))
    }

    @Test fun `amounts are read with a point or a comma`() {
        assertEquals(listOf(8_500L, 8_500L, 12_000L, 1L), listOf("8.5", "8,500", "12", "0.001").map(::parseAmount))
        assertEquals(listOf(null, null, null, null), listOf("", "-3", "1.2345", "abc").map(::parseAmount))
        assertEquals("1,234.500 TND", Format.money(1_234_500, "TND"))
        assertEquals("12.50 EUR", Format.money(12_500, "EUR"))
    }

    @Test fun `estimates and dates are written in one way everywhere`() {
        assertEquals(listOf("0.0 TND", "9.9 TND", "10 TND", "1,235 TND"), listOf(0L, 9_949L, 10_499L, 1_234_500L).map { Format.roundMoney(it, "TND") })
        assertEquals("4 Sept 2027, 08:05", at("2027-09-04T08:05:00").format(TUNIS, Format.dateTime))
        assertEquals("31 Jan 2027", at("2027-01-31T10:00:00").format(TUNIS, Format.shortDate))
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

class AppLockTest : PlatformTest() {
    private val clock = FakeClock(at("2027-01-01T08:00:00"))
    private val settings by lazy {
        SettingsRepository(temporaryStore())
    }
    private val lock by lazy { AppLock(settings, clock) }

    @Test fun `five wrong pins cause a pause that also blocks the right one`() = runTest {
        settings.setPin(PinHash.create("111111"))
        repeat(4) { assertEquals(PinResult.Wrong(4 - it), lock.tryPin("000000")) }
        assertEquals(PinResult.Blocked(30), lock.tryPin("000000"))
        assertEquals(PinResult.Blocked(30), lock.tryPin("111111"))
        assertFalse(lock.unlocked.value)
        clock.advance(31.seconds)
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
