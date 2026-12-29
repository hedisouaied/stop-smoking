package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Format
import com.stopsmoking.app.core.design.ListPanel
import com.stopsmoking.app.core.design.Page
import com.stopsmoking.app.core.design.Panel
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.SectionTitle
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.StatRow
import com.stopsmoking.app.core.design.bloomPath
import com.stopsmoking.app.core.design.enumSaver
import com.stopsmoking.app.core.design.format
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.domain.LungStage
import com.stopsmoking.app.feature.smoking.domain.Recovery
import com.stopsmoking.app.feature.smoking.domain.RecoveryPoint
import com.stopsmoking.app.feature.smoking.domain.RecoveryState
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RecoveryTab(state: SmokingState, onStart: () -> Unit) {
    val recovery = state.running?.recovery
    // Keyed on the last event, so registering another kind switches to the timeline that fits it.
    var category by rememberSaveable(state.lastCategory, stateSaver = enumSaver<SmokingCategory>()) {
        mutableStateOf(state.lastCategory ?: SmokingCategory.CIGARETTE)
    }
    Page {
        Text("Your body is recovering", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(
            when {
                recovery == null -> "The clock starts when you start the challenge."
                state.lastCategory == null -> "${Format.duration(recovery.elapsed)} since you started the challenge."
                else -> "${Format.duration(recovery.elapsed)} since your last recorded event, of any kind."
            },
            Modifier.padding(top = Space.xs, bottom = Space.l),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SmokingCategory.entries.forEachIndexed { i, it ->
                SegmentedButton(
                    selected = it == category,
                    onClick = { category = it },
                    shape = SegmentedButtonDefaults.itemShape(i, SmokingCategory.entries.size),
                ) {
                    CappedFontScale(1f) { Text(if (it == SmokingCategory.CIGARETTE) "Cigarettes" else it.label, maxLines = 1) }
                }
            }
        }
        if (recovery == null) {
            Button(
                onStart,
                Modifier
                    .fillMaxWidth()
                    .padding(top = Space.l)
                    .height(52.dp),
            ) { Text("Start smoke-free now") }
        }
        if (category.combustible) {
            Tobacco(state, recovery, category)
        } else {
            Vaping()
        }
        Previous(state)
        Disclaimer(category)
    }
}

@Composable
private fun Tobacco(state: SmokingState, recovery: RecoveryState?, category: SmokingCategory) {
    Text(
        if (category == SmokingCategory.CHICHA) {
            "Shown below: the timeline for tobacco smoke. It comes from research on cigarettes; chicha has no timeline of its own."
        } else {
            "Shown below: the timeline for people who stop smoking cigarettes."
        },
        Modifier.padding(top = Space.l),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Illustration(recovery)
    if (recovery != null) NextPoint(recovery)
    if (category == SmokingCategory.CHICHA) ChichaFacts()
    SectionTitle("Timeline")
    Recovery.points.forEachIndexed { i, point ->
        val passed = i < (recovery?.passed ?: 0)
        TimelineRow(
            point,
            passed = passed,
            isNext = recovery != null && point == recovery.next,
            reachedOn = recovery?.takeIf { passed }
                ?.let { point.at(it.start, state.moment.zone).format(state.moment.zone, Format.dateTime) },
            last = i == Recovery.points.lastIndex,
        )
    }
}

@Composable
private fun Illustration(recovery: RecoveryState?) {
    val now = recovery?.stage ?: LungStage.START
    var shown by rememberSaveable(now, stateSaver = enumSaver<LungStage>()) { mutableStateOf(now) }
    LungArt(shown, Modifier.padding(horizontal = Space.l, vertical = Space.l), breathing = true)
    Text(
        shown.label,
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
    )
    Text(
        shown.caption,
        Modifier
            .fillMaxWidth()
            .padding(top = Space.xs),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(top = Space.l)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        LungStage.entries.forEach { stage ->
            val shape = MaterialTheme.shapes.medium
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .then(if (stage == shown) Modifier.border(1.5.dp, MaterialTheme.signals.fresh, shape) else Modifier)
                    .selectable(stage == shown, role = Role.RadioButton) { shown = stage }
                    .padding(horizontal = 2.dp, vertical = Space.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LungArt(stage, Modifier.padding(horizontal = 6.dp))
                CappedFontScale(1f) {
                    Text(
                        stage.label.substringBefore(' '),
                        Modifier.padding(top = Space.xs),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                    if (stage == now && recovery != null) {
                        Text("Now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.signals.fresh)
                    }
                }
            }
        }
    }
    Text(
        "A drawing of the general process, not a picture of your lungs. The app cannot know their condition.",
        Modifier.padding(top = Space.m),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NextPoint(recovery: RecoveryState) {
    SectionTitle("Where you are")
    Panel {
        val current = recovery.current
        Text(current?.title ?: "The first 20 minutes", style = MaterialTheme.typography.titleLarge)
        Text(
            current?.detail ?: "The first change on the timeline comes 20 minutes after the last smoke.",
            Modifier.padding(top = Space.xs, bottom = Space.l),
            style = MaterialTheme.typography.bodyMedium,
        )
        ProgressTrack(recovery.fraction)
        Text(
            recovery.next?.let { "Next at ${it.label}: ${it.title.lowercase()}. ${Format.duration(recovery.remaining)} left." }
                ?: "You have passed every point of this timeline.",
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimelineRow(point: RecoveryPoint, passed: Boolean, isNext: Boolean, reachedOn: String?, last: Boolean) {
    val fresh = MaterialTheme.signals.fresh
    val line = MaterialTheme.colorScheme.outlineVariant
    val outline = MaterialTheme.colorScheme.outline
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .height(IntrinsicSize.Min)
            .semantics(mergeDescendants = true) {
                stateDescription = if (passed) "Passed" else if (isNext) "Next" else "Ahead"
            },
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Canvas(
            Modifier
                .width(22.dp)
                .fillMaxHeight(),
        ) {
            val center = Offset(size.width / 2, 12.dp.toPx())
            val radius = 9.dp.toPx()
            if (!last) {
                drawLine(
                    if (passed) fresh.copy(alpha = 0.6f) else line,
                    Offset(center.x, center.y + radius + 4.dp.toPx()), Offset(center.x, size.height - 2.dp.toPx() + 4.dp.toPx()), 2.dp.toPx(),
                )
            }
            if (passed) drawPath(bloomPath(center, radius), fresh)
            else drawPath(bloomPath(center, radius), if (isNext) fresh else outline, style = Stroke(1.5.dp.toPx()))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(bottom = if (last) 0.dp else Space.xl),
        ) {
            Text(
                "${point.label}${if (isNext) ", next" else ""}",
                style = MaterialTheme.typography.titleSmall,
                color = if (passed || isNext) MaterialTheme.colorScheme.onBackground else quiet,
            )
            Text(point.title, style = MaterialTheme.typography.titleMedium)
            Text(point.detail, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = quiet)
            Text(
                listOfNotNull(reachedOn?.let { "Passed $it." }, "Source: ${point.sources}").joinToString(" "),
                Modifier.padding(top = Space.xs),
                style = MaterialTheme.typography.bodySmall,
                color = quiet,
            )
        }
    }
}

@Composable
private fun Fact(title: String, body: String) {
    Column(Modifier.padding(vertical = Space.m)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChichaFacts() {
    SectionTitle("About chicha")
    ListPanel {
        Fact(
            "Water does not clean the smoke",
            "After passing through water it still contains high levels of carbon monoxide, metals and chemicals that cause cancer (WHO).",
        )
        Fact(
            "Now and then is not harmless",
            "A one-hour session is over 100 puffs, against about 11 for one cigarette. The charcoal adds carbon monoxide of its own (WHO, CDC).",
        )
    }
}

@Composable
private fun Vaping() {
    SectionTitle("What stops when you stop vaping")
    ListPanel {
        Fact(
            "Nicotine exposure ends",
            "If your vape contained nicotine, your body is no longer getting a regular dose of an addictive substance.",
        )
        Fact(
            "Withdrawal passes",
            "Cravings, irritability, poor sleep and trouble concentrating are usually strongest in the first week, above all " +
                "the first 3 days. On average they fade over 3 to 4 weeks; for some people it takes longer (NHS).",
        )
    }
    SectionTitle("Why there is no timeline here")
    Text(
        "The well-known recovery timeline was measured in people who stopped smoking tobacco. A vape burns no tobacco, so " +
            "points such as carbon monoxide leaving the blood do not carry over. Long-term evidence on stopping vaping is " +
            "still limited, and this app does not fill that gap with invented dates or pictures.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "If you also smoked cigarettes or chicha, open those tabs above.",
        Modifier.padding(top = Space.s),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Previous(state: SmokingState) {
    if (state.past.isEmpty()) return
    SectionTitle("Earlier recoveries")
    ListPanel {
        val shown = state.past.take(5)
        shown.forEachIndexed { i, past ->
            StatRow(
                past.attempt.endDate?.let { "Ended ${it.format(state.moment.zone, Format.shortDate)}" }.orEmpty(),
                Format.duration((past.attempt.durationMillis ?: 0).milliseconds),
                note = when {
                    past.startedAfter == SmokingCategory.VAPE -> "After vaping, no tobacco timeline"
                    past.reached == null -> "Before the 20-minute point"
                    else -> "Reached the point at ${past.reached.label}"
                },
                divider = i < shown.lastIndex,
            )
        }
    }
    if (state.past.size > 5) {
        Text(
            "All ${state.past.size} are on the History tab.",
            Modifier.padding(top = Space.s),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Disclaimer(category: SmokingCategory) {
    SectionTitle("Read this honestly")
    Text(
        "Recovery differs from person to person, with how long and how much someone smoked, their age and their health. " +
            "Risks fall; they do not vanish. Quitting slows lasting damage such as COPD but does not undo it. " +
            "This is general information, not medical advice. See a doctor about symptoms that worry you.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        if (category.combustible) {
            "Sources: World Health Organization, NHS, US Centers for Disease Control and Prevention, American Cancer Society. " +
                "Where they give different times, both are shown. Checked December 2026."
        } else {
            "Source: NHS guidance on nicotine withdrawal. Checked December 2026."
        },
        Modifier.padding(top = Space.m),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
