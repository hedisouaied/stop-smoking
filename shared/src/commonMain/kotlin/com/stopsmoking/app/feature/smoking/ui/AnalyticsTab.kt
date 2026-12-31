package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.stopsmoking.app.core.design.BarRow
import com.stopsmoking.app.core.design.ChartColumn
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.ColumnChart
import com.stopsmoking.app.core.design.ListPanel
import com.stopsmoking.app.core.design.MascotNote
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.StatRow
import com.stopsmoking.app.core.design.Tile
import com.stopsmoking.app.core.design.TileGrid
import com.stopsmoking.app.core.design.niceCeiling
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.i18n.padded
import com.stopsmoking.app.feature.smoking.domain.MonthStat
import com.stopsmoking.app.feature.smoking.domain.SmokingStats
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth

@Composable
fun AnalyticsTab(state: SmokingState, onEditLimit: () -> Unit) {
    val t = LocalStrings.current
    val s = state.analytics
    val fresh = MaterialTheme.signals.fresh
    val second = MaterialTheme.colorScheme.secondary
    Page {
        LastTwoWeeks(state, onEditLimit)
        Panel(Modifier.padding(top = Space.m)) {
            Text(t.perMonth, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            s.currentMonth?.reductionPercent?.let {
                Chip(
                    t.reductionThisMonth(it),
                    Modifier.padding(top = Space.s),
                    color = if (it > 0) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ColumnChart(
                columns = s.months.map { it.toColumn(state.moment.today.yearMonth, t) },
                top = fresh,
                bottom = second,
                initialSelection = (s.currentMonth?.month?.month?.number ?: 12) - 1,
                axisMax = niceCeiling(s.months.maxOf { it.cigarettes }.toDouble()),
                modifier = Modifier.padding(top = Space.s),
            )
        }
        TileGrid(
            listOf(
                Tile(t.cigarettesIn(s.year), "${s.cigarettes}", t.inTrackedDays(s.trackedDays)),
                Tile(t.perDay, t.decimal(s.averagePerDay), t.averageIn(s.year)),
                Tile(
                    t.timeBetween,
                    t.duration(s.averageInterval),
                    if (s.averageInterval == null) t.timeBetweenNeeds else t.averageGap,
                    second,
                ),
                Tile(
                    t.smokeFreeDays,
                    t.percent(s.smokeFreeRate),
                    t.freeOfTracked(s.smokeFreeDays, s.trackedDays),
                    second,
                ),
            ),
            Modifier.padding(top = Space.m),
        )

        SectionTitle(t.monthByMonth)
        ReductionPanel(s)

        SectionTitle(t.streaksIn(s.year))
        ListPanel {
            StatRow(t.longestStreak, t.duration(s.longestStreak), note = t.allTime)
            StatRow(
                t.averageStreak,
                t.duration(s.averageStreak),
                note = if (s.averageStreak == null) t.averageStreakNeeds else t.streaksEndedIn(s.year),
            )
            StatRow(t.dayStreaks, "${s.successfulStreaks}", note = t.dayStreaksNote)
            StatRow(t.shorterStreaks, "${s.shorterStreaks}", note = t.shorterStreaksNote, divider = false)
        }

        SectionTitle(t.whenYouSmoke)
        ListPanel {
            val most = s.partsOfDay.values.max().coerceAtLeast(1)
            s.partsOfDay.forEach { (part, count) ->
                BarRow(t.of(part), count.toFloat() / most, "$count", fresh, note = t.hours("${part.hours.first.padded()}:00", "${((part.hours.last + 1) % 24).padded()}:00"))
            }
        }

        SectionTitle(t.perYear)
        ListPanel {
            val most = s.perYear.values.maxOrNull()?.coerceAtLeast(1) ?: 1
            s.perYear.forEach { (year, count) -> BarRow("$year", count.toFloat() / most, "$count", fresh) }
        }

        MascotNote(t.analyticsNote, Modifier.padding(top = Space.xl))
    }
}

/** One column a day, with the daily limit as a line to stay under. */
@Composable
private fun LastTwoWeeks(state: SmokingState, onEditLimit: () -> Unit) {
    val t = LocalStrings.current
    val limit = state.dailyLimit
    val days = state.lastDays
    val tracked = days.filter { it.tracked }
    Panel {
        Text(t.last14Days, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (limit != null && tracked.isNotEmpty()) {
            Chip(
                t.withinLimit(tracked.count { it.cigarettes <= limit }, tracked.size),
                Modifier.padding(top = Space.s),
            )
        }
        ColumnChart(
            columns = days.map {
                ChartColumn(
                    shortLabel = "${it.date.day}",
                    name = t.shortDate(it.date),
                    value = if (it.tracked) it.cigarettes.toDouble() else null,
                    valueText = if (it.tracked) t.cigarettes(it.cigarettes) else t.notTracked,
                    target = limit?.toDouble(),
                    targetText = limit?.let { max -> t.limit(max) },
                )
            },
            top = MaterialTheme.signals.fresh,
            bottom = MaterialTheme.colorScheme.secondary,
            initialSelection = days.lastIndex,
            axisMax = niceCeiling(maxOf(days.maxOf { it.cigarettes }, limit ?: 0).toDouble()),
            modifier = Modifier.padding(top = Space.s),
            targetName = t.limitTitle,
        )
        TextButton(onEditLimit, Modifier.align(Alignment.End)) {
            Text(if (limit == null) t.setLimit else t.changeLimit)
        }
    }
}

private fun MonthStat.toColumn(now: YearMonth, t: Strings) = ChartColumn(
    shortLabel = t.monthInitial(month),
    name = t.month(month),
    value = if (trackedDays == 0) null else cigarettes.toDouble(),
    valueText = when {
        month > now -> t.notStarted
        trackedDays == 0 -> t.notTracked
        else -> t.cigarettes(cigarettes)
    },
)

@Composable
private fun ReductionPanel(s: SmokingStats) {
    val t = LocalStrings.current
    val all = s.months.filter { it.reductionPercent != null }.reversed()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val comparable = if (expanded) all else all.take(3)
    Panel {
        if (comparable.isEmpty()) {
            Text(
                t.monthByMonthNeeds,
                Modifier.padding(vertical = Space.s),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        comparable.forEachIndexed { i, month ->
            StatRow(
                t.month(month.month),
                t.reduction(month.reductionPercent),
                note = if (month.closed) null else t.sameDays,
                divider = i < comparable.lastIndex,
            )
        }
        if (all.size > 3) {
            TextButton({ expanded = !expanded }, Modifier.align(Alignment.End)) {
                Text(if (expanded) t.showLastThree else t.showAllMonths(all.size))
            }
        }
    }
}
