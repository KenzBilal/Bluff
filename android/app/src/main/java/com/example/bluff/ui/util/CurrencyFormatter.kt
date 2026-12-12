package com.example.bluff.ui.util

fun Long.toDisplayAmount(): String {
    val sign = if (this < 0) "-" else ""
    val absVal = kotlin.math.abs(this)
    val rupees = absVal / 100
    val paise = absVal % 100
    return if (paise == 0L) "${sign}₹${"%,d".format(rupees)}"
    else "${sign}₹${"%,d".format(rupees)}.${"%02d".format(paise)}"
}

fun Long.toRupeesDisplay(): String {
    val sign = if (this < 0) "-" else ""
    val rupees = kotlin.math.abs(this) / 100
    return "${sign}₹${"%,d".format(rupees)}"
}
