package com.debt.plan.ibrh.foreign.name.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private const val MIN_PAYMENT_DAY = 1
private const val MAX_PAYMENT_DAY = 31

data class UpcomingPayment(
    val debt: Debt,
    val date: LocalDate,
    val targetAmount: Double,
    val daysUntil: Long
)

fun Int?.asValidPaymentDay(): Int? {
    return this?.takeIf { it in MIN_PAYMENT_DAY..MAX_PAYMENT_DAY }
}

fun resolvePaymentDayForMonth(
    paymentDayOfMonth: Int,
    year: Int,
    month: Int
): LocalDate {
    val safeDay = paymentDayOfMonth.coerceIn(MIN_PAYMENT_DAY, MAX_PAYMENT_DAY)
    val yearMonth = YearMonth.of(year, month)
    return yearMonth.atDay(safeDay.coerceAtMost(yearMonth.lengthOfMonth()))
}

fun calculateNextPaymentDate(
    paymentDayOfMonth: Int?,
    today: LocalDate = LocalDate.now()
): LocalDate? {
    val day = paymentDayOfMonth.asValidPaymentDay() ?: return null
    val thisMonthDate = resolvePaymentDayForMonth(day, today.year, today.monthValue)
    if (!thisMonthDate.isBefore(today)) return thisMonthDate

    val nextMonth = YearMonth.from(today).plusMonths(1)
    return resolvePaymentDayForMonth(day, nextMonth.year, nextMonth.monthValue)
}

fun calculateDaysUntilPayment(
    paymentDate: LocalDate,
    today: LocalDate = LocalDate.now()
): Long = ChronoUnit.DAYS.between(today, paymentDate).coerceAtLeast(0)

fun Debt.calculateEffectiveMonthlyTarget(): Double {
    val remaining = progress().remaining
    val monthly = monthlyAmount?.toMoneyAmount() ?: return 0.0
    if (remaining <= 0.0 || monthly <= 0.0) return 0.0
    return monthly.coerceAtMost(remaining).toMoneyAmount()
}

fun Debt.upcomingPayment(today: LocalDate = LocalDate.now()): UpcomingPayment? {
    val safeDebt = sanitized()
    if (safeDebt.progress().isCompleted) return null
    val target = safeDebt.calculateEffectiveMonthlyTarget()
    if (target <= 0.0) return null
    val date = calculateNextPaymentDate(safeDebt.paymentDayOfMonth, today) ?: return null

    return UpcomingPayment(
        debt = safeDebt,
        date = date,
        targetAmount = target,
        daysUntil = calculateDaysUntilPayment(date, today)
    )
}

fun List<Debt>.upcomingPayments(
    today: LocalDate = LocalDate.now(),
    limit: Int = 3
): List<UpcomingPayment> {
    return mapNotNull { it.upcomingPayment(today) }
        .sortedWith(compareBy<UpcomingPayment> { it.date }.thenBy { it.debt.title })
        .take(limit.coerceAtLeast(0))
}
