package com.debt.plan.ibrh.foreign.name.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class PaymentReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val debtId = inputData.getString(KEY_DEBT_ID).orEmpty()
        val paymentDay = inputData.getInt(KEY_PAYMENT_DAY, 0)
        if (debtId.isBlank()) return Result.success()

        applicationContext.showPaymentReminderNotification(debtId)
        if (paymentDay in 1..31) {
            PaymentReminderScheduler.scheduleNextAfterReminder(applicationContext, debtId, paymentDay)
        }
        return Result.success()
    }

    companion object {
        const val KEY_DEBT_ID = "debtId"
        const val KEY_PAYMENT_DAY = "paymentDay"
    }
}
