package com.example.ledger.core.ledger

import com.example.ledger.core.model.Money
import java.time.LocalDate

enum class Side { DEBIT, CREDIT }

/** One line of a transaction. Amount is always positive; the side gives the direction. */
data class Posting(val accountRef: String, val side: Side, val amount: Money) {
    init {
        require(amount.minor > 0) { "Posting amount must be positive" }
    }
}

/**
 * Immutable, balanced transaction (DATA_MODEL.md: LedgerTransaction + Posting).
 * Balanced means: for each currency, total debits equal total credits.
 */
data class LedgerTransaction(
    val id: String,
    val date: LocalDate,
    val postings: List<Posting>,
    val reversalOf: String? = null,
) {
    init {
        require(id.isNotBlank()) { "Transaction id required" }
        require(postings.size >= 2) { "A transaction needs at least two postings" }
        val byCurrency = postings.groupBy { it.amount.currency }
        for ((currency, lines) in byCurrency) {
            val debits = lines.filter { it.side == Side.DEBIT }.sumOf { it.amount.minor }
            val credits = lines.filter { it.side == Side.CREDIT }.sumOf { it.amount.minor }
            require(debits == credits) {
                "Unbalanced transaction $id in $currency: debits=$debits credits=$credits"
            }
        }
    }

    /** A new transaction with every side flipped. The original is never changed. */
    fun reversed(newId: String): LedgerTransaction =
        LedgerTransaction(
            id = newId,
            date = date,
            postings = postings.map { it.copy(side = if (it.side == Side.DEBIT) Side.CREDIT else Side.DEBIT) },
            reversalOf = id,
        )
}

/**
 * Append-only ledger. Transactions cannot be changed or deleted. A transaction can be reversed once.
 */
class Ledger {
    private val transactions = mutableListOf<LedgerTransaction>()
    private val reversedIds = mutableSetOf<String>()

    val all: List<LedgerTransaction> get() = transactions.toList()

    fun post(tx: LedgerTransaction) {
        require(transactions.none { it.id == tx.id }) { "Duplicate transaction id ${tx.id}" }
        transactions.add(tx)
    }

    /** Posts the reversal of [id]. Refused if the original was already reversed or does not exist. */
    fun reverse(id: String, newId: String): LedgerTransaction {
        val original = transactions.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("No transaction $id")
        require(original.reversalOf == null) { "A reversal cannot be reversed" }
        require(id !in reversedIds) { "Transaction $id is already reversed" }
        val reversal = original.reversed(newId)
        transactions.add(reversal)
        reversedIds.add(id)
        return reversal
    }

    /** Net balance of an account in one currency: debits minus credits, in minor units. */
    fun balance(accountRef: String, currency: String): Long =
        transactions.sumOf { tx ->
            tx.postings.filter { it.accountRef == accountRef && it.amount.currency == currency }
                .sumOf { if (it.side == Side.DEBIT) it.amount.minor else -it.amount.minor }
        }
}
