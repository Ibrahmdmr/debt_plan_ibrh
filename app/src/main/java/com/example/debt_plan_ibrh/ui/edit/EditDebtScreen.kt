package com.example.debt_plan_ibrh.ui.edit

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.debt_plan_ibrh.model.Debt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDebtScreen(
    debt: Debt,
    onBackClick: () -> Unit,
    onDebtUpdated: (Debt) -> Unit
) {
    var title by remember { mutableStateOf(debt.title) }
    var totalAmount by remember { mutableStateOf(debt.totalAmount.toString()) }
    var monthlyAmount by remember { mutableStateOf(debt.monthlyAmount?.toString() ?: "") }
    var note by remember { mutableStateOf(debt.note ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Borcu Düzenle") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Borç Adı") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = totalAmount,
                onValueChange = { totalAmount = it },
                label = { Text("Toplam Tutar (TL)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            OutlinedTextField(
                value = monthlyAmount,
                onValueChange = { monthlyAmount = it },
                label = { Text("Aylık Hedef Ödeme (TL)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Not (opsiyonel)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 80.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val total = totalAmount.toDoubleOrNull() ?: 0.0
                    val monthly = monthlyAmount.toDoubleOrNull()

                    if (title.isNotBlank() && total > 0.0) {
                        onDebtUpdated(
                            debt.copy(
                                title = title,
                                totalAmount = total,
                                monthlyAmount = monthly,
                                note = note.ifBlank { null }
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Güncelle")
            }
        }
    }
}
