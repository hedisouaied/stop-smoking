package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.NextMilestone
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.PlusOneButton
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.StreakNumber
import com.stopsmoking.app.core.design.Tile
import com.stopsmoking.app.core.design.TileGrid
import com.stopsmoking.app.core.design.UndoRow
import com.stopsmoking.app.core.design.horizonGlow
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.gamification.DailyMission
import com.stopsmoking.app.core.time.lengthOfYear
import com.stopsmoking.app.core.time.moment
import com.stopsmoking.app.feature.smoking.domain.Journey
import com.stopsmoking.app.feature.smoking.domain.Motivation
import kotlin.time.Duration

@Composable
fun DashboardTab(
    state: SmokingState,
    onStart: () -> Unit,
    onRegister: () -> Unit,
    onUndo: () -> Unit,
    onMission: (DailyMission) -> Unit,
    onBreathe: () -> Unit,
    onEditLimit: () -> Unit,
) {
    Page {
        Hero(state, onStart, onRegister, onUndo)
        Spacer(Modifier.height(Space.l))
        JourneyPanel(state)
        Missions(state, onMission, onBreathe)
        YearSection(state)
        Figures(state, onEditLimit)
    }
}

@Composable
private fun Hero(state: SmokingState, onStart: () -> Unit, onRegister: () -> Unit, onUndo: () -> Unit) {
    Box(Modifier.padding(top = Space.m)) {
        Panel(padding = PaddingValues(0.dp)) {
            Column(
                Modifier
                    .horizonGlow()
                    .padding(horizontal = Space.l)
                    .padding(top = Space.xxl, bottom = Space.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.running == null) {
                    Text(Motivation.TAGLINE, Modifier.padding(top = Space.xl), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        "Start when you put it out. From that moment every smoke-free hour counts.",
                        Modifier.padding(vertical = Space.l),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onStart,
                        Modifier.fillMaxWidth().padding(bottom = Space.m).heightIn(min = 56.dp),
                    ) { Text("Start smoke-free now", style = MaterialTheme.typography.titleMedium) }
                } else {
                    StreakNumber(state.running.progress)
                    NextMilestone(state.running.progress, Modifier.padding(top = Space.xl))
                    Text(
                        Motivation.lineFor(state.moment.today, state.smokedToday),
                        Modifier.padding(vertical = Space.l),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
                PlusOneButton("+1 I smoked a cigarette", "You can undo it for 1 hour", onRegister)
                UndoRow(
                    state.undoable?.let { "Last cigarette registered at ${Format.clock(it.timestamp, state.moment.zone)}" },
                    onUndo,
                )
            }
        }
        MascotFigure(
            92.dp,
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-6).dp, y = (-18).dp),
        )
    }
}

/** The current point of the timeline and the next two; all thirty are in the timeline of the Badges tab. */
@Composable
private fun JourneyPanel(state: SmokingState) {
    val journey = Journey(state.running?.progress?.elapsed ?: Duration.ZERO)
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Icon(Icons.AutoMirrored.Rounded.TrendingUp, null, Modifier.size(20.dp), tint = MaterialTheme.signals.fresh)
            Text(
                "YOUR JOURNEY",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.padding(top = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            journey.ahead.forEachIndexed { i, (index, point) ->
                val status = when {
                    journey.isReached(point) -> "Done"
                    i == 0 -> "Now"
                    else -> "Ahead"
                }
                Column(
                    Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) { stateDescription = status },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PhaseArt(index, Modifier.fillMaxWidth().widthIn(max = 120.dp).aspectRatio(1f).alpha(if (i == 0) 1f else 0.6f))
                    ProgressTrack(journey.fraction(point), Modifier.padding(vertical = Space.s))
                    Text(
                        point.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (i == 0) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        point.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(
            "General times after the last cigarette, not a check-up of your own lungs.",
            Modifier.padding(top = Space.m),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Missions(state: SmokingState, onMission: (DailyMission) -> Unit, onBreathe: () -> Unit) {
    SectionTitle("Today's missions") {
        Text(
            "+${DailyMission.entries.sumOf { it.xp }} XP in total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.signals.fresh,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        MissionRow(
            "Commit to today",
            "Decide it once, then keep it",
            DailyMission.COMMITMENT,
            DailyMission.COMMITMENT in state.missionsDone,
        ) { onMission(DailyMission.COMMITMENT) }
        MissionRow(
            "1-minute breathing pause",
            "For when a craving shows up",
            DailyMission.BREATHING,
            DailyMission.BREATHING in state.missionsDone,
            onBreathe,
        )
        // Paid by itself after midnight, so there is nothing to tap.
        MissionRow(
            "Smoke-free day",
            if (state.smokedToday) "Available again tomorrow" else "Counts by itself at midnight",
            DailyMission.SMOKE_FREE_DAY,
            done = false,
            onClick = null,
        )
    }
}

@Composable
private fun MissionRow(title: String, detail: String, mission: DailyMission, done: Boolean, onClick: (() -> Unit)?) {
    Panel(
        Modifier.semantics(mergeDescendants = true) { stateDescription = if (done) "Done" else "Open" },
        onClick = onClick.takeUnless { done },
        padding = PaddingValues(horizontal = Space.l, vertical = Space.m),
    ) {
        Row(
            Modifier.heightIn(min = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            val fresh = MaterialTheme.signals.fresh
            val shape = MaterialTheme.shapes.extraSmall
            Box(
                Modifier
                    .size(22.dp)
                    .then(
                        when {
                            done -> Modifier.background(fresh, shape)
                            onClick == null -> Modifier
                            else -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, shape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    done -> Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.background)
                    onClick == null -> Icon(Icons.Outlined.Bedtime, null, tint = MaterialTheme.colorScheme.outline)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (done) "Done for today" else detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Chip(if (done) "${mission.xp} XP earned" else "+${mission.xp} XP")
        }
    }
}

/** The whole year at a glance. */
@Composable
private fun YearSection(state: SmokingState) {
    val today = state.moment.today
    SectionTitle("${today.year} so far") {
        Text(
            "Day ${today.dayOfYear} of ${today.lengthOfYear()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Panel {
        CappedFontScale(1f) { YearBoard(today.year, state.board, today, Modifier.padding(bottom = Space.m)) }
        YearBoardLegend()
    }
}

/** The four figures to know every day; the Analytics tab has all of them. */
@Composable
private fun Figures(state: SmokingState, onEditLimit: () -> Unit) {
    val s = state.stats
    val limit = state.dailyLimit
    val today = state.cigarettesToday
    SectionTitle("At a glance")
    TileGrid(
        listOf(
            Tile("Longest streak", Format.duration(s.longestStreak), "All time"),
            Tile(
                "Smoke-free days",
                "${s.smokeFreeDays}",
                "Of ${Format.plural(s.trackedDays, "tracked day")}, today included",
            ),
            Tile(
                "Cigarettes per day",
                Format.decimal(s.averagePerDay),
                "Average in ${s.year}",
                MaterialTheme.colorScheme.secondary,
            ),
            Tile(
                "Today",
                if (limit == null) "$today" else "$today of $limit",
                when {
                    limit == null -> "No daily limit set yet"
                    today > limit -> "Over your daily limit"
                    today == limit -> "At your daily limit"
                    else -> "${limit - today} left before the limit"
                },
                if (limit != null && today > limit) MaterialTheme.signals.reset else MaterialTheme.colorScheme.secondary,
            ),
        ),
    )
    TextButton(onEditLimit, Modifier.fillMaxWidth()) {
        Text(if (limit == null) "Set a daily limit" else "Change the daily limit")
    }
}
