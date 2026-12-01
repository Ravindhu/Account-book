package com.example.ledger.core.calc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NetWorthTest {

    @Test
    fun `assets minus liabilities`() {
        val r = NetWorth.compute(
            listOf(
                NetWorthItem("Cash", false, 5_000_000),
                NetWorthItem("Gold", false, 6_412_000),
                NetWorthItem("Home loan", true, 3_000_000),
            ),
        )
        assertEquals(8_412_000L, r.netWorthMinor)
        assertEquals(emptyList<String>(), r.unknownLabels)
    }

    @Test
    fun `unknown value makes total unknown, never zero`() {
        val result = NetWorth.compute(
            listOf(
                NetWorthItem("Cash", false, 5_000_000),
                NetWorthItem("Flat", false, null),
            ),
        )
        assertNull(result.netWorthMinor)
        assertEquals(listOf("Flat"), result.unknownLabels)
    }
}
