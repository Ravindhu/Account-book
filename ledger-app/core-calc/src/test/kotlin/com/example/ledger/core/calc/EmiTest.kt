package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EmiTest {

    @Test
    fun `emi 1 lakh at 12 pct for 12 months is 8884_88`() {
        // i = 0.01, (1.01)^12 = 1.12682503, EMI = 100000 × 0.01 × 1.12682503 / 0.12682503
        val emi = Emi.monthlyInstallment(Money(10_000_000, "INR"), 120_000, 12)
        assertEquals(Money(888_488, "INR"), emi)
    }

    @Test
    fun `zero rate divides principal evenly`() {
        val emi = Emi.monthlyInstallment(Money(1_200_000, "INR"), 0, 12)
        assertEquals(Money(100_000, "INR"), emi)
    }
}
