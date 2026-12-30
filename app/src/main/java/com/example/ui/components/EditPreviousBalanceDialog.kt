package com.example.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.ui.screens.CurrencyInputFormatter
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryText

/**
 * Shared clean banking dialog for editing Previous Ending Balance from either
 * Home or Daily Calculation. Enforces single-decimal numeric input with live
 * comma grouping and exact minor-unit parsing.
 */
@Composable
fun EditPreviousBalanceDialog(
    currentBalanceMinor: Long,
    onSave: (rawPlainAmount: String) -> Unit,
    onDismiss: () -> Unit
) {
    var field by remember(currentBalanceMinor) {
        val raw = CurrencyInputFormatter.toRawPlain(currentBalanceMinor)
        val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
        mutableStateOf(TextFieldValue(formatted.text, TextRange(formatted.text.length)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Previous Ending Balance",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                color = ValtePrimaryText
            )
        },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { incoming ->
                    val formatted = CurrencyInputFormatter.formatInput(
                        raw = incoming.text,
                        rawCursor = incoming.selection.end
                    )
                    field = TextFieldValue(
                        text = formatted.text,
                        selection = TextRange(formatted.cursorOffset)
                    )
                },
                label = { Text("Amount (ETB)", fontFamily = ValteSansFamily) },
                prefix = {
                    Text(
                        text = "ETB ",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        color = ValteSecondaryText
                    )
                },
                textStyle = TextStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = ValtePrimaryText,
                    fontFeatureSettings = "tnum"
                ),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ValtePrimaryPurple,
                    unfocusedBorderColor = ValteDivider,
                    focusedLabelColor = ValtePrimaryPurple,
                    cursorColor = ValtePrimaryPurple
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.testTag("calc_previous_balance_dialog_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minor = CurrencyInputFormatter.parseToMinor(field.text)
                    onSave(CurrencyInputFormatter.toRawPlain(minor))
                    onDismiss()
                },
                modifier = Modifier.testTag("calc_previous_balance_dialog_save")
            ) {
                Text(
                    text = "Save",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = ValtePrimaryPurple
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    color = ValteSecondaryText
                )
            }
        }
    )
}
