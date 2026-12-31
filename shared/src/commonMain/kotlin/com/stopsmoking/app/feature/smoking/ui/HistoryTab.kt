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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.EmptyState
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.NextMilestone
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.horizonGlow
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.streak.StreakStatus
import com.stopsmoking.app.core.time.moment
import com.stopsmoking.app.feature.smoking.data.SmokeFreeAttempt
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.datetime.TimeZone

@Composable
fun HistoryTab(state: SmokingState) {
    val t = LocalStrings.current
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
            item { SectionTitle(t.previousStreaks) }
            if (ended.isEmpty()) {
                item {
                    EmptyState(
                        t.noStreaks,
                        t.noStreaksText,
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
                        t.historyStays,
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
    val t = LocalStrings.current
    val streak = running.progress
    Panel(padding = PaddingValues(0.dp)) {
        Column(Modifier.horizonGlow().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    t.runningNow,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Chip(t.active, color = MaterialTheme.signals.fresh) {
                    Spacer(Modifier.size(8.dp).background(MaterialTheme.signals.fresh, CircleShape))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Text(
                    streak.elapsed.toComponents { d, h, m, _, _ -> t.streakShort(d, h, m) },
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.signals.fresh,
                )
                MascotFigure(40.dp)
            }
            Text(
                streak.previous?.let { t.lastBadge(t.of(it).label) } ?: t.firstBadgeHint,
                style = MaterialTheme.typography.bodyMedium,
            )
            NextMilestone(streak)
            Text(
                t.startedOn(t.dateTime(running.attempt.startDate, state.moment.zone)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One finished streak on the timeline. */
@Composable
private fun AttemptRow(attempt: SmokeFreeAttempt, zone: TimeZone, isLongest: Boolean, first: Boolean, last: Boolean) {
    val t = LocalStrings.current
    val line = MaterialTheme.colorScheme.outlineVariant
    val dot = if (isLongest) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.outline
    val length = (attempt.durationMillis ?: 0).milliseconds
    // Worked out from the length, so streaks from before a badge existed show it too.
    val badge = SmokeFreeMilestones.reached(length).lastOrNull()
    val point = Recovery.reached(length)
    Panel(
        Modifier
            .drawBehind {
                val x = 6.dp.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
                val y = 32.dp.toPx()
                drawLine(line, Offset(x, if (first) y else 0f), Offset(x, if (last) y else size.height), 2.dp.toPx())
                drawCircle(dot, 5.dp.toPx(), Offset(x, y))
            }
            .padding(start = 24.dp, bottom = Space.m)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                t.duration(length),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            if (badge != null) Chip(t.of(badge).label) { MascotFigure(18.dp) }
        }
        Text(
            t.fromTo(t.dateTime(attempt.startDate, zone), attempt.endDate?.let { t.dateTime(it, zone) }.orEmpty()),
            Modifier.padding(top = Space.xs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            listOfNotNull(
                t.longestSoFar.takeIf { isLongest },
                point?.let { t.timelinePoint(t.of(it)) } ?: t.beforeFirstPoint,
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (isLongest) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
