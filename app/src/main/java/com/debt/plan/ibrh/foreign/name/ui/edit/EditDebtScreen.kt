package com.debt.plan.ibrh.foreign.name.ui.edit

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.debt.plan.ibrh.foreign.R
import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.progress
import com.debt.plan.ibrh.foreign.name.model.validateDebtForm
import com.debt.plan.ibrh.foreign.name.ui.component.AppDimensions
import com.debt.plan.ibrh.foreign.name.ui.component.AppTopBar
import com.debt.plan.ibrh.foreign.name.ui.component.DebtFormContent

@Composable
fun EditDebtScreen(
    debt: Debt,
    isSaving: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onDebtUpdated: (Debt) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable(debt.id) { mutableStateOf(debt.title) }
    var totalAmountText by rememberSaveable(debt.id) { mutableStateOf(debt.totalAmount.toString()) }
    var monthlyAmountText by rememberSaveable(debt.id) { mutableStateOf(debt.monthlyAmount?.toString() ?: "") }
    var paymentDayOfMonth by rememberSaveable(debt.id) { mutableStateOf(debt.paymentDayOfMonth) }
    var reminderEnabled by rememberSaveable(debt.id) { mutableStateOf(debt.reminderEnabled) }
    var note by rememberSaveable(debt.id) { mutableStateOf(debt.note.orEmpty()) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }
    val paidAmount = debt.progress().paid
    val validation = validateDebtForm(
        titleInput = title,
        totalAmountInput = totalAmountText,
        monthlyAmountInput = monthlyAmountText,
        noteInput = note,
        paidAmount = paidAmount,
        paymentDayOfMonth = paymentDayOfMonth
    )

    fun updateReminderPreference(enabled: Boolean) {
        if (!enabled) {
            reminderEnabled = false
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            reminderEnabled = true
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.edit_debt),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = AppDimensions.ScreenPadding)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SectionSpacing)
        ) {
            Spacer(Modifier.height(6.dp))

            DebtFormContent(
                title = title,
                totalAmountText = totalAmountText,
                monthlyAmountText = monthlyAmountText,
                note = note,
                validation = validation,
                submitText = stringResource(if (isSaving) R.string.saving else R.string.update),
                isSaving = isSaving,
                errorMessage = errorMessage,
                paidAmount = paidAmount,
                paymentDayOfMonth = paymentDayOfMonth,
                reminderEnabled = reminderEnabled,
                onTitleChange = { title = it },
                onTotalAmountChange = { totalAmountText = it },
                onMonthlyAmountChange = { monthlyAmountText = it },
                onPaymentDayChange = {
                    paymentDayOfMonth = it
                    if (it == null) reminderEnabled = false
                },
                onReminderEnabledChange = { enabled -> updateReminderPreference(enabled) },
                onNoteChange = { note = it },
                onSubmit = {
                    val safeTotal = validation.totalAmount ?: return@DebtFormContent
                    onDebtUpdated(
                        debt.copy(
                            title = validation.title,
                            totalAmount = safeTotal,
                            monthlyAmount = validation.monthlyAmount,
                            paymentDayOfMonth = paymentDayOfMonth,
                            reminderEnabled = reminderEnabled && paymentDayOfMonth != null,
                            note = validation.note
                        )
                    )
                }
            )

            Spacer(Modifier.height(18.dp))
        }
    }
}
