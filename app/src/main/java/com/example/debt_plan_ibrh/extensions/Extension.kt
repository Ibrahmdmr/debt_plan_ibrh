package com.example.debt_plan_ibrh.extensions

fun filterDecimalInput(input: String): String {
    return input.filterIndexed { index, c ->
        c.isDigit() || (c == '.' && !input.take(index).contains('.'))
    }
}
