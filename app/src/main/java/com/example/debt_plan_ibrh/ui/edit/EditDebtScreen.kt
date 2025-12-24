package com.example.debt_plan_ibrh.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.debt_plan_ibrh.extensions.filterDecimalInput
import com.example.debt_plan_ibrh.extensions.limitToMaxDigits
import com.example.debt_plan_ibrh.model.Debt
import kotlin.math.abs

private const val MIN_TOTAL = 100.0
private const val MAX_TOTAL = 10_000_000.0
private const val MIN_MONTHLY = 50.0
private const val STEP_TOTAL = 100.0
private const val EPS = 0.000001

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

    val isTitleValid = title.isNotBlank()

    val isTotalInRange = total != null && total in MIN_TOTAL..MAX_TOTAL
    val isTotalStepValid = total != null && abs(total % STEP_TOTAL) < EPS
    val isTotalValid = isTotalInRange && isTotalStepValid
    val showTotalError = totalAmountText.isNotBlank() && !isTotalValid

    val isMonthlyValid = monthlyAmountText.isBlank() || (
            monthly != null &&
                    monthly >= MIN_MONTHLY &&
                    total != null &&
                    monthly <= total
            )
    val showMonthlyError = monthlyAmountText.isNotBlank() && !isMonthlyValid

    val isUpdateEnabled = isTitleValid && isTotalValid && isMonthlyValid

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Borcu Düzenle") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 25) title = it },
                        label = { Text("Borç Adı") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = { Text("${title.length}/25") }
                    )

                    OutlinedTextField(
                        value = totalAmountText,
                        onValueChange = { input ->
                            val filtered = limitToMaxDigits(filterDecimalInput(input), 8)
                            val value = filtered.toDoubleOrNull()
                            if (value == null || value <= MAX_TOTAL) {
                                totalAmountText = filtered
                            }
                        },
                        label = { Text("Toplam Tutar (TL)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = showTotalError,
                        supportingText = {
                            when {
                                totalAmountText.isBlank() ->
                                    Text("Örnek: 50.000")

                                total == null ->
                                    Text("Geçerli bir tutar gir.")

                                total < MIN_TOTAL ->
                                    Text("Minimum: ₺${"%.0f".format(MIN_TOTAL)}")

                                total > MAX_TOTAL ->
                                    Text("Maksimum: ₺${"%.0f".format(MAX_TOTAL)}")

                                !isTotalStepValid ->
                                    Text("Toplam tutar 100 TL katı olmalı. (50.001 olmaz)")

                                else ->
                                    Text(
                                        "Aralık: ₺${"%.0f".format(MIN_TOTAL)} – ₺${
                                            "%.0f".format(
                                                MAX_TOTAL
                                            )
                                        }"
                                    )
                            }
                        }
                    )

                    OutlinedTextField(
                        value = monthlyAmountText,
                        onValueChange = { monthlyAmountText = limitToMaxDigits(filterDecimalInput(it), 8) },
                        label = { Text("Aylık Hedef Ödeme (TL)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = showMonthlyError,
                        supportingText = {
                            if (showMonthlyError) {
                                val maxText =
                                    total?.let { "₺${"%.2f".format(it)}" } ?: "toplam tutar"
                                Text("Aylık hedef ₺${"%.0f".format(MIN_MONTHLY)} – $maxText arasında olmalı.")
                            }
                        }
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 75) note = it },
                        label = { Text("Not (opsiyonel)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        supportingText = { Text("${note.length}/75") }
                    )
                }
            }

            Button(
                onClick = {
                    val safeTotal = total ?: return@Button
                    val safeMonthly = monthly?.takeIf { it > 0.0 }
                    val safeNote = note.trim().take(75).ifBlank { null }
                    val safeTitle = title.trim().take(25)

                    onDebtUpdated(
                        debt.copy(
                            title = safeTitle,
                            totalAmount = safeTotal,
                            monthlyAmount = safeMonthly,
                            note = safeNote
                        )
                    )
                },
                enabled = isUpdateEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Güncelle", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
