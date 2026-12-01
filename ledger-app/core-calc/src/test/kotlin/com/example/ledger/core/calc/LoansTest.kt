package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDate

class LoansTest {

    @Test
    fun `overdue days across a month boundary`() {
        assertEquals(30L, Overdue.days(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)))
        assertEquals(0L, Overdue.days(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun `penalty 10000 at 24 pct for 30 days is 197_26`() {
        val penalty = Overdue.penalty(Money(1_000_000, "INR"), 240_000, 30, null)
        assertEquals(Money(19_726, "INR"), penalty)
    }

    @Test
    fun `penalty is capped`() {
        val penalty = Overdue.penalty(Money(1_000_000, "INR"), 240_000, 30, 10_000)
        assertEquals(Money(10_000, "INR"), penalty)
    }

    @Test
    fun `payment goes to penalty then interest then principal`() {
        // Penalty 197.26, accrued interest 1019.18, payment 5000 → principal 3783.56
        val a = RepaymentAllocator.allocate(
            payment = Money(500_000, "INR"),
            outstandingPrincipal = Money(10_000_000, "INR"),
            penaltyDue = Money(19_726, "INR"),
            accruedInterestDue = Money(101_918, "INR"),
            overpaymentAllowed = false,
        )
        assertEquals(19_726L, a.penaltyMinor)
        assertEquals(101_918L, a.interestMinor)
        assertEquals(378_356L, a.principalMinor)
        assertEquals(0L, a.overpaymentMinor)
        assertEquals(500_000L, a.penaltyMinor + a.interestMinor + a.principalMinor + a.overpaymentMinor)
    }

    @Test
    fun `overpayment is refused without the flag and recorded with it`() {
        assertThrows(IllegalArgumentException::class.java) {
            RepaymentAllocator.allocate(Money(2_000_000, "INR"), Money(100_000, "INR"), Money(0, "INR"), Money(0, "INR"), false)
        }
        val a = RepaymentAllocator.allocate(Money(2_000_000, "INR"), Money(100_000, "INR"), Money(0, "INR"), Money(0, "INR"), true)
        assertEquals(100_000L, a.principalMinor)
        assertEquals(1_900_000L, a.overpaymentMinor)
    }
}
