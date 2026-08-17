package com.debt.plan.ibrh.foreign.name.model

import kotlin.math.abs

const val MAX_MONEY_DIGITS = 8
const val MAX_TITLE_LENGTH = 25
const val MAX_NOTE_LENGTH = 75
const val MIN_TOTAL_AMOUNT = 100.0
const val MAX_TOTAL_AMOUNT = 10_000_000.0
const val MIN_MONTHLY_AMOUNT = 50.0
const val TOTAL_AMOUNT_STEP = 100.0

private const val STEP_EPSILON = 0.000001
private const val MAX_FRACTION_DIGITS = 2

data class DebtFormValidation(
    val title: String,
    val totalAmount: Double?,
    val monthlyAmount: Double?,
    val note: String?,
    val isTitleValid: Boolean,
    val isTotalInRange: Boolean,
    val isTotalStepValid: Boolean,
    val isTotalAtLeastPaid: Boolean,
    val isMonthlyValid: Boolean,
    val isPaymentDayValid: Boolean
) {
    val isTotalValid: Boolean = totalAmount != null &&
        isTotalInRange &&
        isTotalStepValid &&
        isTotalAtLeastPaid
    val canSubmit: Boolean = isTitleValid && isTotalValid && isMonthlyValid && isPaymentDayValid
}

data class PaymentValidation(
    val amount: Double?,
    val isPositive: Boolean,
    val isWithinRemaining: Boolean
) {
    val canSubmit: Boolean = amount != null && isPositive && isWithinRemaining
}

fun validateDebtForm(
    titleInput: String,
    totalAmountInput: String,
    monthlyAmountInput: String,
    noteInput: String,
    paidAmount: Double = 0.0,
    paymentDayOfMonth: Int? = null
): DebtFormValidation {
    val title = titleInput.trim().take(MAX_TITLE_LENGTH)
    val total = parseMoneyInput(totalAmountInput)
    val monthly = parseMoneyInput(monthlyAmountInput)
    val note = noteInput.trim().take(MAX_NOTE_LENGTH).ifBlank { null }
    val safePaid = paidAmount.coerceAtLeast(0.0).toMoneyAmount()

    return DebtFormValidation(
        title = title,
        totalAmount = total,
        monthlyAmount = monthly?.takeIf { it > 0.0 },
        note = note,
        isTitleValid = title.isNotBlank(),
        isTotalInRange = total != null && total in MIN_TOTAL_AMOUNT..MAX_TOTAL_AMOUNT,
        isTotalStepValid = total != null && abs(total % TOTAL_AMOUNT_STEP) < STEP_EPSILON,
        isTotalAtLeastPaid = total != null && total >= safePaid,
        isMonthlyValid = monthlyAmountInput.isBlank() || (
            monthly != null &&
                monthly >= MIN_MONTHLY_AMOUNT &&
                total != null &&
                monthly <= total
            ),
        isPaymentDayValid = paymentDayOfMonth == null || paymentDayOfMonth.asValidPaymentDay() != null
    )
}

fun filterMoneyInput(input: String, maxDigits: Int = MAX_MONEY_DIGITS): String {
    var digits = 0
    val result = StringBuilder()

    input.forEach { char ->
        when {
            char.isDigit() && digits < maxDigits + MAX_FRACTION_DIGITS -> {
                result.append(char)
                digits++
            }
            (char == '.' || char == ',') && result.isNotEmpty() -> {
                result.append(char)
            }
        }
    }

    return result.toString()
}

fun parseMoneyInput(input: String): Double? {
    val normalized = normalizeMoneyInput(input) ?: return null
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }?.toMoneyAmount()
}

fun validatePaymentInput(
    amountInput: String,
    remainingAmount: Double
): PaymentValidation {
    val amount = parseMoneyInput(amountInput)
    val remaining = remainingAmount.toMoneyAmount()

    return PaymentValidation(
        amount = amount,
        isPositive = amount != null && amount > 0.0,
        isWithinRemaining = amount != null && amount <= remaining
    )
}

private fun normalizeMoneyInput(input: String): String? {
    if (input.trim().contains('-')) return null

    val value = input.trim().filter { it.isDigit() || it == '.' || it == ',' }
    if (value.isBlank() || value.none { it.isDigit() }) return null

    val lastSeparatorIndex = value.indexOfLast { it == '.' || it == ',' }
    if (lastSeparatorIndex < 0) return value

    val separator = value[lastSeparatorIndex]
    val before = value.substring(0, lastSeparatorIndex)
    val after = value.substring(lastSeparatorIndex + 1)
    val allSeparators = value.count { it == '.' || it == ',' }
    val hasMixedSeparators = value.contains('.') && value.contains(',')
    val isGroupingOnly = !hasMixedSeparators &&
        allSeparators > 0 &&
        after.length == 3 &&
        value.split(separator).allIndexed { index, part ->
            part.isNotEmpty() && (index == 0 || part.length == 3)
        }

    return if (isGroupingOnly) {
        value.filter { it.isDigit() }
    } else {
        before.filter { it.isDigit() } + "." + after.filter { it.isDigit() }.take(MAX_FRACTION_DIGITS)
    }
}

private inline fun <T> List<T>.allIndexed(predicate: (Int, T) -> Boolean): Boolean {
    forEachIndexed { index, item ->
        if (!predicate(index, item)) return false
    }
    return true
}
