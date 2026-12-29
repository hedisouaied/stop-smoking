package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stopsmoking.app.appContainer
import com.stopsmoking.app.core.gamification.LevelProgress
import com.stopsmoking.app.core.gamification.Levels
import com.stopsmoking.app.core.settings.SettingsRepository
import com.stopsmoking.app.core.streak.StreakProgress
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.AppClock
import com.stopsmoking.app.core.time.Moment
import com.stopsmoking.app.core.time.settlingTicks
import com.stopsmoking.app.core.time.moment
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingEvent
import com.stopsmoking.app.feature.smoking.data.SmokingRepository
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.domain.MoneySaved
import com.stopsmoking.app.feature.smoking.domain.PastRecovery
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.RecoveryState
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import com.stopsmoking.app.feature.smoking.domain.SmokingStats
import com.stopsmoking.app.feature.smoking.domain.SmokingStatsCalculator
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything that exists only while a smoke-free streak is running. */
data class RunningStreak(val attempt: SmokeFreeAttempt, val progress: StreakProgress, val recovery: RecoveryState)

data class SmokingState(
    val moment: Moment,
    val stats: SmokingStats,
    /** Null until the challenge starts. */
    val running: RunningStreak?,
    val past: List<PastRecovery>,
    val lastCategory: SmokingCategory?,
    val undoable: SmokingEvent?,
    val spending: List<SmokingSpending>,
    val currency: String,
    /** Estimate for the running streak; null when no spending was entered. */
    val saved: Long?,
    val level: LevelProgress,
)

enum class SmokingMessage { REGISTERED, STARTED, UNDONE, UNDO_EXPIRED }

@Composable
fun smokingViewModel(): SmokingViewModel {
    val container = LocalContext.current.appContainer
    return viewModel { SmokingViewModel(container.smoking, container.settings, container.clock) }
}

class SmokingViewModel(
    private val repository: SmokingRepository,
    private val settings: SettingsRepository,
    private val clock: AppClock,
) : ViewModel() {
    private val messageChannel = Channel<SmokingMessage>(Channel.BUFFERED)
    val messages: Flow<SmokingMessage> = messageChannel.receiveAsFlow()

    val state: StateFlow<SmokingState?> = combine(
        clock.settlingTicks(viewModelScope) { repository.settle() },
        repository.events, repository.attempts, repository.spending,
        combine(settings.settings.map { it.currency }.distinctUntilChanged(), repository.progress, ::Pair),
    ) { _, events, attempts, spending, (currency, progress) ->
        build(events, attempts, spending, currency, progress?.totalXp ?: 0)
    }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun start() = launch {
        repository.start()
        messageChannel.send(SmokingMessage.STARTED)
    }

    fun register(category: SmokingCategory) = launch {
        repository.register(category)
        messageChannel.send(SmokingMessage.REGISTERED)
    }

    fun undo() = launch {
        messageChannel.send(if (repository.undoLast()) SmokingMessage.UNDONE else SmokingMessage.UNDO_EXPIRED)
    }

    fun setSpending(spending: List<SmokingSpending>, currency: String) = launch {
        settings.setCurrency(currency)
        repository.setSpending(spending)
    }

    private fun build(
        events: List<SmokingEvent>,
        attempts: List<SmokeFreeAttempt>,
        spending: List<SmokingSpending>,
        currency: String,
        totalXp: Int,
    ): SmokingState {
        val moment = clock.moment()
        val running = attempts.lastOrNull { it.status == StreakStatus.ACTIVE }?.let {
            RunningStreak(
                it,
                SmokeFreeMilestones.progress(it.startDate, moment.now),
                Recovery.state(it.startDate, moment.now, moment.zone),
            )
        }
        val last = events.maxByOrNull { it.id }
        return SmokingState(
            moment = moment,
            stats = SmokingStatsCalculator.compute(events, attempts, moment.today.year, moment.now, moment.zone),
            running = running,
            past = Recovery.previous(attempts, events, moment.zone),
            lastCategory = last?.category,
            undoable = last?.takeIf { Duration.between(it.timestamp, moment.now) <= SmokingRepository.UNDO_WINDOW },
            spending = spending,
            currency = currency,
            saved = running?.let { MoneySaved.estimate(spending, it.progress.elapsed) },
            level = Levels.progress(totalXp),
        )
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
