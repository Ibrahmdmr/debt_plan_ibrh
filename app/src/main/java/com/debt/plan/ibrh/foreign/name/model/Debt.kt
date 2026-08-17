package com.debt.plan.ibrh.foreign.name.model

data class Debt(
    val id: String = "",
    val title: String = "",
    val totalAmount: Double = 0.0,
    val monthlyAmount: Double? = null,
    val paymentDayOfMonth: Int? = null,
    val reminderEnabled: Boolean = false,
    val note: String? = null,
    val paidAmount: Double = 0.0
)
