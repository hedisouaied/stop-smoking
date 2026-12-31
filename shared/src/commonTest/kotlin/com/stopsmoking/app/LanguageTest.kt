package com.stopsmoking.app

import com.stopsmoking.app.core.i18n.Arabic
import com.stopsmoking.app.core.i18n.French
import com.stopsmoking.app.core.i18n.Language
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.YearMonth

class LanguageTest : PlatformTest() {
    @Test fun `every language has a text for every badge phase and day`() {
        for (t in Language.entries.map { it.strings }) {
            assertEquals(SmokeFreeMilestones.all.map { it.key }, t.badges.keys.toList())
            assertEquals(Recovery.points.size, t.phases.size)
            assertTrue(t.phases.all { it.label.isNotBlank() && it.title.isNotBlank() && it.text.length > 30 })
            assertEquals(Language.ENGLISH.strings.organTitles.mapValues { it.value.keys }, t.organTitles.mapValues { it.value.keys })
            assertEquals(Language.ENGLISH.strings.motivation.size, t.motivation.size)
            assertEquals(12, (1..12).map { t.month(YearMonth(2027, it)) }.toSet().size)
        }
    }

    /** A number lost or changed in translation would be a wrong medical statement. */
    @Test fun `the figures in the phase texts are the same in every language`() {
        fun figures(text: String) = Regex("\\d+").findAll(text).map { it.value.toInt() }.filter { it > 10 }.toSet()
        val english = Language.ENGLISH.strings.phases
        for (t in listOf(French, Arabic)) {
            t.phases.forEachIndexed { i, phase -> assertEquals(figures(english[i].text), figures(phase.text), "${english[i].title}: ${phase.text}") }
        }
    }

    @Test fun `french writes figures and singulars its own way`() {
        assertEquals("2,5", French.decimal(2.46))
        assertEquals("20\u00A0% de moins", French.reduction(20.0))
        assertEquals(listOf("0 cigarette", "1 cigarette", "2 cigarettes"), listOf(0, 1, 2).map(French::cigarettes))
        assertEquals("1er janv. 2027 à 08:00", French.dateTime(at("2027-01-01T08:00:00"), TUNIS))
        assertEquals("4 sept. 2027 à 08:05", French.dateTime(at("2027-09-04T08:05:00"), TUNIS))
    }

    @Test fun `arabic nouns follow their number`() {
        assertEquals(
            listOf("سيجارة واحدة", "سيجارتان", "3 سجائر", "10 سجائر", "11 سيجارة", "100 سيجارة", "103 سجائر"),
            listOf(1, 2, 3, 10, 11, 100, 103).map(Arabic::cigarettes),
        )
        assertEquals(listOf("يومان", "3 أيام", "21 يومًا"), listOf(2, 3, 21).map { Arabic.duration(it.days) })
        assertEquals("2 س 5 د", Arabic.duration(2.hours + 5.minutes))
        assertEquals("بعد أسبوعين", Arabic.after(Arabic.phases[11].label))
    }

    @Test fun `the choice is kept`() = runTest {
        val settings = SettingsRepository(temporaryStore())
        assertEquals(Language.ofPhone(), settings.current().spoken)
        settings.setLanguage(Language.ARABIC)
        assertTrue(settings.current().strings.rightToLeft)
    }
}
