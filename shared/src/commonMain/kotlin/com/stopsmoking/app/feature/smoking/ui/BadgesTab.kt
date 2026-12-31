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
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.i18n.NONE
import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.domain.SmokeFreeMilestones

/** Two views in one tab: the badges, and the timeline of what changes in the body. */
@Composable
fun BadgesTab(state: SmokingState) {
    val t = LocalStrings.current
    var timeline by rememberSaveable { mutableStateOf(false) }
    // Each view starts at its own top.
    key(timeline) {
        Page {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = Space.l)) {
                listOf(t.badgesTab, t.timeline).forEachIndexed { i, label ->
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
    val t = LocalStrings.current
    val active = state.stats.milestonesNow
    val start = state.running?.attempt?.startDate
    Column {
        LevelHeader(state.level)
        SectionTitle(t.smokeFreeBadges) {
            Text(
                t.badgesLit(active, SmokeFreeMilestones.all.size),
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
                            on?.let { t.shortDate(it.dateIn(state.moment.zone)) },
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
            t.badgesNote,
            Modifier.padding(top = Space.m),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle(t.records)
        TileGrid(
            listOf(
                Tile(t.longestStreak, t.duration(state.stats.longestStreak), t.allTime),
                Tile(
                    t.bestMonth,
                    state.bestMonth?.let { (_, events) -> t.cigarettes(events) } ?: NONE,
                    state.bestMonth?.first?.let(t::monthYear) ?: t.bestMonthNeeds,
                ),
                Tile(t.highestLevel, t.level(state.level.level), t.xpEarned(state.level.totalXp)),
            ),
        )
    }
}

@Composable
private fun LevelHeader(level: LevelProgress) {
    val t = LocalStrings.current
    Panel(Modifier.semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Chip(t.levelAndXp(level.level, level.totalXp))
            ProgressTrack(level.fraction, Modifier.weight(1f))
            Text(t.level(level.level + 1), style = MaterialTheme.typography.labelLarge)
        }
        Text(
            t.xpToGo(level.remaining),
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BadgeCard(milestone: Milestone, date: String?, earned: Boolean, modifier: Modifier) {
    val t = LocalStrings.current
    val text = t.of(milestone)
    Panel(
        modifier.clearAndSetSemantics {
            contentDescription = "${text.label}, ${text.title}, " +
                if (earned) t.badgeEarnedSpoken(date.orEmpty()) else t.badgeLockedSpoken(milestone.xp)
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
            text.label,
            Modifier.fillMaxWidth().padding(top = Space.s),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            date ?: t.xp(milestone.xp),
            Modifier.fillMaxWidth().padding(bottom = Space.xs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
