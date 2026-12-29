package com.stopsmoking.app

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
import java.io.File
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupTest {
    @get:Rule val folder = TemporaryFolder()
    private val clock = FakeClock(at("2027-01-01T08:00:00"))

    private inner class Phone(name: String) {
        val db = memoryDatabase()
        val settings = SettingsRepository(PreferenceDataStoreFactory.create { File(folder.root, "$name.preferences_pb") })
        val smoking = SmokingRepository(db, XpLedger(db.progressDao()), clock)
        val backup = BackupRepository(db, settings)
    }

    private val phones = mutableListOf<Phone>()
    private fun phone(name: String) = Phone(name).also(phones::add)

    @After fun close() = phones.forEach { it.db.close() }

    private suspend fun filled() = phone("old").apply {
        smoking.start()
        smoking.setSpending(listOf(SmokingSpending(SmokingCategory.CHICHA, 12_500, SpendingPeriod.WEEK)))
        clock.advance(Duration.ofDays(3))
        smoking.register(SmokingCategory.VAPE)
        settings.setTheme(ThemePreference.LIGHT)
        settings.setCurrency("EUR")
        clock.advance(Duration.ofDays(8))
        smoking.settle()
    }

    @Test fun `a backup restores every record on another phone`() = runTest {
        val old = filled()
        val new = phone("new")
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
        assertEquals("EUR", new.settings.current().currency)
    }

    @Test fun `a wrong password, a damaged file or invalid content changes nothing`() = runTest {
        val phone = filled()
        val file = phone.backup.export("correct horse")
        val before = phone.db.smokingDao().allEvents()
        for ((bytes, password) in listOf(
            file to "wrong horse!",
            file.copyOf().also { it[file.size - 3] = (it[file.size - 3] + 1).toByte() } to "correct horse",
            file.copyOf(20) to "correct horse",
            BackupCrypto.encrypt("""{"version":1}""".toByteArray(), "correct horse") to "correct horse",
        )) {
            assertTrue(runCatching { phone.backup.restore(bytes, password) }.exceptionOrNull() is BackupException)
            assertEquals(before, phone.db.smokingDao().allEvents())
        }
    }

    @Test fun `the file does not contain readable records`() = runTest {
        val text = filled().backup.export("correct horse").toString(Charsets.ISO_8859_1)
        assertFalse(text.contains("2027") || text.contains("CHICHA"))
    }

    @Test fun `clearing leaves a fresh app`() = runTest {
        val phone = filled()
        phone.backup.clearEverything()
        phone.smoking.settle()
        assertEquals(0, phone.db.smokingDao().run { allEvents().size + allAttempts().size + allSpending().size })
        assertEquals(0, phone.db.progressDao().totalXp())
        assertEquals("TND", phone.settings.current().currency)
    }
}
