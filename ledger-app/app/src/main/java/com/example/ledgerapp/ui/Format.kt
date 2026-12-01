package com.example.ledgerapp.ui

import kotlin.math.abs

/** Formats paise as Indian-grouped rupees, for example 1,23,456.00. */
fun formatInr(minor: Long): String {
    val negative = minor < 0
    val absolute = abs(minor)
    val rupees = (absolute / 100).toString()
    val paise = (absolute % 100).toString().padStart(2, '0')
    val grouped = if (rupees.length <= 3) {
        rupees
    } else {
        var rest = rupees.dropLast(3)
        val groups = StringBuilder()
        while (rest.length > 2) {
            groups.insert(0, "," + rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        rest + groups.toString() + "," + rupees.takeLast(3)
    }
    return (if (negative) "-" else "") + "₹" + grouped + "." + paise
}

/** Converts a USD (or other foreign) minor amount to INR paise using the rate typed on the entry. */
fun toInrMinor(minor: Long, currency: String, rate: String?): Long {
    if (currency == "INR") return minor
    if (rate == null) return 0L
    return java.math.BigDecimal.valueOf(minor)
        .multiply(java.math.BigDecimal(rate))
        .setScale(0, java.math.RoundingMode.HALF_EVEN)
        .toLong()
}
