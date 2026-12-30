package com.stopsmoking.app.core.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopsmoking.app.core.streak.StreakProgress

/**
 * The button that registers a cigarette. A quiet surface with a coral dot: easy to find, no alarm, and it
 * says that the tap can be taken back.
 */
@Composable
fun PlusOneButton(label: String, note: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.signals.reset.copy(alpha = 0.45f)),
    ) {
        Column(
            Modifier.padding(horizontal = Space.l, vertical = Space.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.size(10.dp).background(MaterialTheme.signals.reset, CircleShape))
                Text(label, style = MaterialTheme.typography.titleMedium)
            }
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Offered under the +1 button while a registration can still be taken back; [text] null hides it. */
@Composable
fun UndoRow(text: String?, onUndo: () -> Unit) {
    AnimatedVisibility(
        text != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        // Flows, so that with large text the button moves below the line instead of squeezing it.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = Space.s),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onUndo) { Text("Undo registration") }
        }
    }
}

/** The running streak: a count that turns over when it changes, with the smaller units below. */
@Composable
fun StreakNumber(streak: StreakProgress) {
    val days = streak.elapsed.inWholeDays
    val (hours, minutes) = streak.elapsed.toComponents { _, h, m, _, _ -> h to m }
    // The first day counts in hours: they matter most.
    val big = if (days == 0L) hours.toLong() else days
    val spoken = "Smoke-free for $days ${if (days == 1L) "day" else "days"}, $hours hours, $minutes minutes"
    Column(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            big,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
            },
            label = "streak",
        ) { Text("$it", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.signals.fresh) }
        Text(
            if (days == 0L) "${if (hours == 1) "HOUR" else "HOURS"} · ${minutes.padded()} MIN"
            else "${if (days == 1L) "DAY" else "DAYS"} · ${hours.padded()}H ${minutes.padded()}M",
            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.5.sp),
            color = MaterialTheme.signals.fresh,
        )
    }
}

fun Int.padded(): String = toString().padStart(2, '0')

/** How much of the way to the next badge the whole streak has covered. */
@Composable
fun NextMilestone(streak: StreakProgress, modifier: Modifier = Modifier) {
    val next = streak.next
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (next == null) "Every badge earned" else "Next: ${next.label} (+${next.xp} XP)",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Rounded down: 100% must mean reached.
            Text(
                "${(streak.fractionOfNext * 100).toInt()}%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.signals.fresh,
            )
        }
        ProgressTrack(streak.fractionOfNext, height = 10.dp)
    }
}
