package com.debt.plan.ibrh.foreign.name.reminder

import android.annotation.SuppressLint
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.debt.plan.ibrh.foreign.R
import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.calculateNextPaymentDate
import com.debt.plan.ibrh.foreign.name.model.progress
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

const val REMINDER_HOUR = 9
const val REMINDER_MINUTE = 0
const val PAYMENT_REMINDER_CHANNEL_ID = "payment_reminders"

object PaymentReminderScheduler {
    fun sync(context: Context, debt: Debt) {
        val safeDebt = debt
        if (!safeDebt.reminderEnabled || safeDebt.paymentDayOfMonth == null || safeDebt.progress().isCompleted) {
            cancel(context, safeDebt.id)
            return
        }

        schedule(context, safeDebt)
    }

    fun schedule(context: Context, debt: Debt) {
        if (!canPostNotifications(context) || debt.id.isBlank()) return

        val paymentDay = debt.paymentDayOfMonth ?: return
        val delayMillis = reminderDelayMillis(paymentDay) ?: return
        val request = OneTimeWorkRequestBuilder<PaymentReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    PaymentReminderWorker.KEY_DEBT_ID to debt.id,
                    PaymentReminderWorker.KEY_PAYMENT_DAY to paymentDay
                )
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(workName(debt.id), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, debtId: String) {
        if (debtId.isBlank()) return
        WorkManager.getInstance(context).cancelUniqueWork(workName(debtId))
    }

    fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun workName(debtId: String): String = "debt_payment_reminder_$debtId"

    fun scheduleNextAfterReminder(context: Context, debtId: String, paymentDayOfMonth: Int) {
        if (!canPostNotifications(context) || debtId.isBlank()) return

        val now = LocalDateTime.now().plusDays(1)
        val delayMillis = reminderDelayMillis(paymentDayOfMonth, now) ?: return
        val request = OneTimeWorkRequestBuilder<PaymentReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    PaymentReminderWorker.KEY_DEBT_ID to debtId,
                    PaymentReminderWorker.KEY_PAYMENT_DAY to paymentDayOfMonth
                )
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(workName(debtId), ExistingWorkPolicy.REPLACE, request)
    }

    private fun reminderDelayMillis(
        paymentDayOfMonth: Int?,
        now: LocalDateTime = LocalDateTime.now()
    ): Long? {
        val nextDate = calculateNextPaymentDate(paymentDayOfMonth, now.toLocalDate()) ?: return null
        val nextReminderAt = nextDate.atTime(LocalTime.of(REMINDER_HOUR, REMINDER_MINUTE))
        val reminderAt = if (nextReminderAt.isAfter(now)) {
            nextReminderAt
        } else {
            val nextMonthDate = calculateNextPaymentDate(paymentDayOfMonth, now.toLocalDate().plusMonths(1))
                ?: return null
            nextMonthDate.atTime(LocalTime.of(REMINDER_HOUR, REMINDER_MINUTE))
        }
        return Duration.between(now, reminderAt).toMillis().coerceAtLeast(TimeUnit.MINUTES.toMillis(15))
    }
}

fun Context.ensurePaymentReminderChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

    val channel = NotificationChannel(
        PAYMENT_REMINDER_CHANNEL_ID,
        getString(R.string.payment_reminder_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
        description = getString(R.string.payment_reminder_channel_description)
        lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
    }

    getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

@SuppressLint("MissingPermission")
fun Context.showPaymentReminderNotification(debtId: String) {
    if (!PaymentReminderScheduler.canPostNotifications(this)) return

    ensurePaymentReminderChannel()
    val builder = NotificationCompat.Builder(this, PAYMENT_REMINDER_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(getString(R.string.payment_reminder_title))
        .setContentText(getString(R.string.payment_reminder_private_text))
        .setStyle(
            NotificationCompat.BigTextStyle()
                .bigText(getString(R.string.payment_reminder_private_text))
        )
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setAutoCancel(true)

    paymentReminderIntent()?.let(builder::setContentIntent)

    runCatching {
        NotificationManagerCompat.from(this)
            .notify(debtId.hashCode(), builder.build())
    }
}

private fun Context.paymentReminderIntent(): PendingIntent? {
    val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    } ?: return null

    return PendingIntent.getActivity(
        this,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
