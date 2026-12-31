package com.stopsmoking.app.core.i18n

import com.stopsmoking.app.core.backup.BackupProblem
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.PartOfDay
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.RecoveryPoint
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toLocalDateTime

/** The name people see, the same in every language. The launcher names are in strings.xml and iosApp/project.yml. */
const val APP_NAME = "ExSmoker"

/** Shown where there is no figure yet. */
const val NONE = "–"

/** [unit] is written on the medal, below its number. */
class BadgeText(val label: String, val title: String, val unit: String)

class PhaseText(val label: String, val title: String, val text: String)

fun Int.padded(): String = toString().padStart(2, '0')

/** "21:15", the same in every language. */
fun clock(value: Instant, zone: TimeZone): String = value.toLocalDateTime(zone).run { "${hour.padded()}:${minute.padded()}" }

/**
 * Every text of the interface, and how dates and figures are written. Each language is one subclass, so a
 * text that is missing in one of them does not compile.
 */
abstract class Strings {
    open val rightToLeft: Boolean = false

    /** Small letters of some scripts need more room to be as readable as Latin capitals. */
    open val medalScale: Float = 1f

    // Dates and figures

    protected abstract val months: List<String>
    protected abstract val shortMonths: List<String>
    protected open val decimalMark: Char = '.'

    fun month(value: YearMonth): String = months[value.month.ordinal]
    fun monthYear(value: YearMonth): String = "${month(value)} ${value.year}"

    /** Narrow label for charts. */
    open fun monthInitial(value: YearMonth): String = month(value).take(1)

    protected open fun day(value: Int): String = "$value"

    /** "3 Jan 2027" */
    fun shortDate(value: LocalDate): String = "${day(value.day)} ${shortMonths[value.month.ordinal]} ${value.year}"

    /** "3 Jan 2027, 21:15" */
    open fun dateTime(value: Instant, zone: TimeZone): String = "${shortDate(value.toLocalDateTime(zone).date)}, ${clock(value, zone)}"

    open fun percent(value: Int): String = "$value%"
    fun percent(value: Double?): String = value?.let { percent(it.roundToInt()) } ?: NONE

