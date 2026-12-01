package com.example.ledgerapp.borrowers

import com.example.ledgerapp.data.BorrowerEntity
import com.example.ledgerapp.data.LoanEntity

enum class Direction(val label: String) { LENT("Lent"), BORROWED("Borrowed") }

data class BorrowerRow(
    val id: String,
    val name: String,
    val direction: Direction,
    val archived: Boolean,
    val archiveReason: String?,
    /** Money still outstanding across this person's open loans, in paise. */
    val outstanding: Long,
    val openLoans: Int,
    val nextDue: String?,
)

fun borrowerRows(borrowers: List<BorrowerEntity>, loans: List<LoanEntity>): List<BorrowerRow> =
    borrowers.map { b ->
        val open = loans.filter { it.borrowerId == b.id && it.status == "OPEN" }
        BorrowerRow(
            id = b.id,
            name = b.name,
            direction = Direction.valueOf(b.direction),
            archived = b.status == "ARCHIVED",
            archiveReason = b.archiveReason,
            outstanding = open.sumOf { it.outstandingMinor },
            openLoans = open.size,
            nextDue = open.map { it.dueDate }.filter { it.isNotBlank() }.minOrNull(),
        )
    }

/** Outstanding left after a repayment. A loan never goes below zero. */
fun repaymentOutstanding(current: Long, amount: Long): Long = (current - amount).coerceAtLeast(0L)
