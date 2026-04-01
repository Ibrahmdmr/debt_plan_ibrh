package com.debt.plan.ibrh.foreign.name.ui.home

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.debt.plan.ibrh.foreign.name.limitToMaxDigits
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import com.debt.plan.ibrh.foreign.name.model.Debt
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    debts: List<Debt>,
    onAddDebtClick: () -> Unit,
    onDeleteDebtClick: (Debt) -> Unit,
    onDebtClick: (Debt) -> Unit,
    onAddPaymentClick: (Debt, Double) -> Unit
) {
    val showDeleteDialog = remember { mutableStateOf(false) }
    val selectedDebtForDelete = remember { mutableStateOf<Debt?>(null) }

    val showPaymentDialog = remember { mutableStateOf(false) }
    val selectedDebtForPayment = remember { mutableStateOf<Debt?>(null) }
    val paymentInput = remember { mutableStateOf("") }

    val totalDebt = debts.sumOf { it.totalAmount }
    val totalPaid = debts.sumOf { it.paidAmount }
    val totalRemaining = (totalDebt - totalPaid).coerceAtLeast(0.0)
    val totalMonthly = debts.sumOf { it.monthlyAmount ?: 0.0 }
    val debtCount = debts.size

    if (showDeleteDialog.value && selectedDebtForDelete.value != null) {
        val d = selectedDebtForDelete.value!!
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog.value = false
                selectedDebtForDelete.value = null
            },
            title = { Text("Borç silinsin mi?") },
            text = { Text("“${d.title}” borcunu silmek istediğine emin misin?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDebtClick(d)
                        showDeleteDialog.value = false
                        selectedDebtForDelete.value = null
                    }
                ) { Text("Evet, Sil") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog.value = false
                        selectedDebtForDelete.value = null
                    }
                ) { Text("Hayır") }
            }
        )
    }

    if (showPaymentDialog.value && selectedDebtForPayment.value != null) {
        val d = selectedDebtForPayment.value!!
        val remaining = (d.totalAmount - d.paidAmount).coerceAtLeast(0.0)

        val inputText = paymentInput.value
        val amount = inputText.replace(",", ".").toDoubleOrNull()

        val isAmountValid = amount != null && amount > 0.0 && amount <= remaining
        val showAmountError = inputText.isNotBlank() && !isAmountValid

        AlertDialog(
            onDismissRequest = {
                showPaymentDialog.value = false
                selectedDebtForPayment.value = null
                paymentInput.value = ""
            },
            title = { Text("Ödeme Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(d.title, style = MaterialTheme.typography.titleMedium)

                    Text(
                        text = "Kalan: ₺${"%.2f".format(remaining)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = paymentInput.value,
                        onValueChange = { input ->
                            val filtered = input.filter { c ->
                                c.isDigit() || c == '.' || c == ','
                            }
                            paymentInput.value = limitToMaxDigits(filtered, 8)
                        },
                        label = { Text("Tutar") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        isError = showAmountError,
                        supportingText = {
                            val digitCount = paymentInput.value.count { it.isDigit() }

                            when {
                                remaining <= 0.0 -> {
                                    Text("Bu borç zaten kapanmış.")
                                }

                                digitCount >= 8 -> {
                                    Text("Maksimum 8 hane girilebilir.")
                                }

                                showAmountError -> {
                                    Text("Ödeme, kalan tutardan fazla olamaz.")
                                }

                                else -> {
                                    Text("Maksimum: ₺${"%.2f".format(remaining)}")
                                }
                            }
                        }
                    )

                }
            },
            confirmButton = {
                TextButton(
                    enabled = remaining > 0.0 && isAmountValid,
                    onClick = {
                        onAddPaymentClick(d, amount!!)
                        showPaymentDialog.value = false
                        selectedDebtForPayment.value = null
                        paymentInput.value = ""
                    }
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPaymentDialog.value = false
                        selectedDebtForPayment.value = null
                        paymentInput.value = ""
                    }
                ) { Text("İptal") }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Borç Planlayıcı", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddDebtClick) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Borç Ekle")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SummaryCard(
                totalDebt = totalDebt,
                totalPaid = totalPaid,
                totalRemaining = totalRemaining,
                totalMonthly = totalMonthly,
                debtCount = debtCount
            )

            if (debts.isEmpty()) {
                EmptyState(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        top = 16.dp, bottom = 96.dp
                    )
                ) {
                    items(debts, key = { it.id }) { debt ->
                        DebtCard(
                            debt = debt,
                            onEdit = { onDebtClick(debt) },
                            onDelete = {
                                selectedDebtForDelete.value = debt
                                showDeleteDialog.value = true
                            },
                            onPayment = {
                                selectedDebtForPayment.value = debt
                                paymentInput.value = ""
                                showPaymentDialog.value = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    totalDebt: Double,
    totalPaid: Double,
    totalRemaining: Double,
    totalMonthly: Double,
    debtCount: Int
) {
    val progress = if (totalDebt > 0) (totalPaid / totalDebt).toFloat().coerceIn(0f, 1f) else 0f
    val percent = (progress * 100).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Genel Özet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("$debtCount borç", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "%$percent",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Toplam", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "₺${"%.2f".format(totalDebt)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Kalan", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "₺${"%.2f".format(totalRemaining)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                "Bu ay hedef: ₺${"%.2f".format(totalMonthly)}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DebtCard(
    debt: Debt,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPayment: () -> Unit
) {
    val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0.0)
    val isCompleted = remaining <= 0.0
    val progress = if (debt.totalAmount > 0) {
        (debt.paidAmount / debt.totalAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val percent = (progress * 100).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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

                    if (isCompleted) {
                        Spacer(Modifier.height(6.dp))
                        Card(
                            shape = RoundedCornerShape(999.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Text(
                                text = "KAPANDI",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Toplam: ₺${"%.2f".format(debt.totalAmount)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    debt.monthlyAmount?.let {
                        Text(
                            "Aylık: ₺${"%.2f".format(it)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "Kalan: ₺${"%.2f".format(remaining)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "%$percent",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Düzenle")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Sil")
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )

            if (!debt.note.isNullOrBlank()) {
                Text(
                    text = debt.note.orEmpty(),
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
                if (!isCompleted) {
                    FilledTonalButton(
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
                            text = "Ödeme Ekle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = "Ödeme Bitti",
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
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Henüz kayıtlı bir borcun yok.", style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Sağ alttaki + butonuna basarak ilk borcunu ekleyebilirsin.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
