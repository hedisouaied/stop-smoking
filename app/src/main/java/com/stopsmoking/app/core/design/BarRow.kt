package com.stopsmoking.app.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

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
