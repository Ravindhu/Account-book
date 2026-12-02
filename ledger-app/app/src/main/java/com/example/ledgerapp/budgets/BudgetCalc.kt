package com.example.ledgerapp.budgets

import com.example.ledgerapp.data.BudgetEntity
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.ui.categoryName
import com.example.ledgerapp.ui.inrMinor
import java.time.LocalDate
import java.time.YearMonth

data class BudgetRow(val category: String, val limitMinor: Long, val spentMinor: Long) {
    val leftMinor: Long get() = limitMinor - spentMinor
    val percent: Int get() = if (limitMinor <= 0L) 0 else Math.round(spentMinor * 100.0 / limitMinor).toInt()
    val fraction: Float get() = (spentMinor.toDouble() / limitMinor.coerceAtLeast(1L)).toFloat()
}

/** Spending this month per budgeted category, read from the ledger's expense entries (INR). */
fun budgetRows(budgets: List<BudgetEntity>, entries: List<EntryRow>, month: YearMonth): List<BudgetRow> {
    val expenses = entries.filter { it.kind == "EXPENSE" && YearMonth.from(LocalDate.parse(it.date)) == month }
    return budgets.sortedBy { it.category }.map { budget ->
        val spent = expenses
            .filter { categoryName(it.categoryRef.orEmpty(), it.kind) == budget.category }
            .sumOf { it.inrMinor }
        BudgetRow(budget.category, budget.limitMinor, spent)
    }
}
