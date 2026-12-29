package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.BadgeGrid
import com.stopsmoking.app.core.design.BadgeItem
import com.stopsmoking.app.core.design.BarRow
import com.stopsmoking.app.core.design.BloomBadge
import com.stopsmoking.app.core.design.EmptyState
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.ListPanel
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.PlusOneButton
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.StatRow
import com.stopsmoking.app.core.design.StreakHero
import com.stopsmoking.app.core.design.UndoRow
import com.stopsmoking.app.core.design.format
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.domain.MoneySaved
import com.stopsmoking.app.feature.smoking.domain.PastRecovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SmokingDashboardTab(
    state: SmokingState,
    onRegister: () -> Unit,
    onUndo: () -> Unit,
    onStart: () -> Unit,
    onRecovery: () -> Unit,
    onSpending: () -> Unit,
) {
    val running = state.running
    Page {
        if (running == null) {
            Text("Your body deserves better.", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Start when you put it out. From that moment every smoke-free hour counts, and nothing before it is assumed.",
                Modifier.padding(top = Space.s, bottom = Space.l),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onStart,
                Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large,
            ) { Text("Start smoke-free now", style = MaterialTheme.typography.titleMedium) }
            OutlinedButton(
                onRegister,
                Modifier
                    .fillMaxWidth()
                    .padding(top = Space.s)
                    .height(56.dp),
                shape = MaterialTheme.shapes.large,
            ) { Text("+1  I just smoked", style = MaterialTheme.typography.titleMedium) }
        } else {
            StreakHero("Smoke-free", running.progress)
            Spacer(Modifier.height(Space.xl))
            PlusOneButton("Register smoking", onRegister)
        }
        UndoRow(
            state.undoable?.let {
                "${it.category.label} registered at ${it.timestamp.format(state.moment.zone, Format.clock)}"
            },
            onUndo,
        )

        if (running != null) {
            RecoveryTeaser(state, running, onRecovery)
            SectionTitle("Money saved")
            Money(state, running.progress.elapsed, onSpending)
        }

        SectionTitle("${state.stats.year} so far")
        Panel {
            Text(
                Format.plural(state.stats.totalEvents, "smoking event"),
                Modifier.padding(bottom = Space.s),
                style = MaterialTheme.typography.headlineSmall,
            )
            val most = state.stats.perCategory.values.max().coerceAtLeast(1)
            SmokingCategory.entries.forEach {
                val count = state.stats.perCategory.getValue(it)
                BarRow(categoryPlural(it), count.toFloat() / most, "$count", MaterialTheme.signals.chartFresh)
            }
        }
        Spacer(Modifier.height(Space.m))
        Kpis(state)

        SectionTitle("Level ${state.level.level}")
        ProgressTrack(state.level.fraction)
        Text(
            "${state.level.totalXp} XP in total, ${state.level.remaining} XP to level ${state.level.level + 1}. XP is never taken away.",
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun categoryPlural(category: SmokingCategory) = when (category) {
    SmokingCategory.CIGARETTE -> "Cigarettes"
    SmokingCategory.CHICHA -> "Chicha sessions"
    SmokingCategory.VAPE -> "Vape events"
}

@Composable
private fun RecoveryTeaser(state: SmokingState, running: RunningStreak, onOpen: () -> Unit) {
    val tobacco = state.lastCategory?.combustible != false
    SectionTitle("Your body is recovering")
    Panel(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            if (tobacco) LungArt(running.recovery.stage, Modifier.width(92.dp))
            Column(Modifier.weight(1f)) {
                if (tobacco) {
                    Text(running.recovery.current?.title ?: "The first minutes", style = MaterialTheme.typography.titleMedium)
                    Text(
                        running.recovery.next?.let { "Next: ${it.title.lowercase()}, in ${Format.duration(running.recovery.remaining)}" }
                            ?: "Every point of the timeline passed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("Nicotine exposure has stopped", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "What is known about stopping vaping, and what is not",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Money(state: SmokingState, elapsed: Duration, onEdit: () -> Unit) {
    val saved = state.saved
    if (saved == null) {
        Panel {
            Text(
                "Enter what you used to spend and the app estimates what you keep. It never guesses prices or amounts for you.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onEdit, Modifier.align(Alignment.End)) { Text("Enter my spending") }
        }
        return
    }
    Panel {
        Text("About ${Format.roundMoney(saved, state.currency)}", style = MaterialTheme.typography.displaySmall)
        Text(
            "Estimate since this streak began, from the amounts you entered.",
            Modifier.padding(bottom = Space.s),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.spending.sortedBy { it.category }.forEachIndexed { i, it ->
            StatRow(
                categoryPlural(it.category).substringBefore(' '),
                Format.roundMoney(MoneySaved.of(it, elapsed), state.currency),
                note = "You entered ${Format.money(it.amountMillis, state.currency)} per ${it.period.label}",
                divider = i < state.spending.lastIndex,
            )
        }
        TextButton(onEdit, Modifier.align(Alignment.End)) { Text("Change amounts") }
    }
}

@Composable
private fun Kpis(state: SmokingState) {
    val s = state.stats
    ListPanel {
        StatRow("Longest streak", Format.duration(s.longestStreak.takeIf { s.trackedDays > 0 }), note = "All time")
        StatRow(
            "Smoke-free days",
            if (s.trackedDays == 0) Format.NONE else "${s.smokeFreeDays}",
            note = if (s.trackedDays == 0) "Counts from the day you start"
            else "Of ${Format.plural(s.trackedDays, "tracked day")}, today included",
        )
        StatRow(
            "Average time between events",
            Format.duration(s.averageInterval),
            note = if (s.averageInterval == null) "Appears after two events" else null,
        )
        StatRow("Successful streaks", "${s.successfulStreaks}", note = "Lasted at least one day, the running one included")
        StatRow("Interrupted streaks", "${s.interruptedStreaks}", note = "Every streak ended by an event")
        StatRow("Badges lit now", "${s.milestonesNow} of ${SmokeFreeMilestones.all.size}", divider = false)
    }
}

@Composable
fun SmokingBadgesTab(state: SmokingState) {
    val start = state.running?.attempt?.startDate
    val lit = state.stats.milestonesNow
    Page {
        Text("$lit of ${SmokeFreeMilestones.all.size} badges lit", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Badges belong to the running streak. An event puts them out; your XP, longest streak and history stay.",
            Modifier.padding(top = Space.xs, bottom = Space.xl),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BadgeGrid(
            SmokeFreeMilestones.all.mapIndexed { i, m ->
                val on = start?.plus(m.days.days)?.format(state.moment.zone, Format.shortDate)
                BadgeItem("${m.days}", m.title, if (i < lit) on.orEmpty() else "${m.xp} XP", earned = i < lit)
            },
        )
        val best = state.past.map { it.attempt.milestoneReached }.filter { it > 0 }.groupingBy { it }.eachCount().entries.sortedBy { it.key }
        if (best.isNotEmpty()) {
            SectionTitle("Reached in earlier streaks", Modifier.padding(top = 0.dp))
            ListPanel {
                best.forEachIndexed { i, (days, times) ->
                    StatRow(Format.plural(days, "day"), Format.plural(times, "time"), divider = i < best.size - 1)
                }
            }
        }
    }
}

@Composable
fun SmokingHistoryTab(state: SmokingState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.edge, Space.l, Space.edge, Space.xxl),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        state.running?.let { running ->
            item {
                Panel {
                    Text("Running now", style = MaterialTheme.typography.titleSmall)
                    Text(
                        Format.duration(running.progress.elapsed),
                        Modifier.padding(vertical = Space.xs),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        "Started ${running.attempt.startDate.format(state.moment.zone, Format.dateTime)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { Text("Previous streaks", Modifier.padding(top = Space.xl), style = MaterialTheme.typography.titleLarge) }
        if (state.past.isEmpty()) {
            item {
                EmptyState(
                    "No finished streaks",
                    "When a streak ends, its length, its best milestone and what ended it are kept here for good.",
                )
            }
        }
        items(state.past, key = { it.attempt.id }) { AttemptPanel(it, state) }
    }
}

@Composable
private fun AttemptPanel(past: PastRecovery, state: SmokingState) {
    val attempt = past.attempt
    val zone = state.moment.zone
    val length = attempt.durationMillis ?: 0
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Panel(Modifier.semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            BloomBadge("${attempt.milestoneReached}", attempt.milestoneReached > 0, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(Format.duration(length.milliseconds), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (attempt.milestoneReached > 0) "Reached the ${attempt.milestoneReached}-day milestone"
                    else "Ended before the first milestone",
                    style = MaterialTheme.typography.bodyMedium,
                    color = quiet,
                )
            }
        }
        ProgressTrack(
            length.toFloat() / state.stats.longestStreak.inWholeMilliseconds.coerceAtLeast(1),
            Modifier.padding(vertical = Space.m),
            color = MaterialTheme.signals.chartFresh,
            height = 4.dp,
        )
        Text(
            "${attempt.startDate.format(zone, Format.dateTime)} to " +
                attempt.endDate?.format(zone, Format.dateTime).orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = quiet,
        )
        Text(
            listOfNotNull(
                past.endedBy?.let { "Ended by a ${it.eventName}" },
                past.reached?.let { "recovery timeline: passed ${it.label}" },
            ).joinToString("; "),
            style = MaterialTheme.typography.bodySmall,
            color = quiet,
        )
    }
}
