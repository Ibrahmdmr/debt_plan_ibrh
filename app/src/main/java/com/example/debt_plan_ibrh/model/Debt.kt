package com.example.debt_plan_ibrh.model

data class Debt(
    val id: String = "",
    val title: String = "",
    val totalAmount: Double = 0.0,
    val monthlyAmount: Double? = null,
    val note: String? = null,
    val paidAmount: Double = 0.0,
    val createdAt: Long = 0L
)
