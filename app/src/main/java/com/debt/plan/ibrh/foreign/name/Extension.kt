package com.debt.plan.ibrh.foreign.name

import kotlin.text.iterator

fun filterDecimalInput(input: String): String {
    return input.filterIndexed { index, c ->
        c.isDigit() || (c == '.' && !input.take(index).contains('.'))
    }
}

fun limitToMaxDigits(input: String, maxDigits: Int = 8): String {
    val digitsCount = input.count { it.isDigit() }
    if (digitsCount <= maxDigits) return input

    var keptDigits = 0
    val sb = StringBuilder()
    for (ch in input) {
        when {
            ch.isDigit() -> {
                if (keptDigits < maxDigits) {
                    sb.append(ch)
                    keptDigits++
                }
            }
            ch == '.' || ch == ',' -> sb.append(ch)
        }
    }
    return sb.toString()
}
