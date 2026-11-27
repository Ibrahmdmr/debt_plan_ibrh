package com.debt.plan.ibrh.foreign.name.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.debt.plan.ibrh.foreign.R
import com.debt.plan.ibrh.foreign.name.formatCurrency
import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.Payment
import com.debt.plan.ibrh.foreign.name.model.calculateEffectiveMonthlyTarget
import com.debt.plan.ibrh.foreign.name.model.calculateNextPaymentDate
import com.debt.plan.ibrh.foreign.name.model.filterMoneyInput
import com.debt.plan.ibrh.foreign.name.model.progress
import com.debt.plan.ibrh.foreign.name.model.toPaymentDateText
import com.debt.plan.ibrh.foreign.name.model.toMoneyAmount
import com.debt.plan.ibrh.foreign.name.model.validatePaymentInput
import com.debt.plan.ibrh.foreign.name.ui.component.AppDimensions
import com.debt.plan.ibrh.foreign.name.ui.component.AppTopBar
import com.debt.plan.ibrh.foreign.name.ui.home.PaymentHistoryUiState
import java.text.DateFormat
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

@Composable
fun DebtDetailScreen(
    debt: Debt,
    paymentHistoryState: PaymentHistoryUiState,
    isProcessing: Boolean,
    isAddingPayment: Boolean,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAddPaymentClick: (Double) -> Unit
) {
    val progress = remember(debt) { debt.progress() }
    var showPaymentDialog by rememberSaveable(debt.id) { mutableStateOf(false) }
    var paymentInput by rememberSaveable(debt.id) { mutableStateOf("") }

    if (showPaymentDialog) {
        AddPaymentDialog(
            debt = debt,
            paymentInput = paymentInput,
            isProcessing = isProcessing,
            onPaymentInputChange = { paymentInput = it },
            onConfirm = { amount ->
                onAddPaymentClick(amount)
                paymentInput = ""
                showPaymentDialog = false
            },
            onDismiss = {
                paymentInput = ""
                showPaymentDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = debt.title,
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SectionSpacing)
        ) {
            item {
                DetailSummaryCard(debt = debt)
            }

            item {
                MonthlyPlanCard(
                    debt = debt,
                    payments = paymentHistoryState.payments
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
                ) {
                    if (!progress.isCompleted) {
                        FilledTonalButton(
                            enabled = !isAddingPayment && !isProcessing,
                            onClick = { showPaymentDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.add_payment))
                        }
                    }
                    IconButton(
                        enabled = !isProcessing,
                        onClick = onEditClick
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(
                        enabled = !isProcessing,
                        onClick = onDeleteClick
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.payment_history),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            when {
                paymentHistoryState.isLoading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                paymentHistoryState.hasError -> item {
                    Text(
                        text = stringResource(R.string.payment_history_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                paymentHistoryState.payments.isEmpty() -> item {
                    val emptyText = if (progress.paid > 0.0) {
                        R.string.payment_history_legacy_empty
                    } else {
                        R.string.payment_history_empty
                    }
                    Text(
                        text = stringResource(emptyText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> items(paymentHistoryState.payments, key = { it.id }) { payment ->
                    PaymentHistoryItem(payment = payment)
                }
            }
        }
    }
}

@Composable
private fun MonthlyPlanCard(
    debt: Debt,
    payments: List<Payment>
) {
    val progress = remember(debt) { debt.progress() }
    val monthlyTarget = remember(debt) { debt.calculateEffectiveMonthlyTarget() }
    val nextPaymentDate = remember(debt) { calculateNextPaymentDate(debt.paymentDayOfMonth) }
    val thisMonthPaid = remember(payments) { payments.thisMonthPaidAmount() }
    val monthlyProgress = if (monthlyTarget > 0.0) {
        (thisMonthPaid / monthlyTarget).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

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
            Text(
                text = stringResource(R.string.monthly_plan),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            DetailPlanRow(
                label = stringResource(R.string.next_payment),
                value = when {
                    progress.isCompleted -> stringResource(R.string.closed)
                    nextPaymentDate != null -> nextPaymentDate.toPaymentDateText()
                    else -> stringResource(R.string.payment_day_not_selected)
                }
            )
            DetailPlanRow(
                label = stringResource(R.string.this_month_target),
                value = if (monthlyTarget > 0.0) formatCurrency(monthlyTarget) else "-"
            )
            if (payments.isNotEmpty()) {
                DetailPlanRow(
                    label = stringResource(R.string.this_month_paid),
                    value = formatCurrency(thisMonthPaid)
                )
                LinearProgressIndicator(
                    progress = { monthlyProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AppDimensions.ProgressHeight)
                )
            }
        }
    }
}

@Composable
private fun DetailPlanRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun DebtNotFoundScreen(
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.debt_detail),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(AppDimensions.ScreenPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.debt_not_found),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun DebtDetailLoadingScreen(
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.debt_detail),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(AppDimensions.ScreenPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.loading_debts),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun DetailSummaryCard(debt: Debt) {
    val progress = remember(debt) { debt.progress() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimensions.CardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
        ) {
            Text(
                text = stringResource(R.string.remaining_debt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
            )
            Text(
                text = formatCurrency(progress.remaining),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = { progress.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimensions.ProgressHeight)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
            ) {
                DetailMetric(
                    label = stringResource(R.string.total),
                    value = formatCurrency(progress.total),
                    modifier = Modifier.weight(1f)
                )
                DetailMetric(
                    label = stringResource(R.string.paid),
                    value = formatCurrency(progress.paid),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
            ) {
                DetailMetric(
                    label = stringResource(R.string.monthly_target_label),
                    value = debt.monthlyAmount?.let(::formatCurrency) ?: "-",
                    modifier = Modifier.weight(1f)
                )
                DetailMetric(
                    label = stringResource(R.string.percent, progress.percent),
                    value = if (progress.isCompleted) {
                        stringResource(R.string.closed)
                    } else {
                        progress.estimatedMonths?.let { stringResource(R.string.estimated_months, it) } ?: "-"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (!debt.note.isNullOrBlank()) {
                Text(
                    text = debt.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DetailMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaymentHistoryItem(payment: Payment) {
    val dateFormatter = remember {
        DateFormat.getDateInstance(DateFormat.LONG, Locale.forLanguageTag("tr-TR"))
    }
    val dateText = payment.createdAt?.toDate()?.let(dateFormatter::format)
        ?: stringResource(R.string.payment_date_pending)
    val accessibilityText = stringResource(
        R.string.payment_history_item_accessibility,
        dateText,
        formatCurrency(payment.amount)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityText }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatCurrency(payment.amount),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AddPaymentDialog(
    debt: Debt,
    paymentInput: String,
    isProcessing: Boolean,
    onPaymentInputChange: (String) -> Unit,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val debtProgress = remember(debt) { debt.progress() }
    val monthlyQuickAmount = remember(debt, debtProgress.remaining) {
        debt.monthlyAmount
            ?.coerceAtMost(debtProgress.remaining)
            ?.takeIf { it > 0.0 }
    }
    val paymentValidation = remember(paymentInput, debtProgress.remaining) {
        validatePaymentInput(paymentInput, debtProgress.remaining)
    }
    val amount = paymentValidation.amount
    val digitCount = paymentInput.count { it.isDigit() }
    val isAmountValid = paymentValidation.canSubmit
    val showAmountError = paymentInput.isNotBlank() && !isAmountValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_payment)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(debt.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.payment_remaining,
                        formatCurrency(debtProgress.remaining)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = paymentInput,
                    onValueChange = { onPaymentInputChange(filterMoneyInput(it)) },
                    label = { Text(stringResource(R.string.payment_amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    isError = showAmountError,
                    supportingText = {
                        Text(
                            when {
                                debtProgress.isCompleted -> stringResource(R.string.payment_already_closed)
                                digitCount >= 8 -> stringResource(R.string.payment_too_many_digits)
                                showAmountError -> stringResource(R.string.payment_invalid)
                                else -> stringResource(
                                    R.string.payment_max,
                                    formatCurrency(debtProgress.remaining)
                                )
                            }
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
                ) {
                    TextButton(onClick = { onPaymentInputChange(debtProgress.remaining.toInputText()) }) {
                        Text(stringResource(R.string.pay_all))
                    }
                    monthlyQuickAmount?.let { amount ->
                        TextButton(onClick = { onPaymentInputChange(amount.toInputText()) }) {
                            Text(stringResource(R.string.use_monthly_target))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isProcessing && !debtProgress.isCompleted && isAmountValid,
                onClick = { amount?.let(onConfirm) }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(
                enabled = !isProcessing,
                onClick = onDismiss
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

private fun Double.toInputText(): String {
    return if (this % 1.0 == 0.0) {
        toLong().toString()
    } else {
        "%.2f".format(Locale.US, this)
    }
}

private fun List<Payment>.thisMonthPaidAmount(): Double {
    val currentMonth = YearMonth.now()
    val zoneId = ZoneId.systemDefault()
    return filter { payment ->
        val date = payment.createdAt?.toDate()
            ?.toInstant()
            ?.atZone(zoneId)
            ?.toLocalDate()
        date != null && YearMonth.from(date) == currentMonth
    }.sumOf { it.amount }.toMoneyAmount()
}
