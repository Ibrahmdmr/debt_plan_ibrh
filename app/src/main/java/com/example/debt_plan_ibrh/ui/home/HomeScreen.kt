package com.example.debt_plan_ibrh.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.debt_plan_ibrh.model.Debt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    debts: List<Debt>,
    onAddDebtClick: () -> Unit,
    onDeleteDebtClick: (Debt) -> Unit,
    onDebtClick: (Debt) -> Unit
) {
    val totalDebt = debts.sumOf { it.totalAmount }
    val totalMonthly = debts.sumOf { it.monthlyAmount ?: 0.0 }
    val debtCount = debts.size
    val showDeleteDialog = remember { mutableStateOf(false) }
    val selectedDebt = remember { mutableStateOf<Debt?>(null) }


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

        if (showDeleteDialog.value && selectedDebt.value != null) {
            AlertDialog(
                onDismissRequest = {
                    showDeleteDialog.value = false
                    selectedDebt.value = null
                },
                title = { Text("Borç silinsin mi?") },
                text = { Text("“${selectedDebt.value!!.title}” borcunu silmek istediğine emin misin?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteDebtClick(selectedDebt.value!!)
                            showDeleteDialog.value = false
                            selectedDebt.value = null
                        }
                    ) { Text("Evet, Sil") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog.value = false
                            selectedDebt.value = null
                        }
                    ) { Text("Hayır") }
                }
            )
        }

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
                                selectedDebt.value = debt
                                showDeleteDialog.value = true
                            }
                        )


                    }
                }
            }
        }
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
    onEditClick: () -> Unit
) {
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
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        text = "Aylık Ödeme: ₺${"%.2f".format(it)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!debt.note.isNullOrBlank()) {
                    Text(
                        text = debt.note,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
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
            }

        }
    }
}
