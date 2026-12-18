package com.example.ledgerapp.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AssetCalcTest {

    @Test
    fun parseRupeesReadsGroupedDecimalsAsPaise() {
        assertEquals(125050L, parseRupees("1,250.50"))
        assertEquals(0L, parseRupees(""))
        assertEquals(0L, parseRupees("abc"))
    }

    @Test
    fun fixedDepositCostIsThePrincipalNotTheCurrentValue() {
        val values = mapOf("principal" to "1,00,000", "rate" to "7", "start" to "2024-01-01")
        assertEquals(10_000_000L, assetCostBasis(AssetType.FD, values, LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun badNumberIsReportedAsAProblem() {
        val values = mapOf("principal" to "ten thousand")
        assertNotNull(assetProblem(AssetType.FD, values))
    }

    @Test
    fun goodInputHasNoProblem() {
        val values = mapOf("principal" to "50,000", "rate" to "7", "start" to "2024-01-01")
        assertNull(assetProblem(AssetType.FD, values))
    }

    @Test
    fun purchaseDateFallsBackToStartDateField() {
        assertEquals(LocalDate.of(2024, 3, 1), assetPurchaseDate(mapOf("start" to "2024-03-01")))
    }
}
