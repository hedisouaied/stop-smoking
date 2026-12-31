package com.stopsmoking.app.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.i18n.LocalStrings
import kotlin.math.roundToInt

data class ChartColumn(
    val shortLabel: String,
    val name: String,
    /** Null means "no data", which is drawn differently from zero. */
    val value: Double?,
    val valueText: String,
    val target: Double? = null,
    val targetText: String? = null,
)

/** Round axis ceiling that splits into two whole steps. */
fun niceCeiling(max: Double): Int {
    val steps = intArrayOf(2, 4, 6, 10, 20, 30, 40, 50, 60, 80, 100)
    return steps.firstOrNull { it >= max } ?: ((max / 100).toInt() + 1) * 100
}

/**
 * Column chart with one series and its values printed above the columns. Tapping a column names it
 * above the plot, and the same numbers are available as a table.
 */
@Composable
fun ColumnChart(
    columns: List<ChartColumn>,
    top: Color,
    bottom: Color,
    initialSelection: Int,
    axisMax: Int,
    modifier: Modifier = Modifier,
    targetName: String? = null,
) {
    var selected by rememberSaveable(columns.size, initialSelection) { mutableIntStateOf(initialSelection) }
    var asTable by rememberSaveable { mutableStateOf(false) }
    val targetColor = MaterialTheme.signals.reset
    val t = LocalStrings.current
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            columns.getOrNull(selected)?.let {
                Column(Modifier.weight(1f)) {
                    Text("${it.name}: ${it.valueText}", style = MaterialTheme.typography.titleSmall)
                    if (targetName != null) {
                        Text(
                            it.targetText ?: t.noLimitSet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            TextButton({ asTable = !asTable }) { Text(if (asTable) t.showChart else t.showTable) }
        }
        if (asTable) {
            columns.forEachIndexed { i, c ->
                StatRow(c.name, c.valueText, c.targetText, divider = i < columns.lastIndex)
            }
            return@Column
        }
        val base = MaterialTheme.colorScheme.outline
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = Space.s)
                .drawBehind {
                    val y = (VALUE_HEIGHT + PLOT_HEIGHT).toPx()
                    drawLine(base, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                },
        ) {
            columns.forEachIndexed { i, column ->
                Column(
                    Modifier
                        .weight(1f)
                        .background(
                            if (i == selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f) else Color.Transparent,
                            RoundedCornerShape(6.dp),
                        )
                        .selectable(i == selected) { selected = i }
                        .clearAndSetSemantics {
                            contentDescription = listOfNotNull(column.name, column.valueText, column.targetText)
                                .joinToString(", ")
                            this.selected = i == selected
                            onClick { selected = i; true }
                        }
                        .drawWithContent {
                            drawContent()
                            if (column.target != null) {
                                val y = VALUE_HEIGHT.toPx() + PLOT_HEIGHT.toPx() * (1 - (column.target / axisMax).toFloat())
                                drawLine(targetColor, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = dashes())
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier.height(VALUE_HEIGHT + PLOT_HEIGHT),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        val value = column.value
                        if (value != null) {
                            CappedFontScale(1.2f) { AxisText("${value.roundToInt()}", MaterialTheme.colorScheme.onSurface) }
                            Box(
                                Modifier
                                    .height(PLOT_HEIGHT * (value / axisMax).toFloat().coerceIn(0f, 1f))
                                    .widthIn(max = 24.dp)
                                    .fillMaxWidth(0.62f)
                                    .background(
                                        Brush.verticalGradient(listOf(top, bottom)),
                                        RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                                    ),
                            )
                        }
                    }
                    Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                        CappedFontScale(1.2f) { AxisText(column.shortLabel) }
                    }
                }
            }
        }
        if (targetName != null && columns.any { it.target != null }) {
            Row(
                Modifier.padding(top = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                Canvas(Modifier.size(22.dp, 8.dp)) {
                    drawLine(targetColor, Offset(0f, center.y), Offset(size.width, center.y), 1.5.dp.toPx(), pathEffect = dashes())
                }
                Text(
                    targetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val PLOT_HEIGHT = 140.dp

/** Room for the value above a full-height column. */
private val VALUE_HEIGHT = 24.dp

private fun Density.dashes() = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))

@Composable
private fun AxisText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) = Text(
    text,
    style = MaterialTheme.typography.labelSmall,
    color = color,
    maxLines = 1,
    softWrap = false,
)

/** A labelled horizontal bar; its value is always printed, so it needs no table twin. */
@Composable
fun BarRow(label: String, fraction: Float?, valueText: String, color: Color, note: String? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (note != null) {
                Text(
                    note,
                    Modifier.padding(end = Space.m),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                valueText,
                Modifier.widthIn(min = 48.dp),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.End,
            )
        }
        ProgressTrack(fraction ?: 0f, color = color)
    }
}
