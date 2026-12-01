package com.example.ledger.core.calc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate

class FifoTest {

    // Unit costs are in paise per whole unit: ₹100 = 10000 paise.
    private val lots = listOf(
        Lot("L1", LocalDate.of(2025, 1, 1), 10_000_000, BigDecimal("10000")),
        Lot("L2", LocalDate.of(2025, 2, 1), 10_000_000, BigDecimal("12000")),
    )

    @Test
    fun `sell across two lots matches hand computed gains`() {
        // Sell 15 units for ₹1950 net (195000 paise).
        // Lot 1: 10 units, cost ₹1000, proceeds 10/15 × ₹1950 = ₹1300, gain ₹300.
        // Lot 2: 5 units, cost ₹600, proceeds ₹650, gain ₹50. Total gain ₹350.
        val result = Fifo.sell(lots, 15_000_000, 195_000)
        assertEquals(2, result.consumptions.size)
        assertEquals(30_000L, result.consumptions[0].gainMinor)
        assertEquals(5_000L, result.consumptions[1].gainMinor)
        assertEquals(35_000L, result.realizedGainMinor)
        assertEquals(5_000_000L, result.lotsAfter.single { it.id == "L2" }.remainingMicro)
        assertEquals(1, result.lotsAfter.size)
    }

    @Test
    fun `oversell is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Fifo.sell(lots, 25_000_000, 1000) }
    }

    @Test
    fun `proceeds always add up exactly despite rounding`() {
        // 3 units at 33.33 paise each; sell 1 unit for 10000 paise net.
        val odd = listOf(Lot("A", LocalDate.of(2025, 1, 1), 3_000_000, BigDecimal("33.33")))
        val result = Fifo.sell(odd, 1_000_000, 10_000)
        assertEquals(10_000L, result.consumptions.sumOf { it.proceedsMinor })
    }
}
