package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.feature.smoking.domain.DayStat
import com.stopsmoking.app.feature.smoking.domain.Journey
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.RecoveryPoint
import com.stopsmoking.shared.resources.Res
import com.stopsmoking.shared.resources.xray_brain
import com.stopsmoking.shared.resources.xray_brain_light
import com.stopsmoking.shared.resources.xray_heart
import com.stopsmoking.shared.resources.xray_heart_light
import com.stopsmoking.shared.resources.xray_lungs
import com.stopsmoking.shared.resources.xray_lungs_light
import com.stopsmoking.shared.resources.xray_smoke
import kotlin.time.Duration
import org.jetbrains.compose.resources.painterResource

/** Drawn twice: glowing for a dark ground, in blue ink for a light one. */
@Composable
private fun picture(organ: Organ): Painter {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return painterResource(
        when (organ) {
            Organ.LUNGS -> if (dark) Res.drawable.xray_lungs else Res.drawable.xray_lungs_light
            Organ.HEART -> if (dark) Res.drawable.xray_heart else Res.drawable.xray_heart_light
            Organ.BRAIN -> if (dark) Res.drawable.xray_brain else Res.drawable.xray_brain_light
        },
    )
}

/**
 * The recovery timeline seen organ by organ. Everything shown follows from the streak and the records:
 * the app measures nothing, so there are no health values here. All thirty points are in the Badges tab.
 */
