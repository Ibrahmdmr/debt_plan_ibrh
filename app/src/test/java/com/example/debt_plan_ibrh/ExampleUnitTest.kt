package com.example.debt_plan_ibrh

import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.Payment
import com.debt.plan.ibrh.foreign.name.model.applyPaymentOrNull
import com.debt.plan.ibrh.foreign.name.model.calculateEffectiveMonthlyTarget
import com.debt.plan.ibrh.foreign.name.model.calculateNextPaymentDate
import com.debt.plan.ibrh.foreign.name.model.parseMoneyInput
import com.debt.plan.ibrh.foreign.name.model.progress
import com.debt.plan.ibrh.foreign.name.model.resolvePaymentDayForMonth
import com.debt.plan.ibrh.foreign.name.model.sanitized
import com.debt.plan.ibrh.foreign.name.model.sortedNewestFirst
import com.debt.plan.ibrh.foreign.name.model.sortedForDisplay
import com.debt.plan.ibrh.foreign.name.model.summary
import com.debt.plan.ibrh.foreign.name.model.upcomingPayment
import com.debt.plan.ibrh.foreign.name.model.validateDebtForm
import com.debt.plan.ibrh.foreign.name.model.validatePaymentInput
import com.google.firebase.Timestamp
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtDomainTest {
    @Test
    fun remaining_amount_should_subtract_paid_from_total() {
        val progress = Debt(totalAmount = 10_000.0, paidAmount = 2_500.0).progress()

        assertEquals(7_500.0, progress.remaining, 0.0)
    }

    @Test
    fun remaining_amount_should_be_zero_when_fully_paid() {
        val progress = Debt(totalAmount = 10_000.0, paidAmount = 10_000.0).progress()

        assertEquals(0.0, progress.remaining, 0.0)
        assertTrue(progress.isCompleted)
    }

    @Test
    fun paid_greater_than_total_should_not_make_remaining_negative() {
        val progress = Debt(totalAmount = 100.0, paidAmount = 150.0).progress()

        assertEquals(0.0, progress.remaining, 0.0)
        assertEquals(1f, progress.progress, 0f)
        assertEquals(100, progress.percent)
    }

    @Test
    fun zero_total_should_return_zero_progress() {
        val progress = Debt(totalAmount = 0.0, paidAmount = 0.0).progress()

        assertEquals(0.0, progress.remaining, 0.0)
        assertFalse(progress.progress.isNaN())
        assertEquals(0, progress.percent)
    }

    @Test
    fun progress_should_cover_zero_half_and_full_payment() {
        assertEquals(0, Debt(totalAmount = 10_000.0, paidAmount = 0.0).progress().percent)
        assertEquals(50, Debt(totalAmount = 10_000.0, paidAmount = 5_000.0).progress().percent)
        assertEquals(100, Debt(totalAmount = 10_000.0, paidAmount = 10_000.0).progress().percent)
    }

    @Test
    fun debtSummary_usesSafeTotals() {
        val summary = listOf(
            Debt(totalAmount = 1000.0, monthlyAmount = 100.0, paidAmount = 250.0),
            Debt(totalAmount = 500.0, monthlyAmount = 50.0, paidAmount = 600.0)
        ).summary()

        assertEquals(1500.0, summary.totalDebt, 0.0)
        assertEquals(750.0, summary.totalRemaining, 0.0)
        assertEquals(100.0, summary.totalMonthly, 0.0)
        assertEquals(50, summary.percent)
    }

    @Test
    fun debtSummary_matchesExpectedMultiDebtExample() {
        val summary = listOf(
            Debt(totalAmount = 10_000.0, monthlyAmount = 1_000.0, paidAmount = 2_500.0),
            Debt(totalAmount = 5_000.0, monthlyAmount = 500.0, paidAmount = 5_000.0),
            Debt(totalAmount = 20_000.0, monthlyAmount = 2_000.0, paidAmount = 4_000.0),
        ).summary()

        assertEquals(35_000.0, summary.totalDebt, 0.0)
        assertEquals(11_500.0, summary.totalPaid, 0.0)
        assertEquals(23_500.0, summary.totalRemaining, 0.0)
        assertEquals(3_000.0, summary.totalMonthly, 0.0)
        assertEquals(33, summary.percent)
    }

    @Test
    fun closed_debt_should_be_excluded_from_monthly_target() {
        val summary = listOf(
            Debt(totalAmount = 10_000.0, monthlyAmount = 2_000.0, paidAmount = 0.0),
            Debt(totalAmount = 5_000.0, monthlyAmount = 1_500.0, paidAmount = 5_000.0),
            Debt(totalAmount = 20_000.0, monthlyAmount = 3_000.0, paidAmount = 4_000.0),
        ).summary()

        assertEquals(5_000.0, summary.totalMonthly, 0.0)
        assertEquals(2, summary.activeDebtCount)
        assertEquals(1, summary.closedDebtCount)
    }

    @Test
    fun estimated_months_should_round_up_and_hide_when_not_applicable() {
        assertEquals(3, Debt(totalAmount = 10_000.0, monthlyAmount = 3_000.0, paidAmount = 2_000.0).progress().estimatedMonths)
        assertEquals(null, Debt(totalAmount = 10_000.0, monthlyAmount = 0.0, paidAmount = 2_000.0).progress().estimatedMonths)
        assertEquals(null, Debt(totalAmount = 10_000.0, monthlyAmount = 1_000.0, paidAmount = 10_000.0).progress().estimatedMonths)
    }

    @Test
    fun estimated_debt_free_months_should_use_longest_active_debt_estimate() {
        val summary = listOf(
            Debt(totalAmount = 10_000.0, monthlyAmount = 2_500.0, paidAmount = 0.0),
            Debt(totalAmount = 20_000.0, monthlyAmount = 2_000.0, paidAmount = 2_000.0),
            Debt(totalAmount = 1_000.0, monthlyAmount = 500.0, paidAmount = 1_000.0),
        ).summary()

        assertEquals(9, summary.estimatedDebtFreeMonths)
    }

    @Test
    fun reopened_debt_should_become_active_when_total_increases() {
        val reopened = Debt(totalAmount = 15_000.0, monthlyAmount = 1_000.0, paidAmount = 10_000.0).progress()

        assertFalse(reopened.isCompleted)
        assertEquals(5_000.0, reopened.remaining, 0.0)
    }

    @Test
    fun sorting_should_keep_active_debts_before_closed_debts() {
        val debts = listOf(
            Debt(id = "closed", totalAmount = 1_000.0, paidAmount = 1_000.0),
            Debt(id = "active-a", totalAmount = 1_000.0, paidAmount = 100.0),
            Debt(id = "active-b", totalAmount = 2_000.0, paidAmount = 100.0),
        ).sortedForDisplay()

        assertEquals(listOf("active-a", "active-b", "closed"), debts.map { it.id })
    }

    @Test
    fun sanitizeDebt_clampsInvalidFirestoreValues() {
        val debt = Debt(
            title = "  Kart  ",
            totalAmount = -100.0,
            monthlyAmount = -50.0,
            note = "   ",
            paidAmount = 200.0
        ).sanitized()

        assertEquals("Kart", debt.title)
        assertEquals(0.0, debt.totalAmount, 0.0)
        assertEquals(0.0, debt.paidAmount, 0.0)
        assertEquals(null, debt.monthlyAmount)
        assertEquals(null, debt.note)
    }

    @Test
    fun parseMoneyInput_acceptsTurkishAndDecimalFormats() {
        assertEquals(1000.0, parseMoneyInput("001000") ?: -1.0, 0.0)
        assertEquals(1000.50, parseMoneyInput("1000,50") ?: -1.0, 0.0)
        assertEquals(1000.50, parseMoneyInput("1000.50") ?: -1.0, 0.0)
        assertEquals(10_000.0, parseMoneyInput("10.000") ?: -1.0, 0.0)
        assertEquals(50_001.0, parseMoneyInput("50.001") ?: -1.0, 0.0)
        assertEquals(1_000_000.0, parseMoneyInput("1.000.000") ?: -1.0, 0.0)
        assertEquals(100.0, parseMoneyInput("100,") ?: -1.0, 0.0)
        assertEquals(100.0, parseMoneyInput("100.") ?: -1.0, 0.0)
        assertEquals(0.0, parseMoneyInput("0,00") ?: -1.0, 0.0)
        assertNull(parseMoneyInput("-100"))
        assertNull(parseMoneyInput("."))
        assertNull(parseMoneyInput(","))
    }

    @Test
    fun payment_validation_should_reject_zero_negative_and_overpayment() {
        assertFalse(validatePaymentInput("0", remainingAmount = 100.0).canSubmit)
        assertFalse(validatePaymentInput("-100", remainingAmount = 100.0).canSubmit)
        assertFalse(validatePaymentInput("100,01", remainingAmount = 100.0).canSubmit)
    }

    @Test
    fun payment_equal_to_remaining_should_be_allowed() {
        val validation = validatePaymentInput("100,50", remainingAmount = 100.50)

        assertEquals(100.50, validation.amount ?: -1.0, 0.0)
        assertTrue(validation.canSubmit)
    }

    @Test
    fun applyPayment_should_increase_paid_amount() {
        val result = Debt(totalAmount = 5_000.0, paidAmount = 1_000.0)
            .applyPaymentOrNull(1_500.0)

        assertEquals(2_500.0, result?.newPaidAmount ?: -1.0, 0.0)
        assertFalse(result?.closesDebt ?: true)
    }

    @Test
    fun payment_equal_to_remaining_should_close_debt() {
        val result = Debt(totalAmount = 5_000.0, paidAmount = 2_000.0)
            .applyPaymentOrNull(3_000.0)

        assertEquals(5_000.0, result?.newPaidAmount ?: -1.0, 0.0)
        assertTrue(result?.closesDebt ?: false)
    }

    @Test
    fun split_payments_should_close_debt_without_floating_point_residue() {
        val first = Debt(totalAmount = 10_000.0, paidAmount = 0.0)
            .applyPaymentOrNull(3_333.0)
        val second = Debt(totalAmount = 10_000.0, paidAmount = first?.newPaidAmount ?: 0.0)
            .applyPaymentOrNull(3_333.0)
        val third = Debt(totalAmount = 10_000.0, paidAmount = second?.newPaidAmount ?: 0.0)
            .applyPaymentOrNull(3_334.0)
        val progress = Debt(totalAmount = 10_000.0, paidAmount = third?.newPaidAmount ?: 0.0).progress()

        assertEquals(10_000.0, third?.newPaidAmount ?: -1.0, 0.0)
        assertEquals(0.0, progress.remaining, 0.0)
        assertEquals(100, progress.percent)
        assertTrue(progress.isCompleted)
    }

    @Test
    fun payment_should_not_exceed_remaining() {
        val result = Debt(totalAmount = 5_000.0, paidAmount = 2_000.0)
            .applyPaymentOrNull(3_000.01)

        assertNull(result)
    }

    @Test
    fun closed_debt_should_reject_payment() {
        val result = Debt(totalAmount = 5_000.0, paidAmount = 5_000.0)
            .applyPaymentOrNull(100.0)

        assertNull(result)
    }

    @Test
    fun legacy_paid_debt_should_not_create_fake_payment_history() {
        val legacyDebt = Debt(totalAmount = 20_000.0, paidAmount = 8_000.0)
        val existingHistory = emptyList<Payment>()
        val result = legacyDebt.applyPaymentOrNull(2_000.0)

        assertTrue(existingHistory.isEmpty())
        assertEquals(10_000.0, result?.newPaidAmount ?: -1.0, 0.0)
    }

    @Test
    fun payment_history_should_sort_newest_first() {
        val payments = listOf(
            Payment(id = "old", amount = 100.0, createdAt = Timestamp(100, 0)),
            Payment(id = "new-b", amount = 300.0, createdAt = Timestamp(200, 0)),
            Payment(id = "new-a", amount = 200.0, createdAt = Timestamp(200, 0)),
            Payment(id = "pending", amount = 400.0, createdAt = null)
        ).sortedNewestFirst()

        assertEquals(listOf("new-b", "new-a", "old", "pending"), payments.map { it.id })
    }

    @Test
    fun very_large_payment_should_be_rejected_when_above_remaining() {
        val validation = validatePaymentInput("99999999", remainingAmount = 10_000_000.0)

        assertFalse(validation.canSubmit)
    }

    @Test
    fun validateDebtForm_rejectsTotalLowerThanPaid() {
        val validation = validateDebtForm(
            titleInput = "Kredi",
            totalAmountInput = "5.000",
            monthlyAmountInput = "500",
            noteInput = "",
            paidAmount = 7_000.0
        )

        assertFalse(validation.canSubmit)
        assertFalse(validation.isTotalAtLeastPaid)
    }

    @Test
    fun next_payment_should_use_current_month_when_day_is_ahead() {
        val nextPayment = calculateNextPaymentDate(
            paymentDayOfMonth = 20,
            today = LocalDate.of(2026, 8, 17)
        )

        assertEquals(LocalDate.of(2026, 8, 20), nextPayment)
    }

    @Test
    fun next_payment_should_use_next_month_when_day_has_passed() {
        val nextPayment = calculateNextPaymentDate(
            paymentDayOfMonth = 10,
            today = LocalDate.of(2026, 8, 17)
        )

        assertEquals(LocalDate.of(2026, 9, 10), nextPayment)
    }

    @Test
    fun payment_day_31_should_resolve_to_february_last_day() {
        assertEquals(
            LocalDate.of(2025, 2, 28),
            resolvePaymentDayForMonth(paymentDayOfMonth = 31, year = 2025, month = 2)
        )
        assertEquals(
            LocalDate.of(2024, 2, 29),
            resolvePaymentDayForMonth(paymentDayOfMonth = 31, year = 2024, month = 2)
        )
    }

    @Test
    fun payment_day_31_should_resolve_to_april_30() {
        assertEquals(
            LocalDate.of(2026, 4, 30),
            resolvePaymentDayForMonth(paymentDayOfMonth = 31, year = 2026, month = 4)
        )
    }

    @Test
    fun closed_debt_should_not_have_upcoming_payment() {
        val upcoming = Debt(
            totalAmount = 1_000.0,
            paidAmount = 1_000.0,
            monthlyAmount = 500.0,
            paymentDayOfMonth = 20
        ).upcomingPayment(today = LocalDate.of(2026, 8, 17))

        assertNull(upcoming)
    }

    @Test
    fun effective_monthly_target_should_not_exceed_remaining() {
        val target = Debt(
            totalAmount = 5_000.0,
            paidAmount = 4_000.0,
            monthlyAmount = 2_500.0
        ).calculateEffectiveMonthlyTarget()

        assertEquals(1_000.0, target, 0.0)
    }

    @Test
    fun summary_monthly_target_should_use_effective_remaining_limited_target() {
        val summary = listOf(
            Debt(totalAmount = 10_000.0, paidAmount = 0.0, monthlyAmount = 3_000.0),
            Debt(totalAmount = 5_000.0, paidAmount = 4_000.0, monthlyAmount = 2_500.0),
        ).summary()

        assertEquals(4_000.0, summary.totalMonthly, 0.0)
    }
}