    /** At most one decimal: "2", "2.5". Values are never negative. */
    fun decimal(value: Double?): String {
        val tenths = ((value ?: return NONE) * 10).roundToLong()
        return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}$decimalMark${tenths % 10}"
    }

    /** Two largest units: "12 d 4 h", "4 h 10 min", "3 min". */
    fun duration(value: Duration?): String = value?.toComponents { days, hours, minutes, _, _ ->
        when {
            days > 0 && hours > 0 -> daysHours(days, hours)
            days > 0 -> onlyDays(days)
            hours > 0 && minutes > 0 -> hoursMinutes(hours, minutes)
            hours > 0 -> onlyHours(hours)
            else -> onlyMinutes(minutes)
        }
    } ?: NONE

    protected abstract fun daysHours(days: Long, hours: Int): String
    protected abstract fun onlyDays(days: Long): String
    protected abstract fun hoursMinutes(hours: Int, minutes: Int): String
    protected abstract fun onlyHours(hours: Int): String
    protected abstract fun onlyMinutes(minutes: Int): String

    fun reduction(value: Double?): String = when {
        value == null -> NONE
        value.roundToInt() == 0 -> noChange
        value > 0 -> fewer(percent(value))
        else -> more(percent(abs(value)))
    }

    /** The same figure as a sentence about this month. */
    fun reductionThisMonth(value: Double): String = when {
        value.roundToInt() == 0 -> sameAsLastMonth
        value > 0 -> fewerThanLastMonth(percent(value))
        else -> moreThanLastMonth(percent(abs(value)))
    }

    protected abstract val noChange: String
    protected abstract fun fewer(percent: String): String
    protected abstract fun more(percent: String): String
    protected abstract val sameAsLastMonth: String
    protected abstract fun fewerThanLastMonth(percent: String): String
    protected abstract fun moreThanLastMonth(percent: String): String

    abstract fun cigarettes(count: Int): String
    abstract val notTracked: String
    abstract val notStarted: String

    // Badges, phases and notifications

    /** By [Milestone.key]. */
    abstract val badges: Map<String, BadgeText>

    /** In the order of [Recovery.points]. */
    abstract val phases: List<PhaseText>

    fun of(milestone: Milestone): BadgeText = badges.getValue(milestone.key)
    fun of(point: RecoveryPoint): PhaseText = phases[Recovery.points.indexOf(point)]

    /** Where the title of a phase is about something else, what its text says about this organ. By days. */
    abstract val organTitles: Map<Organ, Map<Int, String>>

    fun title(point: RecoveryPoint, organ: Organ): String =
        organTitles[organ]?.get(point.after.inWholeDays.toInt()) ?: of(point).title

    abstract val recoveryNote: String
    abstract val recoverySources: String

    /** "Source: WHO, NHS" */
    abstract fun source(names: String): String

    abstract val notificationChannel: String
    abstract fun badgeNotificationTitle(title: String): String
    abstract fun badgeNotificationText(label: String, xp: Int): String
    abstract fun phaseNotificationTitle(title: String): String
    abstract fun phaseNotificationText(label: String, text: String): String

    // General

    abstract val loading: String
    abstract val back: String
    abstract val cancel: String
    abstract val undo: String
    abstract val done: String
    abstract val now: String

    // Main screen

    abstract val dashboard: String
    abstract val badgesTab: String
    abstract val history: String
    abstract val historyTitle: String
    abstract val analytics: String
    abstract val settings: String
    abstract val showBadges: String
    abstract val chooseYear: String
    abstract val registered: String
    abstract val started: String
    abstract val undone: String
    abstract val undoExpired: String

    // XP and levels

    abstract fun xp(amount: Int): String
    abstract fun plusXp(amount: Int): String
    abstract fun xpEarned(amount: Int): String
    abstract fun xpInTotal(amount: Int): String
    abstract fun xpWhenComplete(amount: Int): String
    abstract fun xpToGo(amount: Int): String
    abstract fun level(level: Int): String
    abstract fun levelAndXp(level: Int, xp: Int): String

    // Streak

    /** The words under the large number, which counts hours on the first day and days after it. */
    abstract fun streakUnits(days: Long, hours: Int, minutes: Int): String
    abstract fun streakSpoken(days: Long, hours: Int, minutes: Int): String
    abstract fun streakShort(days: Long, hours: Int, minutes: Int): String
    abstract fun nextBadge(label: String, xp: Int): String
    abstract val everyBadge: String

    // Dashboard

    abstract val tagline: String

    /** Answers a cigarette smoked today, whatever the day's line would have been. */
    abstract val afterCigarette: String

    /** One a day; the same number of lines in every language. */
    abstract val motivation: List<String>

    abstract val startHint: String
    abstract val start: String
    abstract val plusOne: String
    abstract val plusOneNote: String
    abstract fun lastCigarette(time: String): String
    abstract val undoRegistration: String
    abstract val body: String
    abstract fun phaseOf(reached: Int, total: Int): String
    abstract fun of(organ: Organ): String
    abstract val nextPhase: String
    abstract fun timeLeft(duration: String): String
    abstract val bodyNote: String
    abstract val missions: String
    abstract val commit: String
    abstract val commitNote: String
    abstract val breathing: String
    abstract val breathingNote: String
    abstract val smokeFreeDay: String
    abstract val smokeFreeDayNote: String
    abstract val tomorrowAgain: String
    abstract val doneToday: String
    abstract val open: String
    abstract fun yearSoFar(year: Int): String
    abstract fun dayOfYear(day: Int, days: Int): String
    abstract fun yearSpoken(year: Int, free: Int, smoked: Int): String
    abstract val smokeFree: String
    abstract val smoked: String
    abstract val atAGlance: String
    abstract val longestStreak: String
    abstract val allTime: String
    abstract val smokeFreeDays: String
    abstract fun ofTrackedDaysToday(days: Int): String
    abstract val perDay: String
    abstract fun averageIn(year: Int): String
    abstract val today: String
    abstract fun ofTotal(part: Int, total: Int): String
    abstract val noLimitYet: String
    abstract val overLimit: String
    abstract val atLimit: String
    abstract fun leftBeforeLimit(count: Int): String
    abstract val setLimit: String
    abstract val changeLimit: String

    // Daily limit

    abstract val limitTitle: String
    abstract val limitText: String
    abstract val oneFewer: String
    abstract val oneMore: String
    abstract val saveLimit: String
    abstract val removeLimit: String

    // Badges and timeline

    abstract val timeline: String
    abstract val smokeFreeBadges: String
    abstract fun badgesLit(lit: Int, all: Int): String
    abstract val badgesNote: String
    abstract val records: String
    abstract val bestMonth: String
    abstract val bestMonthNeeds: String
    abstract val highestLevel: String
    abstract fun badgeEarnedSpoken(date: String): String
    abstract fun badgeLockedSpoken(xp: Int): String
    abstract val importantNote: String
    abstract fun after(label: String): String
    abstract fun reachedOn(date: String): String

    // History

    abstract val previousStreaks: String
    abstract val noStreaks: String
    abstract val noStreaksText: String
    abstract val historyStays: String
    abstract val runningNow: String
    abstract val active: String
    abstract fun lastBadge(label: String): String
    abstract val firstBadgeHint: String
    abstract fun startedOn(date: String): String
    abstract fun fromTo(from: String, to: String): String
    abstract val longestSoFar: String
    abstract fun timelinePoint(phase: PhaseText): String
    abstract val beforeFirstPoint: String

    // Analytics

    abstract val last14Days: String
    abstract fun withinLimit(good: Int, days: Int): String
    abstract fun limit(max: Int): String
    abstract val noLimitSet: String
    abstract val showChart: String
    abstract val showTable: String
    abstract val perMonth: String
    abstract fun cigarettesIn(year: Int): String
    abstract fun inTrackedDays(days: Int): String
    abstract val timeBetween: String
    abstract val timeBetweenNeeds: String
    abstract val averageGap: String
    abstract fun freeOfTracked(free: Int, days: Int): String
    abstract val monthByMonth: String
    abstract val monthByMonthNeeds: String
    abstract val sameDays: String
    abstract val showLastThree: String
    abstract fun showAllMonths(count: Int): String
    abstract fun streaksIn(year: Int): String
    abstract val averageStreak: String
    abstract val averageStreakNeeds: String
    abstract fun streaksEndedIn(year: Int): String
    abstract val dayStreaks: String
    abstract val dayStreaksNote: String
    abstract val shorterStreaks: String
    abstract val shorterStreaksNote: String
    abstract val whenYouSmoke: String
    abstract fun of(part: PartOfDay): String
    abstract fun hours(from: String, to: String): String
    abstract val perYear: String
    abstract val analyticsNote: String

    // Breathing

    abstract val stop: String
    abstract val breatheIn: String
    abstract val breatheOut: String
    abstract val breatheInHint: String
    abstract val breatheOutHint: String
    abstract val breatheDone: String
    abstract val breatheDoneHint: String
    abstract val backToDashboard: String
    open fun timer(elapsed: Int, total: Int): String = "${elapsed / 60}:${(elapsed % 60).padded()} / ${total / 60}:${(total % 60).padded()}"

    // Settings

    abstract val privacy: String
    abstract val pin: String
    abstract val pinNote: String
    abstract val biometric: String
    abstract val biometricWithPin: String
    abstract val biometricWithoutPin: String
    abstract val biometricTurnOn: String
    abstract val notifications: String
    abstract val notificationsNote: String
    abstract val notificationsBlocked: String
    abstract val notificationsBlockedMessage: String
    abstract val openSettings: String
    abstract val language: String
    abstract val appearance: String
    abstract fun of(theme: ThemePreference): String
    abstract val yourData: String
    abstract val export: String
    abstract val exportNote: String
    abstract val restore: String
    abstract val restoreNote: String
    abstract val clear: String
    abstract val clearNote: String
    abstract val privacyNote: String
    abstract val exportTitle: String
    abstract val exportText: String
    abstract val exportConfirm: String
    abstract val restoreTitle: String
    abstract val restoreText: String
    abstract val restoreConfirm: String
    abstract val clearTitle: String
    abstract val clearText: String
    abstract val clearConfirm: String
    abstract val removePinTitle: String
    abstract val removePinKeepsBiometric: String
    abstract val removePinOpen: String
    abstract val removePinConfirm: String
    abstract val password: String
    abstract fun passwordHint(characters: Int): String
    abstract val passwordRepeat: String
    abstract val passwordDifferent: String
    abstract val exportInterrupted: String
    abstract val exportSaved: String
    abstract val exportFailed: String
    abstract val restored: String
    abstract val restoreUnreadable: String

    /** Always says that nothing was changed. */
    abstract fun of(problem: BackupProblem): String
    abstract val cleared: String

    // Lock

    abstract val unlockTitle: String
    abstract val locked: String
    abstract val unlock: String
    abstract val enterPin: String
    abstract fun wrongPin(attemptsLeft: Int): String
    abstract fun pinBlocked(wait: String): String
    abstract val pinNoRecovery: String
    abstract fun choosePin(digits: Int): String
    abstract val repeatPin: String
    abstract val pinsDifferent: String
    abstract fun digitsEntered(entered: Int, all: Int): String
    abstract val checking: String
    abstract val delete: String
    abstract val usePin: String
    abstract val useFingerprint: String
    abstract val addFingerprint: String

    /** [name] is Face ID or Touch ID. */
    abstract fun useBiometric(name: String): String
    abstract fun turnOnBiometric(name: String): String
}
