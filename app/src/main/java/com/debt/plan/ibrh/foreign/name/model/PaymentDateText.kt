package com.debt.plan.ibrh.foreign.name.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TurkishDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("tr-TR"))

private val TurkishDateWithYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR"))

fun LocalDate.toPaymentDateText(today: LocalDate = LocalDate.now()): String {
    return when (val days = calculateDaysUntilPayment(this, today)) {
        0L -> "Bugün"
        1L -> "Yarın"
        in 2L..3L -> "$days gün sonra"
        else -> if (year == today.year) {
            format(TurkishDateFormatter)
        } else {
            format(TurkishDateWithYearFormatter)
        }
    }
}
