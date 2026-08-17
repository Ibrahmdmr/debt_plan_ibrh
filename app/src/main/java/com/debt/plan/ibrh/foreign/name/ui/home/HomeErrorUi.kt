package com.debt.plan.ibrh.foreign.name.ui.home

import androidx.annotation.StringRes
import com.debt.plan.ibrh.foreign.R

@get:StringRes
val HomeError.messageRes: Int
    get() = when (this) {
        HomeError.Auth -> R.string.error_auth
        HomeError.LoadDebts -> R.string.error_load_debts
        HomeError.SaveDebt -> R.string.error_save_debt
        HomeError.DeleteDebt -> R.string.error_delete_debt
        HomeError.UpdateDebt -> R.string.error_update_debt
        HomeError.SavePayment -> R.string.error_save_payment
        HomeError.InvalidDebtTotal -> R.string.error_invalid_debt_total
        HomeError.InvalidPayment -> R.string.error_invalid_payment
    }
