package com.example.ledgerapp.roundup

import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.ui.inrMinor
import java.time.LocalDate
import java.time.YearMonth

data class RoundupMonth(val month: YearMonth, val expenseMinor: Long, val roundupMinor: Long, val entries: Int)

/** The amount added to reach the next multiple of [unitRupees], in paise. Zero when the unit is off. */
fun roundupOf(amountMinor: Long, unitRupees: Int): Long {
    if (unitRupees <= 0) return 0L
    val unit = unitRupees * 100L
    val remainder = amountMinor % unit
    return if (remainder == 0L) 0L else unit - remainder
}

/** Expense entries grouped by month, newest month first. */
fun roundupByMonth(entries: List<EntryRow>, unitRupees: Int): List<RoundupMonth> =
    entries.filter { it.kind == "EXPENSE" }
        .groupBy { YearMonth.from(LocalDate.parse(it.date)) }
        .map { (month, rows) ->
            RoundupMonth(
                month = month,
                expenseMinor = rows.sumOf { it.inrMinor },
                roundupMinor = rows.sumOf { roundupOf(it.inrMinor, unitRupees) },
                entries = rows.size,
            )
        }
        .sortedByDescending { it.month }
