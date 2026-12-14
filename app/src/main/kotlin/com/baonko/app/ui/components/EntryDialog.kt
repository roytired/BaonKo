package com.baonko.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * Reusable dialog for adding baon (isAddition = true)
 * or deducting a purchase (isAddition = false) using Amount + Note.
 */
@Composable
fun EntryDialog(
    isAddition: Boolean,
    currencyLabel: String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var showAmountError by remember { mutableStateOf(false) }

    val title = if (isAddition) "Add Baon" else "Deduct Purchase"
    val notePlaceholder = if (isAddition) {
        "e.g. Allowance from Mom"
    } else {
        "e.g. Soda, Lunch, Jeepney fare"
    }
    val defaultNote = if (isAddition) "Baon Added" else "Purchase"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        // Allow digits and at most one decimal point
                        if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) {
                            amountText = input
                            showAmountError = false
                        }
                    },
                    label = { Text("Amount ($currencyLabel)") },
                    placeholder = { Text("e.g. 20") },
                    singleLine = true,
                    isError = showAmountError,
                    supportingText = if (showAmountError) {
                        { Text("Please enter an amount greater than 0") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note") },
                    placeholder = { Text(notePlaceholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmount = amountText.toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        showAmountError = true
                    } else {
                        val cleanedNote = noteText.trim().ifEmpty { defaultNote }
                        onSave(parsedAmount, cleanedNote)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
