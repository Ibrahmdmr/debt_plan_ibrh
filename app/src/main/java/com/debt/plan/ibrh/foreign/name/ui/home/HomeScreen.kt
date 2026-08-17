package com.debt.plan.ibrh.foreign.name.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.debt.plan.ibrh.foreign.R
import com.debt.plan.ibrh.foreign.name.formatCurrency
import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.DebtProgress
import com.debt.plan.ibrh.foreign.name.model.DebtSummary
import com.debt.plan.ibrh.foreign.name.model.UpcomingPayment
import com.debt.plan.ibrh.foreign.name.model.filterMoneyInput
import com.debt.plan.ibrh.foreign.name.model.progress
import com.debt.plan.ibrh.foreign.name.model.sortedForDisplay
import com.debt.plan.ibrh.foreign.name.model.summary
import com.debt.plan.ibrh.foreign.name.model.toPaymentDateText
import com.debt.plan.ibrh.foreign.name.model.upcomingPayments
import com.debt.plan.ibrh.foreign.name.model.validatePaymentInput
import com.debt.plan.ibrh.foreign.name.ui.component.AppDimensions
import com.debt.plan.ibrh.foreign.name.ui.component.AppTopBar

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAddDebtClick: () -> Unit,
    onDeleteDebtClick: (Debt) -> Unit,
    onDebtClick: (Debt) -> Unit,
    onEditDebtClick: (Debt) -> Unit,
    onAddPaymentClick: (Debt, Double) -> Unit,
    onRetryClick: () -> Unit
) {
    val debts = uiState.debts
    val summary = remember(debts) { debts.summary() }
    val sortedDebts = remember(debts) { debts.sortedForDisplay() }
    val upcomingPayments = remember(debts) { debts.upcomingPayments() }
    var selectedDebtForDelete by remember { mutableStateOf<Debt?>(null) }
    var selectedDebtForPayment by remember { mutableStateOf<Debt?>(null) }
    var paymentInput by rememberSaveable { mutableStateOf("") }

    selectedDebtForDelete?.let { debt ->
        DeleteDebtDialog(
            debt = debt,
            isProcessing = uiState.isProcessing,
            onConfirm = {
                onDeleteDebtClick(debt)
                selectedDebtForDelete = null
            },
            onDismiss = { selectedDebtForDelete = null }
        )
    }

    selectedDebtForPayment?.let { debt ->
        PaymentDialog(
            debt = debt,
            paymentInput = paymentInput,
            isProcessing = uiState.isProcessing,
            onPaymentInputChange = { paymentInput = it },
            onConfirm = { amount ->
                onAddPaymentClick(debt, amount)
                paymentInput = ""
                selectedDebtForPayment = null
            },
            onDismiss = {
                paymentInput = ""
                selectedDebtForPayment = null
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(title = stringResource(R.string.my_debts))
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddDebtClick,
                content = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_debt)
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SectionSpacing)
        ) {
            SummaryCard(summary = summary)

            if (upcomingPayments.isNotEmpty()) {
                UpcomingPaymentsSection(payments = upcomingPayments)
            }

            uiState.error?.let { error ->
                ErrorCard(
                    message = stringResource(error.messageRes),
                    onRetryClick = onRetryClick
                )
            }

            when {
                uiState.isLoading -> LoadingState(modifier = Modifier.fillMaxSize())
                debts.isEmpty() -> EmptyState(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp)
                )
                else -> DebtList(
                    debts = sortedDebts,
                    deletingDebtId = uiState.deletingDebtId,
                    addingPaymentDebtId = uiState.addingPaymentDebtId,
                    isNavigationDisabled = uiState.isProcessing,
                    onOpenDetail = onDebtClick,
                    onEdit = onEditDebtClick,
                    onDelete = { selectedDebtForDelete = it },
                    onPayment = {
                        selectedDebtForPayment = it
                        paymentInput = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun UpcomingPaymentsSection(payments: List<UpcomingPayment>) {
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
                text = stringResource(R.string.upcoming_payments),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            payments.forEach { payment ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payment.debt.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = payment.date.toPaymentDateText(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatCurrency(payment.targetAmount),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtList(
    debts: List<Debt>,
    deletingDebtId: String?,
    addingPaymentDebtId: String?,
    isNavigationDisabled: Boolean,
    onOpenDetail: (Debt) -> Unit,
    onEdit: (Debt) -> Unit,
    onDelete: (Debt) -> Unit,
    onPayment: (Debt) -> Unit
) {
    val activeDebts = remember(debts) { debts.filter { !it.progress().isCompleted } }
    val closedDebts = remember(debts) { debts.filter { it.progress().isCompleted } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = AppDimensions.ScreenPadding, bottom = 96.dp)
    ) {
        if (activeDebts.isNotEmpty()) {
            item(key = "active-header") {
                SectionHeader(text = stringResource(R.string.active_debts))
            }
        }
        items(activeDebts, key = { it.id }) { debt ->
            DebtCard(
                debt = debt,
                isDeleting = deletingDebtId == debt.id,
                isAddingPayment = addingPaymentDebtId == debt.id,
                isNavigationDisabled = isNavigationDisabled,
                onOpenDetail = { onOpenDetail(debt) },
                onEdit = { onEdit(debt) },
                onDelete = { onDelete(debt) },
                onPayment = { onPayment(debt) }
            )
        }
        if (closedDebts.isNotEmpty()) {
            item(key = "closed-header") {
                SectionHeader(text = stringResource(R.string.closed_debts))
            }
        }
        items(closedDebts, key = { it.id }) { debt ->
            DebtCard(
                debt = debt,
                isDeleting = deletingDebtId == debt.id,
                isAddingPayment = addingPaymentDebtId == debt.id,
                isNavigationDisabled = isNavigationDisabled,
                onOpenDetail = { onOpenDetail(debt) },
                onEdit = { onEdit(debt) },
                onDelete = { onDelete(debt) },
                onPayment = { onPayment(debt) }
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun DeleteDebtDialog(
    debt: Debt,
    isProcessing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_debt_question)) },
        text = { Text(stringResource(R.string.delete_debt_message, debt.title)) },
        confirmButton = {
            TextButton(
                enabled = !isProcessing,
                onClick = onConfirm
            ) { Text(stringResource(R.string.yes_delete)) }
        },
        dismissButton = {
            TextButton(
                enabled = !isProcessing,
                onClick = onDismiss
            ) { Text(stringResource(R.string.no)) }
        }
    )
}

@Composable
private fun PaymentDialog(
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
    val amount = this
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        "%.2f".format(java.util.Locale.US, amount)
    }
}

@Composable
private fun SummaryCard(summary: DebtSummary) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.general_summary),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.debt_count,
                            summary.debtCount,
                            summary.debtCount
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    stringResource(R.string.percent, summary.percent),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { summary.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimensions.ProgressHeight)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
            ) {
                SummaryMetric(
                    label = stringResource(R.string.total),
                    value = formatCurrency(summary.totalDebt),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetric(
                    label = stringResource(R.string.paid),
                    value = formatCurrency(summary.totalPaid),
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDimensions.CardSpacing)
            ) {
                SummaryMetric(
                    label = stringResource(R.string.remaining),
                    value = formatCurrency(summary.totalRemaining),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetric(
                    label = stringResource(R.string.monthly_target_label),
                    value = formatCurrency(summary.totalMonthly),
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                )
            }

            summary.estimatedDebtFreeMonths?.let { months ->
                SummaryMetric(
                    label = stringResource(R.string.estimated_debt_free_label),
                    value = stringResource(R.string.estimated_months, months)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start
) {
    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment
    ) {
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
private fun DebtCard(
    debt: Debt,
    isDeleting: Boolean,
    isAddingPayment: Boolean,
    isNavigationDisabled: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPayment: () -> Unit
) {
    val debtProgress = remember(debt) { debt.progress() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isNavigationDisabled, onClick = onOpenDetail),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (debtProgress.isCompleted) {
                        Spacer(Modifier.height(6.dp))
                        CompletedBadge()
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.debt_total, formatCurrency(debtProgress.total)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(
                            R.string.debt_progress_amount,
                            formatCurrency(debtProgress.paid),
                            formatCurrency(debtProgress.total)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.debt_remaining, formatCurrency(debtProgress.remaining)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    debt.monthlyAmount?.let {
                        Text(
                            stringResource(R.string.debt_monthly, formatCurrency(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    debtProgress.estimatedMonths?.let { months ->
                        Text(
                            text = stringResource(R.string.estimated_months, months),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                DebtCardActions(
                    debtProgress = debtProgress,
                    isDeleting = isDeleting,
                    isNavigationDisabled = isNavigationDisabled,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }

            LinearProgressIndicator(
                progress = { debtProgress.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimensions.ProgressHeight)
            )

            if (!debt.note.isNullOrBlank()) {
                Text(
                    text = debt.note,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!debtProgress.isCompleted) {
                    FilledTonalButton(
                        enabled = !isAddingPayment,
                        onClick = onPayment,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.height(42.dp),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.add_payment),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.payment_finished),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtCardActions(
    debtProgress: DebtProgress,
    isDeleting: Boolean,
    isNavigationDisabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            stringResource(R.string.percent, debtProgress.percent),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row {
            IconButton(
                enabled = !isNavigationDisabled,
                onClick = onEdit,
                modifier = Modifier.size(AppDimensions.IconButtonSize)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit)
                )
            }
            IconButton(
                enabled = !isNavigationDisabled && !isDeleting,
                onClick = onDelete,
                modifier = Modifier.size(AppDimensions.IconButtonSize)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete)
                )
            }
        }
    }
}

@Composable
private fun CompletedBadge() {
    Card(
        shape = RoundedCornerShape(999.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Text(
            text = stringResource(R.string.closed),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.loading_debts),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetryClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimensions.CardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppDimensions.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Button(onClick = onRetryClick) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