@Composable
fun BodySection(state: SmokingState) {
    val t = LocalStrings.current
    val journey = Journey(state.running?.progress?.elapsed ?: Duration.ZERO)
    var organ by rememberSaveable { mutableStateOf(Organ.LUNGS) }
    SectionTitle(t.body) {
        Text(
            t.phaseOf(journey.reachedCount, Recovery.points.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.signals.fresh,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Panel {
            Scan(organ, journey)
            Row(
                Modifier.padding(vertical = Space.l).height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                Organ.entries.forEach {
                    OrganCard(it, journey, selected = it == organ, Modifier.weight(1f).fillMaxHeight()) { organ = it }
                }
            }
            Text(t.bodyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (LocalDensity.current.fontScale > 1.3f) {
            NextTile(journey, Modifier)
            TrendTile(state.lastDays, Modifier)
        } else {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                NextTile(journey, Modifier.weight(1f).fillMaxHeight())
                TrendTile(state.lastDays, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** The chosen organ, and where it stands. */
@Composable
private fun Scan(organ: Organ, journey: Journey) {
    val picture: @Composable (Modifier) -> Unit = { modifier ->
        Crossfade(organ, modifier.aspectRatio(1f), label = "organ") { shown ->
            Box {
                Image(picture(shown), null, Modifier.fillMaxSize())
                // Clears a little with every point reached.
                val smoke = 1f - journey.reachedCount.toFloat() / Recovery.points.size
                if (shown == Organ.LUNGS && smoke > 0f) {
                    Image(painterResource(Res.drawable.xray_smoke), null, Modifier.fillMaxSize().alpha(smoke))
                }
            }
        }
    }
    val steps: @Composable (Modifier) -> Unit = { modifier ->
        val here = journey.of(organ)
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Text(LocalStrings.current.of(organ), style = MaterialTheme.typography.titleLarge)
            here.shown.forEach { Step(it, organ, reached = journey.isReached(it), next = it == here.next) }
        }
    }
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            picture(Modifier.widthIn(max = 260.dp))
            steps(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            picture(Modifier.weight(1.15f))
            steps(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Step(point: RecoveryPoint, organ: Organ, reached: Boolean, next: Boolean) {
    val t = LocalStrings.current
    val color = when {
        reached || next -> MaterialTheme.signals.fresh
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Box(Modifier.padding(top = 1.dp).size(16.dp), contentAlignment = Alignment.Center) {
            when {
                reached -> Icon(Icons.Rounded.Check, null, tint = color)
                next -> Box(Modifier.size(10.dp).background(color, CircleShape))
                else -> Box(Modifier.size(10.dp).border(1.5.dp, color, CircleShape))
            }
        }
        Column {
            Text(t.title(point, organ), style = MaterialTheme.typography.labelLarge)
            Text(
                if (reached) t.done else t.after(t.of(point).label),
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
    }
}

@Composable
private fun OrganCard(organ: Organ, journey: Journey, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalStrings.current
    val here = journey.of(organ)
    val fresh = MaterialTheme.signals.fresh
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.Tab
            stateDescription = t.phaseOf(here.reached, here.total)
        },
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) fresh else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.padding(horizontal = Space.xs, vertical = Space.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(picture(organ), null, Modifier.size(64.dp))
            Text(
                t.of(organ),
                Modifier.padding(top = Space.xs),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                t.ofTotal(here.reached, here.total),
                style = MaterialTheme.typography.labelMedium,
                color = if (here.reached > 0) fresh else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** How far the way to the next point of the whole timeline is. */
@Composable
private fun NextTile(journey: Journey, modifier: Modifier) {
    val t = LocalStrings.current
    val next = journey.next
    val fraction = next?.let(journey::fraction) ?: 1f
    val shown by animateFloatAsState(fraction, label = "next phase")
    val fresh = MaterialTheme.signals.fresh
    Panel(modifier.semantics(mergeDescendants = true) {}) {
        Text(t.nextPhase, style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.fillMaxWidth().padding(vertical = Space.s), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(84.dp)) {
                // Flat ends: round ones close the ring before it is full.
                val stroke = Stroke(10.dp.toPx())
                val inset = Offset(stroke.width / 2, stroke.width / 2)
                val arc = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(fresh.copy(alpha = 0.2f), 0f, 360f, false, inset, arc, style = stroke)
                val sweep = if (layoutDirection == LayoutDirection.Rtl) -360f else 360f
                if (shown > 0f) drawArc(fresh, -90f, sweep * shown, false, inset, arc, style = stroke)
            }
            // Rounded down: 100% must mean reached.
            CappedFontScale(1.2f) {
                Text(t.percent((fraction * 100).toInt()), style = MaterialTheme.typography.titleMedium, color = fresh)
            }
        }
        Text(next?.let { t.of(it).title } ?: t.done, style = MaterialTheme.typography.labelLarge)
        if (next != null) {
            Text(
                t.timeLeft(t.duration(journey.timeLeft(next))),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The user's own record, the only curve the app can honestly draw. */
@Composable
private fun TrendTile(days: List<DayStat>, modifier: Modifier) {
    val t = LocalStrings.current
    val tracked = days.filter { it.tracked }
    val average = tracked.takeIf { it.isNotEmpty() }?.map { it.cigarettes }?.average()
    val fresh = MaterialTheme.signals.fresh
    Panel(modifier.semantics(mergeDescendants = true) {}) {
        Text(t.perDay, style = MaterialTheme.typography.bodyMedium)
        Text(
            t.decimal(average),
            Modifier.padding(vertical = Space.xs),
            style = MaterialTheme.typography.headlineMedium,
            color = fresh,
        )
        Spacer(Modifier.weight(1f, fill = false))
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            if (tracked.isEmpty()) return@Canvas
            val dot = 4.dp.toPx()
            val most = tracked.maxOf { it.cigarettes }.coerceAtLeast(1)
            val step = (size.width - 2 * dot) / (days.size - 1)
            val points = days.withIndex().filter { it.value.tracked }.map { (i, day) ->
                val x = dot + i * step
                Offset(
                    if (layoutDirection == LayoutDirection.Rtl) size.width - x else x,
                    size.height - dot - (size.height - 2 * dot) * day.cigarettes / most,
                )
            }
            val line = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.zipWithNext { a, b -> (a.x + b.x).div(2).let { cubicTo(it, a.y, it, b.y, b.x, b.y) } }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(fresh.copy(alpha = 0.45f), Color.Transparent)))
            drawPath(line, fresh, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(fresh, dot, points.last())
        }
        Text(
            t.last14Days,
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
