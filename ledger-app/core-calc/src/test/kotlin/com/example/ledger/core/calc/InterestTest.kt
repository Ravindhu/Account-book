package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class InterestTest {

    @Test
    fun `simple interest 1 lakh at 3_5 pct for 91 days is 872_60`() {
        // CALCULATIONS.md section 20: 100000 × 0.035 × 91 / 365 = 872.60
        val result = Interest.simple(Money(10_000_000, "INR"), 35_000, 91)
        assertEquals(Money(87_260, "INR"), result)
    }

    @Test
    fun `simple interest zero rate or zero days is zero`() {
        assertEquals(Money(0, "INR"), Interest.simple(Money(10_000_000, "INR"), 0, 91))
        assertEquals(Money(0, "INR"), Interest.simple(Money(10_000_000, "INR"), 35_000, 0))
    }

    @Test
    fun `simple interest refuses negative input`() {
        assertThrows(IllegalArgumentException::class.java) {
            Interest.simple(Money(10_000_000, "INR"), 35_000, -1)
        }
    }

    @Test
    fun `compound interest annual on 1000 at 10 pct for one year is 100`() {
        // A = 1000 × (1 + 0.10/1)^1 = 1100 → interest 100.00
        val result = Interest.compound(Money(100_000, "INR"), 100_000, 1, 365)
        assertEquals(Money(10_000, "INR"), result)
    }

    @Test
    fun `compound monthly 12 pct for one year on 1000 is 126_83`() {
        // (1.01)^12 = 1.12682503 → interest 126.83
        val result = Interest.compound(Money(100_000, "INR"), 120_000, 12, 365)
        assertEquals(Money(12_683, "INR"), result)
    }

    @Test
    fun `compound annual 10 pct for 182 days on 1000 is 48_67`() {
        // exponent 182/365 → interest 48.67
        val result = Interest.compound(Money(100_000, "INR"), 100_000, 1, 182)
        assertEquals(Money(4_867, "INR"), result)
    }
}
