package com.baonko.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baonko.app.model.MAX_NOTE_LENGTH
import com.baonko.app.model.parseEntryAmount
import com.baonko.app.model.sanitizeAmountInput
import com.baonko.app.model.takeSafeChars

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
    var amountText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    var showAmountError by rememberSaveable { mutableStateOf(false) }
    var hasSaved by remember { mutableStateOf(false) }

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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val sanitized = sanitizeAmountInput(input)
                        if (sanitized != null) {
                            amountText = sanitized
                            showAmountError = false
                        }
                    },
                    label = {
                        Text(
                            text = "Amount ($currencyLabel)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    placeholder = { Text("e.g. 20") },
                    singleLine = true,
                    isError = showAmountError,
                    supportingText = if (showAmountError) {
                        { Text("Enter an amount between 0.01 and 999,999,999.99") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { updated ->
                        noteText = takeSafeChars(
                            updated
                                .replace('\r', ' ')
                                .replace('\n', ' '),
                            MAX_NOTE_LENGTH
                        )
                    },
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
                enabled = !hasSaved,
                onClick = {
                    if (hasSaved) return@Button
                    val parsedAmount = parseEntryAmount(amountText)
                    if (parsedAmount == null) {
                        showAmountError = true
                    } else {
                        hasSaved = true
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
