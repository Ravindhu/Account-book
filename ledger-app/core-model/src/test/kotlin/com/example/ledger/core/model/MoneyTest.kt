package com.example.ledger.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun `half even rounding to paise`() {
        // 0.125 -> 0.12 (half even), 0.135 -> 0.14
        assertEquals(Money(12, "INR"), Money.fromDecimal(BigDecimal("0.125"), "INR"))
        assertEquals(Money(14, "INR"), Money.fromDecimal(BigDecimal("0.135"), "INR"))
    }

    @Test
    fun `currency exponents`() {
        assertEquals(Money(1000, "KWD"), Money.fromDecimal(BigDecimal("1.000"), "KWD"))
        assertEquals(Money(150, "JPY"), Money.fromDecimal(BigDecimal("150"), "JPY"))
    }

    @Test
    fun `addition and subtraction keep currency`() {
        assertEquals(Money(150, "INR"), Money(100, "INR") + Money(50, "INR"))
        assertEquals(Money(50, "INR"), Money(100, "INR") - Money(50, "INR"))
    }

    @Test
    fun `mixing currencies is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Money(1, "INR") + Money(1, "USD") }
    }

    @Test
    fun `invalid currency code is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Money(1, "inr") }
    }
}
