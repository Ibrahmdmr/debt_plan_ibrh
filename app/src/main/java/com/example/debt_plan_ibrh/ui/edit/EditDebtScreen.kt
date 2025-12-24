package com.example.debt_plan_ibrh.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.debt_plan_ibrh.extensions.filterDecimalInput
import com.example.debt_plan_ibrh.model.Debt
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDebtScreen(
    debt: Debt,
    onBackClick: () -> Unit,
    onDebtUpdated: (Debt) -> Unit
) {
    var title by remember { mutableStateOf(debt.title) }
    var totalAmountText by remember { mutableStateOf(debt.totalAmount.toString()) }
    var monthlyAmountText by remember { mutableStateOf(debt.monthlyAmount?.toString() ?: "") }
    var note by remember { mutableStateOf(debt.note.orEmpty()) }

    val total = totalAmountText.toDoubleOrNull()
    val monthly = monthlyAmountText.toDoubleOrNull()

    val step = 100.0
    val isTitleValid = title.isNotBlank()

    val isTotalValid = total != null && total > 0.0 && abs(total % step) < 0.000001
    val showTotalError = totalAmountText.isNotBlank() && !isTotalValid

    val isMonthlyValid = monthlyAmountText.isBlank() ||
            (monthly != null && monthly > 0.0 && total != null && monthly <= total)

    val showMonthlyError = monthlyAmountText.isNotBlank() && !isMonthlyValid

    val isUpdateEnabled = isTitleValid && isTotalValid && isMonthlyValid

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Borcu Düzenle") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Geri")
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
                value = totalAmountText,
                onValueChange = { totalAmountText = filterDecimalInput(it) },
                label = { Text("Toplam Tutar (TL)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    if (showTotalError) {
                        Text("Toplam tutar 100 TL katı olmalı. Ör: 50.000 (50.001 olmaz)")
                    } else {
                        Text("Örnek: 50.000")
                    }
                },
                isError = showTotalError
            )

            OutlinedTextField(
                value = monthlyAmountText,
                onValueChange = { monthlyAmountText = filterDecimalInput(it) },
                label = { Text("Aylık Hedef Ödeme (TL)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    if (showMonthlyError) {
                        Text("Aylık hedef, toplam tutarı aşamaz ve 0'dan büyük olmalı.")
                    }
                },
                isError = showMonthlyError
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
                    val safeTotal = total ?: return@Button

                    val safeMonthly = monthly?.takeIf { it > 0.0 }
                    val safeNote = note.trim().ifBlank { null }

                    onDebtUpdated(
                        debt.copy(
                            title = title.trim(),
                            totalAmount = safeTotal,
                            monthlyAmount = safeMonthly,
                            note = safeNote
                        )
                    )
                },
                enabled = isUpdateEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Güncelle")
            }
        }
    }
}
