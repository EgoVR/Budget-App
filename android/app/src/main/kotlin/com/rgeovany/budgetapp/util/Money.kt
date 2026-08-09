package com.rgeovany.budgetapp.util

import java.text.NumberFormat
import java.util.Locale

/** Formats minor currency units (cents) as e.g. "$1,234.56". */
fun Long.centsToCurrencyString(locale: Locale = Locale.US): String {
    val formatter = NumberFormat.getCurrencyInstance(locale)
    return formatter.format(this / 100.0)
}

/** Formats a whole-dollar Double (e.g. an account balance) as e.g. "$1,234.56". */
fun Double.toCurrencyString(locale: Locale = Locale.US): String =
    NumberFormat.getCurrencyInstance(locale).format(this)
