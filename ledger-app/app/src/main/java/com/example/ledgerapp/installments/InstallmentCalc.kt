package com.example.ledgerapp.installments

import com.example.ledgerapp.data.InstallmentEntity
import java.time.LocalDate

data class InstallmentRow(
    val id: String,
    val name: String,
    val category: String,
    val accountId: String,
    val installmentMinor: Long,
    val totalCount: Int,
    val paidCount: Int,
    /** The next instalment falls due this date, or null once all are paid. */
    val nextDue: LocalDate?,
    val remainingMinor: Long,
) {
    val completed: Boolean get() = paidCount >= totalCount
}

fun installmentRows(plans: List<InstallmentEntity>): List<InstallmentRow> =
    plans.map { p ->
        val left = (p.totalCount - p.paidCount).coerceAtLeast(0)
        InstallmentRow(
            id = p.id,
            name = p.name,
            category = p.category,
            accountId = p.accountId,
            installmentMinor = p.installmentMinor,
            totalCount = p.totalCount,
            paidCount = p.paidCount,
            nextDue = if (left > 0) LocalDate.parse(p.startDate).plusMonths(p.paidCount.toLong()) else null,
            remainingMinor = left * p.installmentMinor,
        )
    }
