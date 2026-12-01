package com.example.ledger.core.ledger

import com.example.ledger.core.model.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDate

class LedgerTest {

    private val day = LocalDate.of(2026, 12, 1)

    private fun expense(id: String, amount: Long) = LedgerTransaction(
        id = id,
        date = day,
        postings = listOf(
            Posting("EXPENSE:Food", Side.DEBIT, Money(amount, "INR")),
            Posting("ACCOUNT:Bank", Side.CREDIT, Money(amount, "INR")),
        ),
    )

    @Test
    fun `balanced transaction is accepted`() {
        val tx = expense("t1", 50_000)
        assertEquals(2, tx.postings.size)
    }

    @Test
    fun `unbalanced transaction is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            LedgerTransaction(
                id = "bad",
                date = day,
                postings = listOf(
                    Posting("EXPENSE:Food", Side.DEBIT, Money(50_000, "INR")),
                    Posting("ACCOUNT:Bank", Side.CREDIT, Money(49_999, "INR")),
                ),
            )
        }
    }

    @Test
    fun `each currency must balance on its own`() {
        assertThrows(IllegalArgumentException::class.java) {
            LedgerTransaction(
                id = "mixed",
                date = day,
                postings = listOf(
                    Posting("A", Side.DEBIT, Money(100, "INR")),
                    Posting("B", Side.CREDIT, Money(100, "INR")),
                    Posting("A", Side.DEBIT, Money(5, "USD")),
                    Posting("B", Side.CREDIT, Money(4, "USD")),
                ),
            )
        }
    }

    @Test
    fun `zero or negative posting is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { Posting("A", Side.DEBIT, Money(0, "INR")) }
        assertThrows(IllegalArgumentException::class.java) { Posting("A", Side.DEBIT, Money(-5, "INR")) }
    }

    @Test
    fun `reversal restores the account balance`() {
        val ledger = Ledger()
        ledger.post(expense("t1", 50_000))
        assertEquals(-50_000L, ledger.balance("ACCOUNT:Bank", "INR"))

        ledger.reverse("t1", "t1-rev")
        assertEquals(0L, ledger.balance("ACCOUNT:Bank", "INR"))
        assertEquals(0L, ledger.balance("EXPENSE:Food", "INR"))
    }

    @Test
    fun `reversing twice is refused`() {
        val ledger = Ledger()
        ledger.post(expense("t1", 50_000))
        ledger.reverse("t1", "t1-rev")
        assertThrows(IllegalArgumentException::class.java) { ledger.reverse("t1", "t1-rev2") }
    }

    @Test
    fun `reversal of a reversal is refused`() {
        val ledger = Ledger()
        ledger.post(expense("t1", 50_000))
        ledger.reverse("t1", "t1-rev")
        assertThrows(IllegalArgumentException::class.java) { ledger.reverse("t1-rev", "t1-rev2") }
    }

    @Test
    fun `duplicate id is refused`() {
        val ledger = Ledger()
        ledger.post(expense("t1", 50_000))
        assertThrows(IllegalArgumentException::class.java) { ledger.post(expense("t1", 1_000)) }
    }

    @Test
    fun `many random balanced transactions reverse back to zero`() {
        val ledger = Ledger()
        val rnd = java.util.Random(42)
        val ids = (1..200).map { i ->
            val amount = rnd.nextInt(1, 1_000_000).toLong()
            ledger.post(expense("r$i", amount))
            "r$i"
        }
        for (id in ids) ledger.reverse(id, "$id-rev")
        assertEquals(0L, ledger.balance("ACCOUNT:Bank", "INR"))
        assertEquals(0L, ledger.balance("EXPENSE:Food", "INR"))
    }
}
