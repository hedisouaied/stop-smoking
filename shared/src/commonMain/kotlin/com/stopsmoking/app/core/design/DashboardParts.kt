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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.security.LocalAppLocked
import com.stopsmoking.app.core.streak.StreakProgress

/** Shows [text], replacing any older message. Returns true when the user chose Undo. */
suspend fun SnackbarHostState.replace(text: String, undo: Boolean = false): Boolean {
    currentSnackbarData?.dismiss()
    return showSnackbar(
        text,
        actionLabel = if (undo) "Undo" else null,
        duration = if (undo) SnackbarDuration.Long else SnackbarDuration.Short,
    ) == SnackbarResult.ActionPerformed
}

/** The big +1 button the dashboard starts with. */
@Composable
fun PlusOneButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, done: Boolean = false) {
    val haptics = LocalHapticFeedback.current
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.large,
        colors = if (done) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
    ) {
        if (!done) Text("+1", Modifier.padding(end = Space.m), style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.titleMedium)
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

/** A number that visibly turns over when it changes, with its unit beside it. */
@Composable
fun BigNumber(value: Long, unit: String, detail: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        AnimatedContent(
            value,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
            },
            label = "big number",
        ) { Text("$it", style = MaterialTheme.typography.displayLarge) }
        Column(Modifier.padding(bottom = 14.dp)) {
            Text(unit, style = MaterialTheme.typography.headlineSmall)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun StreakHero(title: String, streak: StreakProgress) {
    val days = streak.elapsed.inWholeDays
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    BigNumber(
        days,
        if (days == 1L) "day" else "days",
        streak.elapsed.toComponents { _, hours, minutes, _, _ -> "$hours h $minutes min" },
    )
    Spacer(Modifier.height(Space.m))
    val next = streak.next
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            ProgressTrack(streak.fractionToNext, height = 10.dp)
            Text(
                if (next == null) "Every milestone reached"
                else "${Format.duration(streak.remaining)} to ${Format.plural(next.days, "day")}, worth ${next.xp} XP",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BloomBadge("${next?.days ?: 365}", earned = next == null, size = 60.dp)
    }
}

data class BadgeItem(val label: String, val title: String, val detail: String, val earned: Boolean)

/** Badges, three to a row. */
@Composable
fun BadgeGrid(badges: List<BadgeItem>) {
    badges.chunked(3).forEach { row ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = Space.xl),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            row.forEach { badge ->
                Column(
                    Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BloomBadge(badge.label, badge.earned, size = 76.dp, textStyle = MaterialTheme.typography.titleLarge)
                    Text(
                        badge.title,
                        Modifier.padding(top = Space.s),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        badge.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Bottom sheet frame; stays closed behind the lock screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, note: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    if (LocalAppLocked.current) return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(
                note,
                Modifier.padding(bottom = Space.xs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

/** One tap chooses and closes; nothing else is asked. */
@Composable
fun <T> PickSheet(title: String, note: String, options: List<Pair<T, String>>, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Sheet(title, note, onDismiss) {
        options.forEach { (option, label) ->
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onPick(option)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick-$label"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    label,
                    Modifier.padding(horizontal = Space.l, vertical = 18.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
