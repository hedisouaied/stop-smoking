package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.EmptyState
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.NextMilestone
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.horizonGlow
import com.stopsmoking.app.core.design.padded
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.moment
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.datetime.TimeZone

@Composable
fun HistoryTab(state: SmokingState) {
    val ended = remember(state.attempts) {
        state.attempts.filter { it.status != StreakStatus.ACTIVE }.asReversed()
    }
    val longest = remember(state.attempts) { state.attempts.maxOfOrNull { it.durationMillis ?: 0 } ?: 0 }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(Space.edge, Space.l, Space.edge, Space.xxl),
        ) {
            state.running?.let { running -> item { RunningPanel(state, running) } }
            item { SectionTitle("Previous streaks") }
            if (ended.isEmpty()) {
                item {
                    EmptyState(
                        "No finished streaks",
                        "When a cigarette ends a streak, its start, end, length and best badge are kept here for good.",
                    )
                }
            }
            itemsIndexed(ended, key = { _, it -> it.id }) { i, attempt ->
                AttemptRow(
                    attempt,
                    state.moment.zone,
                    isLongest = attempt.durationMillis == longest && longest > (state.running?.progress?.elapsed?.inWholeMilliseconds ?: 0),
                    first = i == 0,
                    last = i == ended.lastIndex,
                )
            }
            if (ended.isNotEmpty()) {
                item {
                    Text(
                        "Your streak history and XP always stay.",
                        Modifier.fillMaxWidth().padding(top = Space.m),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun RunningPanel(state: SmokingState, running: RunningStreak) {
    val streak = running.progress
    Panel(padding = PaddingValues(0.dp)) {
        Column(Modifier.horizonGlow().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Running now",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Chip("Active", color = MaterialTheme.signals.fresh) {
                    Spacer(Modifier.size(8.dp).background(MaterialTheme.signals.fresh, CircleShape))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Text(
                    streak.elapsed.toComponents { d, h, m, _, _ -> "${d}d ${h.padded()}h ${m.padded()}m" },
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.signals.fresh,
                )
                MascotFigure(40.dp)
            }
            Text(
                streak.previous?.let { "Last badge: ${it.label}" } ?: "The first badge comes after 1 hour",
                style = MaterialTheme.typography.bodyMedium,
            )
            NextMilestone(streak)
            Text(
                "Started ${Format.dateTime(running.attempt.startDate, state.moment.zone)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One finished streak on the timeline. */
@Composable
private fun AttemptRow(attempt: SmokeFreeAttempt, zone: TimeZone, isLongest: Boolean, first: Boolean, last: Boolean) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val dot = if (isLongest) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.outline
    val length = (attempt.durationMillis ?: 0).milliseconds
    // Worked out from the length, so streaks from before a badge existed show it too.
    val badge = SmokeFreeMilestones.reached(length).lastOrNull()
    val point = Recovery.reached(length)
    Panel(
        Modifier
            .drawBehind {
                val x = 6.dp.toPx()
                val y = 32.dp.toPx()
                drawLine(line, Offset(x, if (first) y else 0f), Offset(x, if (last) y else size.height), 2.dp.toPx())
                drawCircle(dot, 5.dp.toPx(), Offset(x, y))
            }
            .padding(start = 24.dp, bottom = Space.m)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Format.duration(length),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            if (badge != null) Chip(badge.label) { MascotFigure(18.dp) }
        }
        Text(
            "${Format.dateTime(attempt.startDate, zone)} to " + attempt.endDate?.let { Format.dateTime(it, zone) }.orEmpty(),
            Modifier.padding(top = Space.xs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            listOfNotNull(
                "Longest streak so far".takeIf { isLongest },
                point?.let { "Timeline: ${it.label}, ${it.title.lowercase()}" } ?: "Ended before the first point of the timeline",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (isLongest) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
