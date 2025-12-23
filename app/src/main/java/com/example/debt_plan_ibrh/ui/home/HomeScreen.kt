package com.example.debt_plan_ibrh.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.debt_plan_ibrh.model.Debt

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
    val selectedDebtForPay = remember { mutableStateOf<Debt?>(null) }
    val paymentInput = remember { mutableStateOf("") }

    val totalDebt = debts.sumOf { it.totalAmount }
    val totalMonthly = debts.sumOf { it.monthlyAmount ?: 0.0 }
    val debtCount = debts.size

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Borç Planlayıcı",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddDebtClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Borç Ekle"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SummaryCard(
                totalDebt = totalDebt,
                totalMonthly = totalMonthly,
                debtCount = debtCount
            )

            if (debts.isEmpty()) {
                EmptyState(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 32.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(debts, key = { it.id }) { debt ->
                        DebtItem(
                            debt = debt,
                            onEditClick = { onDebtClick(debt) },
                            onDeleteClick = {
                                selectedDebtForDelete.value = debt
                                showDeleteDialog.value = true
                            },
                            onPayClick = {
                                selectedDebtForPay.value = debt
                                paymentInput.value = ""
                                showPaymentDialog.value = true
                            }
                        )
                    }
                }
            }
        }
    }

    val debtToDelete = selectedDebtForDelete.value
    if (showDeleteDialog.value && debtToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog.value = false
                selectedDebtForDelete.value = null
            },
            title = { Text("Borç silinsin mi?") },
            text = { Text("“${debtToDelete.title}” borcunu silmek istediğine emin misin?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDebtClick(debtToDelete)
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

    val debtToPay = selectedDebtForPay.value
    if (showPaymentDialog.value && debtToPay != null) {
        AlertDialog(
            onDismissRequest = {
                showPaymentDialog.value = false
                selectedDebtForPay.value = null
            },
            title = { Text("Ödeme Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("“${debtToPay.title}” için ödeme tutarını gir:")
                    OutlinedTextField(
                        value = paymentInput.value,
                        onValueChange = { paymentInput.value = it },
                        label = { Text("Tutar (TL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = paymentInput.value.toDoubleOrNull()
                        if (amount != null && amount > 0) {
                            onAddPaymentClick(debtToPay, amount)
                            showPaymentDialog.value = false
                            selectedDebtForPay.value = null
                        }
                    }
                ) { Text("Ekle") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPaymentDialog.value = false
                        selectedDebtForPay.value = null
                    }
                ) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
fun SummaryCard(
    totalDebt: Double,
    totalMonthly: Double,
    debtCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Genel Özet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Toplam Borç: ₺${"%.2f".format(totalDebt)}",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Aylık Ödeme Toplamı: ₺${"%.2f".format(totalMonthly)}",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Borç Sayısı: $debtCount",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun EmptyState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Henüz kayıtlı bir borcun yok.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Sağ alttaki + butonuna basarak ilk borcunu ekleyebilirsin.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun DebtItem(
    debt: Debt,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit,
    onPayClick: () -> Unit
) {
    val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0.0)
    val progress =
        if (debt.totalAmount > 0) (debt.paidAmount / debt.totalAmount).toFloat() else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = debt.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Toplam: ₺${"%.2f".format(debt.totalAmount)}",
                    style = MaterialTheme.typography.bodyMedium
                )

                debt.monthlyAmount?.let {
                    Text(
                        text = "Aylık: ₺${"%.2f".format(it)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    text = "Kalan: ₺${"%.2f".format(remaining)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!debt.note.isNullOrBlank()) {
                    Text(
                        text = debt.note,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Düzenle"
                    )
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Sil"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onPayClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Ödeme")
                }
            }
        }
    }
}
