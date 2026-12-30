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
import com.stopsmoking.app.core.design.Format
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
import com.stopsmoking.app.core.design.padded
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.feature.smoking.domain.MonthStat
import com.stopsmoking.app.feature.smoking.domain.SmokingStats
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth

@Composable
fun AnalyticsTab(state: SmokingState, onEditLimit: () -> Unit) {
    val s = state.analytics
    val fresh = MaterialTheme.signals.fresh
    val second = MaterialTheme.colorScheme.secondary
    Page {
        LastTwoWeeks(state, onEditLimit)
        Panel(Modifier.padding(top = Space.m)) {
            Text("Cigarettes per month", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            s.currentMonth?.reductionPercent?.let {
                Chip(
                    "${Format.reduction(it)} than last month".replace("No change than", "Same as"),
                    Modifier.padding(top = Space.s),
                    color = if (it > 0) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ColumnChart(
                columns = s.months.map { it.toColumn(state.moment.today.yearMonth) },
                top = fresh,
                bottom = second,
                initialSelection = (s.currentMonth?.month?.month?.number ?: 12) - 1,
                axisMax = niceCeiling(s.months.maxOf { it.cigarettes }.toDouble()),
                modifier = Modifier.padding(top = Space.s),
            )
        }
        TileGrid(
            listOf(
                Tile("Cigarettes in ${s.year}", "${s.cigarettes}", "In ${Format.plural(s.trackedDays, "tracked day")}"),
                Tile("Cigarettes per day", Format.decimal(s.averagePerDay), "Average in ${s.year}"),
                Tile(
                    "Time between two",
                    Format.duration(s.averageInterval),
                    if (s.averageInterval == null) "Appears after two cigarettes" else "Average gap",
                    second,
                ),
                Tile(
                    "Smoke-free days",
                    Format.percent(s.smokeFreeRate),
                    "${s.smokeFreeDays} of ${Format.plural(s.trackedDays, "tracked day")}",
                    second,
                ),
            ),
            Modifier.padding(top = Space.m),
        )

        SectionTitle("Month by month")
        ReductionPanel(s)

        SectionTitle("Streaks in ${s.year}")
        ListPanel {
            StatRow("Longest streak", Format.duration(s.longestStreak), note = "All time")
            StatRow(
                "Average streak",
                Format.duration(s.averageStreak),
                note = if (s.averageStreak == null) "Appears after the first finished streak" else "Streaks that ended in ${s.year}",
            )
            StatRow("Streaks of a day or more", "${s.successfulStreaks}", note = "Finished streaks")
            StatRow("Shorter streaks", "${s.shorterStreaks}", note = "Ended within the first 24 hours", divider = false)
        }

        SectionTitle("When you smoke")
        ListPanel {
            val most = s.partsOfDay.values.max().coerceAtLeast(1)
            s.partsOfDay.forEach { (part, count) ->
                BarRow(part.label, count.toFloat() / most, "$count", fresh, note = "${part.hours.first.padded()}:00 to ${((part.hours.last + 1) % 24).padded()}:00")
            }
        }

        SectionTitle("Cigarettes per year")
        ListPanel {
            val most = s.perYear.values.maxOrNull()?.coerceAtLeast(1) ?: 1
            s.perYear.forEach { (year, count) -> BarRow("$year", count.toFloat() / most, "$count", fresh) }
        }

        MascotNote("Every cigarette you skip counts. You've got this.", Modifier.padding(top = Space.xl))
    }
}

/** One column a day, with the daily limit as a line to stay under. */
@Composable
private fun LastTwoWeeks(state: SmokingState, onEditLimit: () -> Unit) {
    val limit = state.dailyLimit
    val days = state.lastDays
    val tracked = days.filter { it.tracked }
    Panel {
        Text("Last 14 days", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (limit != null && tracked.isNotEmpty()) {
            Chip(
                "Within the limit on ${tracked.count { it.cigarettes <= limit }} of ${Format.plural(tracked.size, "day")}",
                Modifier.padding(top = Space.s),
            )
        }
        ColumnChart(
            columns = days.map {
                ChartColumn(
                    shortLabel = "${it.date.day}",
                    name = Format.shortDate(it.date),
                    value = if (it.tracked) it.cigarettes.toDouble() else null,
                    valueText = if (it.tracked) Format.plural(it.cigarettes, "cigarette") else "not tracked",
                    target = limit?.toDouble(),
                    targetText = limit?.let { max -> "Limit $max" },
                )
            },
            top = MaterialTheme.signals.fresh,
            bottom = MaterialTheme.colorScheme.secondary,
            initialSelection = days.lastIndex,
            axisMax = niceCeiling(maxOf(days.maxOf { it.cigarettes }, limit ?: 0).toDouble()),
            modifier = Modifier.padding(top = Space.s),
            targetName = "daily limit",
        )
        TextButton(onEditLimit, Modifier.align(Alignment.End)) {
            Text(if (limit == null) "Set a daily limit" else "Change the daily limit")
        }
    }
}

private fun MonthStat.toColumn(now: YearMonth) = ChartColumn(
    shortLabel = Format.month(month).take(1),
    name = Format.month(month),
    value = if (trackedDays == 0) null else cigarettes.toDouble(),
    valueText = when {
        month > now -> "not started"
        trackedDays == 0 -> "not tracked"
        else -> Format.plural(cigarettes, "cigarette")
    },
)

@Composable
private fun ReductionPanel(s: SmokingStats) {
    val all = s.months.filter { it.reductionPercent != null }.reversed()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val comparable = if (expanded) all else all.take(3)
    Panel {
        if (comparable.isEmpty()) {
            Text(
                "This comparison needs a fully tracked month with at least one cigarette before it.",
                Modifier.padding(vertical = Space.s),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        comparable.forEachIndexed { i, month ->
            StatRow(
                Format.month(month.month),
                Format.reduction(month.reductionPercent),
                note = if (month.closed) null else "Same number of days in both months",
                divider = i < comparable.lastIndex,
            )
        }
        if (all.size > 3) {
            TextButton({ expanded = !expanded }, Modifier.align(Alignment.End)) {
                Text(if (expanded) "Show the last three" else "Show all ${all.size} months")
            }
        }
    }
}
