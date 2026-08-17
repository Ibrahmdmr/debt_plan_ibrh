package com.debt.plan.ibrh.foreign.name.model

import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.ceil

private const val CENTS = 100.0
private const val MONEY_EPSILON = 0.005

enum class DebtStatus {
    Active,
    Closed
}

data class DebtProgress(
    val total: Double,
    val paid: Double,
    val remaining: Double,
    val progress: Float,
    val percent: Int,
    val isCompleted: Boolean,
    val status: DebtStatus,
    val estimatedMonths: Int?
)

data class DebtSummary(
    val totalDebt: Double,
    val totalPaid: Double,
    val totalRemaining: Double,
    val totalMonthly: Double,
    val debtCount: Int,
    val activeDebtCount: Int,
    val closedDebtCount: Int,
    val progress: Float,
    val percent: Int,
    val estimatedDebtFreeMonths: Int?
)

fun Double.toMoneyAmount(): Double {
    if (!isFinite() || this <= MONEY_EPSILON) return 0.0
    return (this * CENTS).roundToLong() / CENTS
}

fun Debt.progress(): DebtProgress {
    return sanitized().progressFromSanitizedDebt()
}

private fun Debt.progressFromSanitizedDebt(): DebtProgress {
    val total = totalAmount
    val paid = paidAmount
    val remaining = (total - paid).toMoneyAmount()
    val progress = if (total > 0.0) (paid / total).toFloat().coerceIn(0f, 1f) else 0f
    val isCompleted = remaining <= 0.0
    val estimatedMonths = estimatedMonthsToClose(remaining)

    return DebtProgress(
        total = total,
        paid = paid,
        remaining = remaining,
        progress = progress,
        percent = (progress * 100).roundToInt().coerceIn(0, 100),
        isCompleted = isCompleted,
        status = if (isCompleted) DebtStatus.Closed else DebtStatus.Active,
        estimatedMonths = estimatedMonths
    )
}

fun Debt.sanitized(): Debt {
    val safeTotal = totalAmount.coerceAtLeast(0.0).toMoneyAmount()
    val safePaid = paidAmount.coerceAtLeast(0.0).coerceAtMost(safeTotal).toMoneyAmount()
    val safeMonthly = monthlyAmount
        ?.coerceAtLeast(0.0)
        ?.toMoneyAmount()
        ?.takeIf { it > 0.0 }

    return copy(
        title = title.trim(),
        totalAmount = safeTotal,
        monthlyAmount = safeMonthly,
        paymentDayOfMonth = paymentDayOfMonth.asValidPaymentDay(),
        reminderEnabled = reminderEnabled && paymentDayOfMonth.asValidPaymentDay() != null,
        note = note?.trim()?.ifBlank { null },
        paidAmount = safePaid
    )
}

fun List<Debt>.summary(): DebtSummary {
    val debts = map { it.sanitized() }
    val progressByDebt = debts.map { it.progressFromSanitizedDebt() }
    val totalDebt = debts.sumOf { it.totalAmount }.toMoneyAmount()
    val totalPaid = debts.sumOf { it.paidAmount }.toMoneyAmount()
    val totalRemaining = (totalDebt - totalPaid).toMoneyAmount()
    val activeProgress = progressByDebt.filter { !it.isCompleted }
    val totalMonthly = debts.zip(progressByDebt)
        .filter { (_, progress) -> !progress.isCompleted }
        .sumOf { (debt, _) -> debt.calculateEffectiveMonthlyTarget() }
        .toMoneyAmount()
    val progress = if (totalDebt > 0.0) {
        (totalPaid / totalDebt).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    return DebtSummary(
        totalDebt = totalDebt,
        totalPaid = totalPaid,
        totalRemaining = totalRemaining,
        totalMonthly = totalMonthly,
        debtCount = debts.size,
        activeDebtCount = activeProgress.size,
        closedDebtCount = progressByDebt.count { it.isCompleted },
        progress = progress,
        percent = (progress * 100).roundToInt().coerceIn(0, 100),
        estimatedDebtFreeMonths = activeProgress.mapNotNull { it.estimatedMonths }.maxOrNull()
    )
}

fun List<Debt>.sortedForDisplay(): List<Debt> {
    val debtsWithProgress = map { debt ->
        val sanitized = debt.sanitized()
        sanitized to sanitized.progressFromSanitizedDebt()
    }
    return debtsWithProgress.filter { (_, progress) -> !progress.isCompleted }.map { it.first } +
        debtsWithProgress.filter { (_, progress) -> progress.isCompleted }.map { it.first }
}

private fun Debt.estimatedMonthsToClose(remaining: Double): Int? {
    val monthly = monthlyAmount?.toMoneyAmount() ?: return null
    if (remaining <= 0.0 || monthly <= 0.0) return null
    return ceil(remaining / monthly).toInt().coerceAtLeast(1)
}
