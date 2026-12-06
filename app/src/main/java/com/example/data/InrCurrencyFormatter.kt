package com.example.data

import kotlin.math.abs

const val CURRENCY_CODE_INR = "INR"
const val CURRENCY_SYMBOL_INR = "₹"

/**
 * Formats an integer rupee amount using the Indian numbering system (e.g. ₹1,999, ₹1,25,000, ₹10,00,000).
 * Locale-independent so INR grouping is guaranteed on every Android device.
 */
fun formatInr(amount: Long): String {
    val negative = amount < 0L
    val digits = abs(amount).toString()
    val formatted = if (digits.length <= 3) {
        digits
    } else {
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val groupedRemaining = remaining
            .reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        "$groupedRemaining,$lastThree"
    }
    return if (negative) "-$CURRENCY_SYMBOL_INR$formatted" else "$CURRENCY_SYMBOL_INR$formatted"
}

fun formatInrStarting(amount: Long): String =
    if (amount <= 0L) "Custom Quote (INR)" else "Starting from ${formatInr(amount)}"
