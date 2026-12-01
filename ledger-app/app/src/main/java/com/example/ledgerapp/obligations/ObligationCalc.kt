package com.example.ledgerapp.obligations

import java.time.LocalDate

enum class Cadence(val months: Long?, val label: String) {
    ONCE(null, "One time"),
    MONTHLY(1, "Monthly"),
    QUARTERLY(3, "Quarterly"),
    YEARLY(12, "Yearly"),
}

data class ObligationDraft(
    val title: String,
    val category: String,
    val amountText: String,
    val cadence: Cadence,
    val dueDate: LocalDate,
    val accountId: String,
    /** Set when editing an existing obligation; null for a new one. */
    val id: String? = null,
    val createdAt: Long? = null,
)

/** Next due date after a payment or a skip. Null for a one-time obligation, which then closes. */
fun nextDueAfter(due: LocalDate, cadence: Cadence): LocalDate? = cadence.months?.let { due.plusMonths(it) }
