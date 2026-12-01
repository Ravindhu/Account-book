package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SchedulesTest {

    @Test
    fun `first row of 1 lakh at 12 pct is interest 1000_00 principal 7884_88`() {
        val rows = Schedules.amortization(Money(10_000_000, "INR"), 120_000, 12)
        assertEquals(12, rows.size)
        assertEquals(100_000_00L, rows[0].openingMinor)
        assertEquals(100_000L, rows[0].interestMinor)
        assertEquals(788_488L, rows[0].principalMinor)
        assertEquals(9_211_512L, rows[0].closingMinor)
    }

    @Test
    fun `schedule ends at exactly zero and principal adds back to the loan`() {
        val rows = Schedules.amortization(Money(10_000_000, "INR"), 120_000, 12)
        assertEquals(0L, rows.last().closingMinor)
        assertEquals(10_000_000L, rows.sumOf { it.principalMinor })
    }

    @Test
    fun `rd 1000 a month at 12 pct for 12 months matures at 12809_33`() {
        val maturity = Schedules.rdMaturity(Money(100_000, "INR"), 120_000, 12)
        assertEquals(Money(1_280_933, "INR"), maturity)
    }

    @Test
    fun `rd with zero rate is installment times months`() {
        assertEquals(Money(1_200_000, "INR"), Schedules.rdMaturity(Money(100_000, "INR"), 0, 12))
    }

    @Test
    fun `fd 1 lakh at 7 pct compounded quarterly for a year matures at 1_07_185_90`() {
        // (1 + 0.07/4)^4 − 1 = 7.1859% → interest ₹7185.90
        val maturity = Schedules.fdMaturity(Money(10_000_000, "INR"), 70_000, 4, 365)
        assertEquals(Money(10_718_590, "INR"), maturity)
    }
}
