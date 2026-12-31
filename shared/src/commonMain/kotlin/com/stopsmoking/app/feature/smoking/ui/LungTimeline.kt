package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.time.dateIn
import com.stopsmoking.app.feature.smoking.domain.Journey
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.RecoveryPoint
import kotlin.time.Duration

private val NODE = 32.dp

/** All thirty points on one line, those of the current streak checked, each with its lungs. */
@Composable
fun LungTimeline(state: SmokingState) {
    val t = LocalStrings.current
    val journey = Journey(state.running?.progress?.elapsed ?: Duration.ZERO)
    val current = remember { BringIntoViewRequester() }
    // Opens at the current point, however far down it is.
    LaunchedEffect(Unit) { if (journey.currentIndex > 0) current.bringIntoView() }

    Column {
        Panel(Modifier.padding(bottom = Space.l)) {
            Text(t.importantNote, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            Text(
                t.recoveryNote,
                Modifier.padding(top = Space.xs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Recovery.points.forEachIndexed { i, point ->
            val on = state.running?.takeIf { journey.isReached(point) }
                ?.let { t.shortDate((it.attempt.startDate + point.after).dateIn(state.moment.zone)) }
            PointRow(
                i, point, journey, on,
                if (i == journey.currentIndex) Modifier.bringIntoViewRequester(current) else Modifier,
            )
        }
        Text(
            t.recoverySources,
            Modifier.padding(top = Space.xl),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PointRow(index: Int, point: RecoveryPoint, journey: Journey, reachedOn: String?, modifier: Modifier) {
    val t = LocalStrings.current
    val text = t.of(point)
    val fresh = MaterialTheme.signals.fresh
    val faint = MaterialTheme.colorScheme.outlineVariant
    val reached = journey.isReached(point)
    val now = !reached && index == journey.currentIndex
    val last = index == Recovery.points.lastIndex
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                // From this point down to the next one.
                val x = (NODE / 2).toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
                if (!last) drawLine(if (reached) fresh else faint, Offset(x, NODE.toPx()), Offset(x, size.height), 3.dp.toPx())
            }
            .padding(bottom = if (last) 0.dp else Space.m)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Box(
            Modifier
                .size(NODE)
                .background(if (reached) fresh else MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .border(2.dp, if (reached || now) fresh else faint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (reached) {
                Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.background)
            } else {
                CappedFontScale(1.2f) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (now) fresh else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Panel(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Column(Modifier.weight(1f)) {
                    Text(t.after(text.label), style = MaterialTheme.typography.labelMedium, color = fresh)
                    Text(text.title, style = MaterialTheme.typography.titleMedium)
                    if (reached || now) {
                        Text(
                            if (reached) t.reachedOn(reachedOn.orEmpty()) else t.now,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.signals.fresh else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                PhaseArt(index, Modifier.size(104.dp).alpha(if (reached || now) 1f else 0.55f))
            }
            if (now) ProgressTrack(journey.fraction(point), Modifier.padding(top = Space.s))
            Text(text.text, Modifier.padding(top = Space.s), style = MaterialTheme.typography.bodyMedium)
            Text(
                t.source(point.sources),
                Modifier.padding(top = Space.xs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
