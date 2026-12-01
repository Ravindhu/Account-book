package com.example.ledger.core.calc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

class XirrTest {

    @Test
    fun `one year doubling of 1000 to 1200 gives 20 pct`() {
        val flows = listOf(
            LocalDate.of(2026, 1, 1) to -100_000L,
            LocalDate.of(2027, 1, 1) to 120_000L,
        )
        val rate = Xirr.solve(flows)!!
        assertEquals(0.20, rate, 0.0001) // within 0.01%
    }

    @Test
    fun `no inflow is not computable`() {
        val flows = listOf(LocalDate.of(2026, 1, 1) to -100_000L, LocalDate.of(2027, 1, 1) to -1L)
        assertNull(Xirr.solve(flows))
    }
}
