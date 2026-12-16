package com.example.ledger.core.calc

import java.time.YearMonth
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Expected values come from the chit investment analysis calculator with its default inputs:
 * chit value ₹10,00,000, 10 instalments, every 4 months, minimum bid 1% a month, no commission,
 * MIRR 12% borrowing and 6.5% reinvestment, lending 18% with interest reinvested at 12%,
 * period payment model, stage 1 months for bid 35, stage 10 instalment ₹1,00,000.
 */
class AuctionCalcTest {

    private val defaults = AuctionTerms(
        chitValueMinor = 100_000_000L,
        instalments = 10,
        intervalMonths = 4,
        minBidPct = 1.0,
        commissionPct = 0.0,
        borrowRatePct = 12.0,
        reinvestRatePct = 6.5,
        model = PaymentModel.PERIOD,
        lendRatePct = 18.0,
        lendReinvestPct = 12.0,
    )

    private val defaultStages = (0 until 10).map { i ->
        when (i) {
            0 -> StageInput(monthsForBid = 35)
            9 -> StageInput(instalmentOverrideMinor = 10_000_000L)
            else -> StageInput()
        }
    }

    private fun rows(terms: AuctionTerms = defaults, stages: List<StageInput> = defaultStages) =
        computeAuction(terms, stages, YearMonth.of(2026, 3))

    @Test
    fun `discount is r m C over one plus r m, rounded down to 1000 rupees`() {
        // 1% × 35 months on ₹10,00,000 = 0.35 / 1.35 × 10,00,000 = ₹2,59,259 → ₹2,59,000
        assertEquals(25_900_000L, calcDiscountMinor(defaults, 35))
        assertEquals(0L, calcDiscountMinor(defaults, 0))
    }

    @Test
    fun `discounts follow the bid months from 35 down to 0`() {
        val discounts = rows().map { it.discountMinor / 100 }
        assertEquals(
            listOf(259000L, 242000L, 218000L, 193000L, 166000L, 137000L, 107000L, 74000L, 38000L, 0L),
            discounts,
        )
    }

    @Test
    fun `commission is taken from the chit value before the bid and from the net`() {
        val withCommission = defaults.copy(commissionPct = 5.0)
        val row = rows(withCommission)[0]
        // Commission ₹50,000. Discount on ₹9,50,000 at 35 months = ₹2,46,000 (rounded down)
        assertEquals(5_000_000L, row.commissionMinor)
        assertEquals(24_600_000L, row.discountMinor)
        assertEquals(100_000_000L - 24_600_000L - 5_000_000L, row.netMinor)
    }

    @Test
    fun `a locked discount replaces the calculated one and the other stages still calculate`() {
        val stages = defaultStages.toMutableList()
        stages[2] = StageInput(discountMinor = 20_000_000L, locked = true)
        val result = rows(stages = stages)
        assertEquals(20_000_000L, result[2].discountMinor)
        assertTrue(result[2].locked)
        assertEquals(242000L, result[1].discountMinor / 100)
    }

    @Test
    fun `flat model paid equals net received, so XIRR is zero for every stage`() {
        val flat = rows(defaults.copy(model = PaymentModel.FLAT))
        flat.forEach { r -> assertEquals(0.0, r.xirr ?: Double.NaN, 1e-9, "stage ${r.no}") }
    }

    @Test
    fun `period model stage 1 has the expected paid, gain and returns`() {
        val row = rows()[0]
        assertEquals(74100L * 1, row.instalmentMinor / 100)
        assertEquals(85_660_000L, row.paidMinor)
        assertEquals(-11_560_000L, row.gainMinor)
        assertEquals(0.0981, row.xirr!!, 0.0002)
        assertEquals(0.0745, row.mirr!!, 0.0002)
    }

    @Test
    fun `XIRR is null for stages with more than one root`() {
        val result = rows()
        listOf(3, 4, 5).forEach { i -> assertNull(result[i].xirr, "stage ${i + 1}") }
        assertEquals(0.1122, result[9].xirr!!, 0.0002)
    }

    @Test
    fun `MIRR matches the calculator for every stage`() {
        val expected = listOf(0.0745, 0.0751, 0.0783, 0.0817, 0.0856, 0.0899, 0.0942, 0.0993, 0.1049, 0.1108)
        rows().forEachIndexed { i, r ->
            assertEquals(expected[i], r.mirr!!, 0.0002, "stage ${i + 1}")
        }
    }

    @Test
    fun `lending maturity matches the calculator within one rupee`() {
        val expected = listOf(1284372L, 1247784L, 1221805L, 1195923L, 1171438L, 1148036L, 1124169L, 1102159L, 1081562L, 1060906L)
        rows().forEachIndexed { i, r ->
            assertTrue(abs(r.maturityMinor - expected[i] * 100) <= 100, "stage ${i + 1}: ${r.maturityMinor}")
        }
    }

    @Test
    fun `lending period is the chit duration less the months already passed`() {
        val result = rows()
        assertEquals(40, result[0].lendMonths)
        assertEquals(4, result[9].lendMonths)
        assertEquals(40, chitDurationMonths(defaults))
    }

    @Test
    fun `auction months are the stages still to come`() {
        assertEquals(36, autoMonthsForBid(defaults, 0))
        assertEquals(0, autoMonthsForBid(defaults, 9))
    }

    @Test
    fun `auction month labels move by the interval`() {
        val result = rows()
        assertEquals(YearMonth.of(2026, 3), result[0].month)
        assertEquals(YearMonth.of(2026, 7), result[1].month)
        assertEquals(YearMonth.of(2029, 3), result[9].month)
    }
}
