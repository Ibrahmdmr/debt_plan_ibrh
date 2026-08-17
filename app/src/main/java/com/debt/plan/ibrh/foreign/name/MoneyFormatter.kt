package com.debt.plan.ibrh.foreign.name

import java.text.NumberFormat
import java.util.Locale

private val turkishCurrencyFormatter: NumberFormat
    get() = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("tr-TR")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }

fun formatCurrency(amount: Double): String = turkishCurrencyFormatter.format(amount)
