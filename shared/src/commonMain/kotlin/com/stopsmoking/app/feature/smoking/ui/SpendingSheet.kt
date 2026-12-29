package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Sheet
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import com.stopsmoking.app.feature.smoking.data.SmokingSpending
import com.stopsmoking.app.feature.smoking.data.SpendingPeriod

/** Thousandths, or null when the text is not an amount. A comma works like a point; any script's digits count. */
fun parseAmount(text: String): Long? {
    val value = text.trim().replace(',', '.').map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    if (!Regex("""[0-9]{1,7}(\.[0-9]{0,3})?""").matches(value)) return null
    return value.substringBefore('.').toLong() * 1000 + value.substringAfter('.', "").padEnd(3, '0').toLong()
}

private fun amountText(thousandths: Long): String {
    val decimals = (thousandths % 1000).toString().padStart(3, '0').trimEnd('0')
    return "${thousandths / 1000}" + if (decimals.isEmpty()) "" else ".$decimals"
}

@Composable
fun SpendingSheet(
    current: List<SmokingSpending>,
    currentCurrency: String,
    onDismiss: () -> Unit,
    onSave: (List<SmokingSpending>, String) -> Unit,
) {
    val amounts = remember {
        mutableStateMapOf(*SmokingCategory.entries.map { c ->
            c to (current.firstOrNull { it.category == c }?.let { amountText(it.amountMillis) } ?: "")
        }.toTypedArray())
    }
    val periods = remember {
        mutableStateMapOf(*SmokingCategory.entries.map { c ->
            c to (current.firstOrNull { it.category == c }?.period ?: SpendingPeriod.WEEK)
        }.toTypedArray())
    }
    var currency by remember { mutableStateOf(currentCurrency) }
    val valid = currency.length in 1..5 &&
        amounts.values.all { it.isBlank() || parseAmount(it) != null }

    Sheet("What you used to spend", "Leave a field empty if it does not apply to you.", onDismiss) {
        SmokingCategory.entries.forEach { category ->
            val text = amounts.getValue(category)
            val wrong = text.isNotBlank() && parseAmount(text) == null
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                OutlinedTextField(
                    text,
                    { amounts[category] = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(category.label) },
                    suffix = { Text(currency) },
                    supportingText = if (wrong) ({ Text("Use a number with up to three decimals") }) else null,
                    isError = wrong,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SpendingPeriod.entries.forEachIndexed { i, period ->
                        SegmentedButton(
                            selected = periods[category] == period,
                            onClick = { periods[category] = period },
                            shape = SegmentedButtonDefaults.itemShape(i, SpendingPeriod.entries.size),
                        ) { CappedFontScale(1f) { Text("Per ${period.label}", maxLines = 1) } }
                    }
                }
            }
        }
        OutlinedTextField(
            currency,
            { currency = it.trim().uppercase().take(5) },
            Modifier.fillMaxWidth(),
            label = { Text("Currency") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        Button(
            {
                onSave(
                    SmokingCategory.entries.mapNotNull { c ->
                        parseAmount(amounts.getValue(c))?.takeIf { it > 0 }?.let { SmokingSpending(c, it, periods.getValue(c)) }
                    },
                    currency,
                )
            },
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            enabled = valid,
        ) { Text("Save amounts") }
    }
}
