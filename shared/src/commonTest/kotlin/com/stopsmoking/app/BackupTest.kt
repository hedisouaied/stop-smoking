package com.stopsmoking.app

import com.stopsmoking.app.core.backup.BackupCrypto
import com.stopsmoking.app.core.backup.BackupException
import com.stopsmoking.app.core.backup.BackupRepository
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.data.SpendingPeriod
import com.stopsmoking.app.core.streak.StreakStatus
import kotlin.io.encoding.Base64
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.runTest

class BackupTest : PlatformTest() {
    private val clock = FakeClock(at("2027-01-01T08:00:00"))

    private inner class Phone {
        val db = memoryDatabase()
        val settings = SettingsRepository(temporaryStore())
        val smoking = SmokingRepository(db, XpLedger(db.progressDao()), clock)
        val backup = BackupRepository(db, settings)
    }

    private val phones = mutableListOf<Phone>()
    private fun phone() = Phone().also(phones::add)

    @AfterTest fun close() = phones.forEach { it.db.close() }

    private suspend fun filled() = phone().apply {
        smoking.start()
        db.smokingDao().saveSpending(listOf(SmokingSpending(SmokingCategory.CHICHA, 12_500, SpendingPeriod.WEEK)))
        clock.advance(3.days)
        smoking.register()
        settings.setTheme(ThemePreference.LIGHT)
        settings.setDailyLimit(7)
        clock.advance(8.days)
        smoking.settle()
    }

    @Test fun `a backup restores every record on another phone`() = runTest {
        val old = filled()
        val new = phone()
        new.backup.restore(old.backup.export("correct horse"), "correct horse")
        new.smoking.settle()
        val a = old.db.smokingDao()
        val b = new.db.smokingDao()
        assertEquals(1, b.allEvents().size)
        assertEquals(a.allEvents(), b.allEvents())
        assertEquals(a.allAttempts(), b.allAttempts())
        assertEquals(a.allSpending(), b.allSpending())
        assertEquals(old.db.progressDao().progress(), new.db.progressDao().progress())
        assertEquals(ThemePreference.LIGHT, new.settings.current().theme)
        assertEquals(7, new.settings.current().dailyLimit)
    }

    @Test fun `a wrong password a damaged file or invalid content changes nothing`() = runTest {
        val phone = filled()
        val file = phone.backup.export("correct horse")
        val before = phone.db.smokingDao().allEvents()
        for ((bytes, password) in listOf(
            file to "wrong horse!",
            file.copyOf().also { it[file.size - 3] = (it[file.size - 3] + 1).toByte() } to "correct horse",
            file.copyOf(20) to "correct horse",
            BackupCrypto.encrypt("""{"version":1}""".encodeToByteArray(), "correct horse") to "correct horse",
        )) {
            assertTrue(runCatching { phone.backup.restore(bytes, password) }.exceptionOrNull() is BackupException)
            assertEquals(before, phone.db.smokingDao().allEvents())
        }
    }

    @Test fun `a backup made by the Android 1_0_0 app opens on every system`() = runTest {
        val phone = phone()
        phone.backup.restore(Base64.decode(ANDROID_BACKUP), "mot de passé 27")
        assertEquals(LocalDate(2027, 1, 3), phone.db.smokingDao().allEvents().single().date)
        assertEquals(listOf(StreakStatus.SUCCESSFUL, StreakStatus.ACTIVE), phone.db.smokingDao().allAttempts().map { it.status })
        assertEquals(20, phone.db.progressDao().totalXp())
        assertNull(phone.settings.current().dailyLimit)
    }

    @Test fun `the file does not contain readable records`() = runTest {
        val text = filled().backup.export("correct horse").map { it.toInt().toChar() }.joinToString("")
        assertFalse(text.contains("2027") || text.contains("CHICHA"))
    }

    @Test fun `clearing leaves a fresh app`() = runTest {
        val phone = filled()
        phone.backup.clearEverything()
        phone.smoking.settle()
        assertEquals(0, phone.db.smokingDao().run { allEvents().size + allAttempts().size + allSpending().size })
        assertEquals(0, phone.db.progressDao().totalXp())
        assertNull(phone.settings.current().dailyLimit)
    }
}

/** Encrypted with the Java cryptography the first Android version used; 1,000 rounds to keep the test quick. */
private const val ANDROID_BACKUP =
        "U1RTTQEAAAPoABEiM0RVZneImaq7zN3u/8jJysvMzc7P0NHS055rDfVh0j6xj1x3+dWqZTrjmeLL78ldDk8IxMzfYVGPzYVB5z1v" +
        "iMDbgXTxX5Boj4I1lassWWRs4hUZ9jU3Z3tGEEcx+KXPYgkQ/F4Hp34swHTGjPh6mrU0guxsmWOjdsgofrLJaDINWMr5mGtb4wjv" +
        "4IVWDgE1yPUitohGek/jnKcbhe7FTjrXblExXXx54iK8KrIbwRPWVGtZ5RrOP+5xPyFJdpfBkmQ1dRUR8t+cshVHY4Myx8ZhTWhJ" +
        "NKQCnMZm0z8jXzbCQbYQ3vCQRGawNMYDKhj9WENFNJqdq/r27Qar+gsVR1zw8zZGoS//xO4TIwvzCm/V1g6OJFXhs2yan1pCpOac" +
        "MFU9tua5RkM9YqjNoyYhddmn9sbhLMD/V4TKXkV20JyIk9QbusOC33tOfgETMf1ET2F/6XktTYmGr1SQ/nJLA7q8E6KScBIZOY3H" +
        "wjX5+APJZ7eTefSSfxHceMA4EexavhmfTwLrxnaAlt55uAg8DJR6io8soUOxOyUMuyFQDHMgd6HMCOuv3xqkQtzaLjgxlPp1Iiek" +
        "76JyGQM5vZrF/h/YQ0yM++zT8iZve2acrERW6sRvglz4krgz1HSHzAzhmLcRgnT6OJU/zfLkarB3mI8T"
