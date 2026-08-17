package com.debt.plan.ibrh.foreign.name.model

import com.google.firebase.Timestamp

data class Payment(
    val id: String = "",
    val amount: Double = 0.0,
    val createdAt: Timestamp? = null
)

data class PaymentApplyResult(
    val newPaidAmount: Double,
    val closesDebt: Boolean
)

fun Debt.applyPaymentOrNull(amount: Double): PaymentApplyResult? {
    val safeDebt = sanitized()
    val payment = amount.toMoneyAmount()
    val remaining = safeDebt.progress().remaining

    if (payment <= 0.0 || remaining <= 0.0 || payment > remaining) return null

    val newPaid = (safeDebt.paidAmount + payment)
        .coerceAtMost(safeDebt.totalAmount)
        .toMoneyAmount()

    return PaymentApplyResult(
        newPaidAmount = newPaid,
        closesDebt = newPaid >= safeDebt.totalAmount
    )
}

fun List<Payment>.sortedNewestFirst(): List<Payment> {
    return sortedWith(
        compareByDescending<Payment> { it.createdAt?.seconds ?: Long.MIN_VALUE }
            .thenByDescending { it.createdAt?.nanoseconds ?: Int.MIN_VALUE }
            .thenByDescending { it.id }
    )
}
