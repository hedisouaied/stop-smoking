package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.time.plusDays
import com.stopsmoking.app.feature.smoking.domain.YearDay
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number

private const val COLUMNS = 31
private const val LABEL_CELLS = 1.6f

private class BoardColors(val sun: Color, val event: Color, val blank: Color, val today: Color)

@Composable
private fun boardColors() = BoardColors(
    sun = MaterialTheme.signals.fresh,
    event = MaterialTheme.signals.reset,
    blank = MaterialTheme.signals.blank,
    today = MaterialTheme.colorScheme.onBackground,
)

/** The whole year at once: one row per month, one mark per day, drawn from stored records. */
@Composable
fun YearBoard(year: Int, days: List<YearDay>, today: LocalDate, modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    val colors = boardColors()
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val labels = remember(year, labelStyle, t) {
        (1..12).map { measurer.measure(t.monthInitial(YearMonth(year, it)), labelStyle) }
    }
    val summary = t.yearSpoken(year, days.count { it == YearDay.FREE }, days.count { it == YearDay.SMOKED })

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio((COLUMNS + LABEL_CELLS) / (12 * 1.12f))
            .semantics { contentDescription = summary },
    ) {
        val cell = size.width / (COLUMNS + LABEL_CELLS)
        val rowHeight = size.height / 12
        val first = LocalDate(year, 1, 1)
        // Starts on the side where reading starts.
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun side(x: Float) = if (mirrored) size.width - x else x
        for (month in 0 until 12) {
            val y = rowHeight * (month + 0.5f)
            val label = labels[month]
            drawText(label, topLeft = Offset(if (mirrored) size.width - label.size.width else 0f, y - label.size.height / 2f))
        }
        days.forEachIndexed { i, state ->
            val date = first.plusDays(i)
            val center = Offset(
                side(cell * (LABEL_CELLS + date.day - 0.5f)),
                rowHeight * (date.month.number - 0.5f),
            )
            mark(state, center, cell, colors)
            if (date == today) drawCircle(colors.today, cell * 0.62f, center, style = Stroke(1.2.dp.toPx()))
        }
    }
}

private fun DrawScope.mark(state: YearDay, center: Offset, cell: Float, colors: BoardColors) {
    when (state) {
        YearDay.FREE -> drawCircle(colors.sun, cell * 0.34f, center)
        YearDay.SMOKED -> drawCircle(colors.event, cell * 0.28f, center, style = Stroke(1.6.dp.toPx()))
        YearDay.BLANK -> drawCircle(colors.blank, cell * 0.13f, center)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearBoardLegend(modifier: Modifier = Modifier) {
    val t = LocalStrings.current
    val colors = boardColors()
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
        listOf(
            YearDay.FREE to t.smokeFree,
            YearDay.SMOKED to t.smoked,
        ).forEach { (state, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(Modifier.size(12.dp)) { mark(state, center, size.width, colors) }
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
