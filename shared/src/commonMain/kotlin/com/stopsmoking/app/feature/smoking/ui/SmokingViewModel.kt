package com.stopsmoking.app.feature.smoking.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopsmoking.app.core.gamification.DailyMission
import com.stopsmoking.app.core.gamification.LevelProgress
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.gamification.XpLedger
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.streak.StreakProgress
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.Moment
import com.stopsmoking.app.core.time.minuteTicks
import com.stopsmoking.app.core.time.moment
import com.stopsmoking.app.core.time.plusDays
import com.stopsmoking.app.core.time.settlingTicks
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.domain.DayStat
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStats
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import com.stopsmoking.app.feature.smoking.domain.YearDay
import com.stopsmoking.app.feature.smoking.domain.yearBoard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.YearMonth

/** Everything that exists only while a smoke-free streak is running. */
data class RunningStreak(val attempt: SmokeFreeAttempt, val progress: StreakProgress)

data class SmokingState(
    val moment: Moment,
    /** Figures of the current calendar year, for the dashboard. */
    val stats: SmokingStats,
    /** Figures of the year chosen on the analytics tab. */
    val analytics: SmokingStats,
    val years: IntRange,
    /** Null until the challenge starts. */
    val running: RunningStreak?,
    val attempts: List<SmokeFreeAttempt>,
    val level: LevelProgress,
    val missionsDone: Set<DailyMission>,
    /** Every day of the current year. */
    val board: List<YearDay>,
    /** Two weeks, today last. */
    val lastDays: List<DayStat>,
    val smokedToday: Boolean,
    val cigarettesToday: Int,
    val dailyLimit: Int?,
    val undoable: SmokingEvent?,
    /** Fewest cigarettes in a finished, fully tracked month. */
    val bestMonth: Pair<YearMonth, Int>?,
)

enum class SmokingMessage { REGISTERED, STARTED, UNDONE, UNDO_EXPIRED }

private data class Stored(
    val events: List<SmokingEvent>,
    val attempts: List<SmokeFreeAttempt>,
    val totalXp: Int,
    val dailyLimit: Int?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SmokingViewModel(
    private val repository: SmokingRepository,
    private val settings: SettingsRepository,
    xp: XpLedger,
    private val clock: AppClock,
) : ViewModel() {

    private val analyticsYear = MutableStateFlow<Int?>(null)
    private val messageChannel = Channel<SmokingMessage>(Channel.BUFFERED)
    val messages: Flow<SmokingMessage> = messageChannel.receiveAsFlow()

    // Each tick first settles badges and finished days, so they are paid while the app is open.
    private val ticks = clock.settlingTicks(viewModelScope) { repository.settle() }

    private val stored = combine(
        repository.events, repository.attempts, repository.progress,
        settings.settings.map { it.dailyLimit }.distinctUntilChanged(),
    ) { events, attempts, progress, limit -> Stored(events, attempts, progress?.totalXp ?: 0, limit) }

    private val missions = clock.minuteTicks().map { it.today }.distinctUntilChanged()
        .flatMapLatest { date ->
            xp.observeCompletedMissions(date).map { keys ->
                DailyMission.entries.filter { it.key(date) in keys }.toSet()
            }
        }

    val state: StateFlow<SmokingState?> =
        combine(ticks, stored, missions, analyticsYear) { _, data, done, year -> build(data, done, year) }
            .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun start() = launch {
        repository.start()
        messageChannel.send(SmokingMessage.STARTED)
    }

    fun register() = launch {
        repository.register()
        messageChannel.send(SmokingMessage.REGISTERED)
    }

    fun undo() = launch {
        messageChannel.send(if (repository.undoLast()) SmokingMessage.UNDONE else SmokingMessage.UNDO_EXPIRED)
    }

    fun setDailyLimit(limit: Int?) = launch { settings.setDailyLimit(limit) }

    fun complete(mission: DailyMission) = launch { repository.complete(mission) }

    fun showYear(year: Int) {
        analyticsYear.value = year
    }

    private fun build(data: Stored, done: Set<DailyMission>, year: Int?): SmokingState {
        val moment = clock.moment()
        val today = moment.today
        fun stats(y: Int) = SmokingStatsCalculator.compute(data.events, data.attempts, y, moment.now, moment.zone)
        val current = stats(today.year)
        val tracked = SmokingStatsCalculator.trackingStart(data.events, data.attempts, moment.zone)
        val firstYear = (tracked ?: today).year
        val lastDays = SmokingStatsCalculator.lastDays(14, data.events, tracked, today)
        return SmokingState(
            moment = moment,
            stats = current,
            analytics = if (year == null || year == today.year) current else stats(year),
            years = firstYear..maxOf(firstYear, today.year),
            running = data.attempts.lastOrNull { it.status == StreakStatus.ACTIVE }?.let {
                RunningStreak(it, SmokeFreeMilestones.progress(it.startDate, moment.now))
            },
            attempts = data.attempts,
            level = Levels.progress(data.totalXp),
            missionsDone = done,
            // Without a start, every day is still blank.
            board = yearBoard(today.year, tracked ?: today.plusDays(1), today, data.events.mapTo(HashSet()) { it.date }),
            lastDays = lastDays,
            smokedToday = data.events.any { it.date == today },
            cigarettesToday = lastDays.last().cigarettes,
            dailyLimit = data.dailyLimit,
            undoable = data.events.maxByOrNull { it.id }?.takeIf { moment.now - it.timestamp <= SmokingRepository.UNDO_WINDOW },
            bestMonth = (firstYear..today.year).flatMap { stats(it).months }
                .filter { it.closed && it.trackedDays == it.month.numberOfDays }
                .minByOrNull { it.cigarettes }
                ?.let { it.month to it.cigarettes },
        )
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
