package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.settings.DAILY_LIMIT_MAX

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LimitSheet(current: Int?, onSave: (Int?) -> Unit, onDismiss: () -> Unit) {
    val t = LocalStrings.current
    var value by rememberSaveable { mutableIntStateOf(current ?: 10) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Text(t.limitTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                t.limitText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton({ value-- }, enabled = value > 0) {
                    Icon(Icons.Rounded.Remove, t.oneFewer)
                }
                Text(
                    "$value",
                    Modifier.widthIn(min = 120.dp),
                    style = MaterialTheme.typography.displayMedium,
                    textAlign = TextAlign.Center,
                )
                FilledTonalIconButton({ value++ }, enabled = value < DAILY_LIMIT_MAX) {
                    Icon(Icons.Rounded.Add, t.oneMore)
                }
            }
            Button(
                { onSave(value) },
                Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text(t.saveLimit) }
            if (current != null) TextButton({ onSave(null) }) { Text(t.removeLimit) }
        }
    }
}
