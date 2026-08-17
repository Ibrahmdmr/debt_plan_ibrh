package com.debt.plan.ibrh.foreign.name.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.debt.plan.ibrh.foreign.R
import com.debt.plan.ibrh.foreign.name.formatCurrency
import com.debt.plan.ibrh.foreign.name.model.DebtFormValidation
import com.debt.plan.ibrh.foreign.name.model.MAX_NOTE_LENGTH
import com.debt.plan.ibrh.foreign.name.model.MAX_TITLE_LENGTH
import com.debt.plan.ibrh.foreign.name.model.MAX_TOTAL_AMOUNT
import com.debt.plan.ibrh.foreign.name.model.MIN_MONTHLY_AMOUNT
import com.debt.plan.ibrh.foreign.name.model.MIN_TOTAL_AMOUNT
import com.debt.plan.ibrh.foreign.name.model.filterMoneyInput
import com.debt.plan.ibrh.foreign.name.model.parseMoneyInput

@Composable
fun DebtFormContent(
    title: String,
    totalAmountText: String,
    monthlyAmountText: String,
    note: String,
    validation: DebtFormValidation,
    submitText: String,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    paidAmount: Double? = null,
    paymentDayOfMonth: Int? = null,
    reminderEnabled: Boolean = false,
    onTitleChange: (String) -> Unit,
    onTotalAmountChange: (String) -> Unit,
    onMonthlyAmountChange: (String) -> Unit,
    onPaymentDayChange: (Int?) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onNoteChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val totalAmount = validation.totalAmount
    val showTotalError = totalAmountText.isNotBlank() && !validation.isTotalValid
    val showMonthlyError = monthlyAmountText.isNotBlank() && !validation.isMonthlyValid

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimensions.CardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= MAX_TITLE_LENGTH) onTitleChange(it) },
                label = { Text(stringResource(R.string.debt_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                supportingText = { Text(stringResource(R.string.title_counter, title.length)) }
            )

            OutlinedTextField(
                value = totalAmountText,
                onValueChange = { input ->
                    val filtered = filterMoneyInput(input)
                    val value = parseMoneyInput(filtered)
                    if (value == null || value <= MAX_TOTAL_AMOUNT) {
                        onTotalAmountChange(filtered)
                    }
                },
                label = { Text(stringResource(R.string.total_amount_tl)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                isError = showTotalError,
                supportingText = {
                    Text(totalAmountSupportingText(totalAmountText, totalAmount, validation, paidAmount))
                }
            )

            OutlinedTextField(
                value = monthlyAmountText,
                onValueChange = { onMonthlyAmountChange(filterMoneyInput(it)) },
                label = { Text(stringResource(R.string.monthly_target_payment_tl)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                isError = showMonthlyError,
                supportingText = {
                    if (showMonthlyError) {
                        val maxText = totalAmount?.let(::formatCurrency)
                            ?: stringResource(R.string.total_amount_tl)
                        Text(
                            stringResource(
                                R.string.monthly_range_error,
                                formatCurrency(MIN_MONTHLY_AMOUNT),
                                maxText
                            )
                        )
                    }
                }
            )

            PaymentDaySelector(
                selectedDay = paymentDayOfMonth,
                onSelectedDayChange = onPaymentDayChange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.payment_reminder),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(
                            if (paymentDayOfMonth == null) {
                                R.string.payment_reminder_needs_day
                            } else {
                                R.string.payment_reminder_time
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderEnabled && paymentDayOfMonth != null,
                    enabled = paymentDayOfMonth != null,
                    onCheckedChange = onReminderEnabledChange
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= MAX_NOTE_LENGTH) onNoteChange(it) },
                label = { Text(stringResource(R.string.optional_note)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                supportingText = { Text(stringResource(R.string.note_counter, note.length)) }
            )
        }
    }

    errorMessage?.let { message ->
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth()
        )
    }

    PrimaryButton(
        text = submitText,
        enabled = validation.canSubmit,
        isLoading = isSaving,
        onClick = onSubmit
    )
}

@Composable
private fun PaymentDaySelector(
    selectedDay: Int?,
    onSelectedDayChange: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.payment_day),
            style = MaterialTheme.typography.bodyLarge
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
        ) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = selectedDay?.let { stringResource(R.string.payment_day_value, it) }
                        ?: stringResource(R.string.payment_day_not_selected)
                )
            }
            OutlinedButton(onClick = { onSelectedDayChange(null) }) {
                Text(stringResource(R.string.clear))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            (1..31).forEach { day ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.payment_day_value, day)) },
                    onClick = {
                        onSelectedDayChange(day)
                        expanded = false
                    }
                )
            }
        }
        Text(
            text = stringResource(R.string.payment_day_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun totalAmountSupportingText(
    totalAmountText: String,
    totalAmount: Double?,
    validation: DebtFormValidation,
    paidAmount: Double?
): String = when {
    totalAmountText.isBlank() -> stringResource(R.string.amount_example)
    totalAmount == null -> stringResource(R.string.invalid_amount)
    totalAmount < MIN_TOTAL_AMOUNT -> stringResource(R.string.minimum_amount, formatCurrency(MIN_TOTAL_AMOUNT))
    totalAmount > MAX_TOTAL_AMOUNT -> stringResource(R.string.maximum_amount, formatCurrency(MAX_TOTAL_AMOUNT))
    !validation.isTotalStepValid -> stringResource(R.string.total_step_error)
    !validation.isTotalAtLeastPaid && paidAmount != null -> stringResource(
        R.string.total_less_than_paid_error,
        formatCurrency(paidAmount)
    )
    else -> stringResource(
        R.string.total_range,
        formatCurrency(MIN_TOTAL_AMOUNT),
        formatCurrency(MAX_TOTAL_AMOUNT)
    )
}
