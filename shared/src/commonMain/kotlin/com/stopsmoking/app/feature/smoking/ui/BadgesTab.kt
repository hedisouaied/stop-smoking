package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.MilestoneArt
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.Tile
import com.stopsmoking.app.core.design.TileGrid
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.gamification.LevelProgress
import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones

/** Two views in one tab: the badges, and the timeline of what changes in the body. */
@Composable
fun BadgesTab(state: SmokingState) {
    var timeline by rememberSaveable { mutableStateOf(false) }
    // Each view starts at its own top.
    key(timeline) {
        Page {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = Space.l)) {
                listOf("Badges", "Timeline").forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = timeline == (i == 1),
                        onClick = { timeline = i == 1 },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(label) }
                }
            }
            if (timeline) LungTimeline(state) else Badges(state)
        }
    }
}

@Composable
private fun Badges(state: SmokingState) {
    val active = state.stats.milestonesNow
    val start = state.running?.attempt?.startDate
    Column {
        LevelHeader(state.level)
        SectionTitle("Smoke-free badges") {
            Text(
                "$active of ${SmokeFreeMilestones.all.size} lit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.signals.fresh,
            )
        }
        val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            SmokeFreeMilestones.all.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    row.forEach { milestone ->
                        val on = start?.plus(milestone.after)?.takeIf { it <= state.moment.now }
                        BadgeCard(
                            milestone,
                            on?.let { Format.shortDate(it.dateIn(state.moment.zone)) },
                            earned = on != null,
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    repeat(columns - row.size) {
                        // Fills the last row; it stands for nothing, so screen readers skip it.
                        Panel(Modifier.weight(1f).fillMaxHeight().alpha(0.6f)) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Lock, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Badges belong to the current streak. A cigarette puts them out; your XP, records and history stay.",
            Modifier.padding(top = Space.m),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle("Personal records")
        TileGrid(
            listOf(
                Tile("Longest streak", Format.duration(state.stats.longestStreak), "All time"),
                Tile(
                    "Best month",
                    state.bestMonth?.let { (_, events) -> Format.plural(events, "cigarette") } ?: Format.NONE,
                    state.bestMonth?.first?.let(Format::monthYear) ?: "Needs one full tracked month",
                ),
                Tile("Highest level", "Level ${state.level.level}", "${state.level.totalXp} XP earned"),
            ),
        )
    }
}

@Composable
private fun LevelHeader(level: LevelProgress) {
    Panel(Modifier.semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Chip("Lv. ${level.level} · ${level.totalXp} XP")
            ProgressTrack(level.fraction, Modifier.weight(1f))
            Text("Level ${level.level + 1}", style = MaterialTheme.typography.labelLarge)
        }
        Text(
            "${level.remaining} XP to go. XP is never taken away.",
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BadgeCard(milestone: Milestone, date: String?, earned: Boolean, modifier: Modifier) {
    Panel(
        modifier.clearAndSetSemantics {
            contentDescription = "${milestone.label}, ${milestone.title}, " +
                if (earned) "earned ${date.orEmpty()}" else "locked, worth ${milestone.xp} XP"
        },
        padding = PaddingValues(Space.s),
    ) {
        Box(Modifier.fillMaxWidth()) {
            MilestoneArt(milestone, earned, Modifier.align(Alignment.Center).padding(top = Space.xs))
            if (!earned) {
                Icon(
                    Icons.Rounded.Lock,
                    null,
                    Modifier.align(Alignment.TopEnd).size(16.dp),
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
        Text(
            milestone.label,
            Modifier.fillMaxWidth().padding(top = Space.s),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            date ?: "${milestone.xp} XP",
            Modifier.fillMaxWidth().padding(bottom = Space.xs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
