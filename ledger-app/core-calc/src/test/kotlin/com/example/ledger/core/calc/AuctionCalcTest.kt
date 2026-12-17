package com.example.ledger.core.calc

import java.time.YearMonth
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Expected values come from the chit investment analysis calculator (prototype/chit-investment-analysis.html)
 * with its default inputs: chit value ₹10,00,000, 10 instalments, every 4 months, minimum bid 1% a month,
 * no commission, MIRR 12% borrowing and 7.5% reinvestment, lending 18% with interest reinvested at 12%,
 * period payment model, and every stage automatic (no typed values).
 */
class AuctionCalcTest {

    private val defaults = AuctionTerms(
        chitValueMinor = 100_000_000L,
        instalments = 10,
        intervalMonths = 4,
        minBidPct = 1.0,
        commissionPct = 0.0,
        borrowRatePct = 12.0,
        reinvestRatePct = 7.5,
        model = PaymentModel.PERIOD,
        lendRatePct = 18.0,
        lendReinvestPct = 12.0,
    )

    private val automatic = List(10) { StageInput() }

    private fun rows(terms: AuctionTerms = defaults, stages: List<StageInput> = automatic) =
        computeAuction(terms, stages, YearMonth.of(2026, 3))

    @Test
    fun `discount is r m C over one plus r m, rounded down to 1000 rupees`() {
        // 1% × 36 months on ₹10,00,000 = 0.36 / 1.36 × 10,00,000 = ₹2,64,705 → ₹2,64,000
        assertEquals(26_400_000L, calcDiscountMinor(defaults, 36))
        assertEquals(0L, calcDiscountMinor(defaults, 0))
    }

    @Test
    fun `automatic discounts follow the months for bid from 36 down to 0`() {
        val discounts = rows().map { it.discountMinor / 100 }
        assertEquals(
            listOf(264000L, 242000L, 218000L, 193000L, 166000L, 137000L, 107000L, 74000L, 38000L, 0L),
            discounts,
        )
    }

    @Test
    fun `implied bid rate is close to the minimum bid, and none when no months are left`() {
        val result = rows()
        assertEquals(0.9964, result[0].bidRatePct!!, 0.0002)
        assertNull(result[9].bidRatePct)
    }

    @Test
    fun `commission is taken from the chit value before the bid and from the net`() {
        val row = rows(defaults.copy(commissionPct = 5.0))[0]
        // Commission is 5% of ₹10,00,000 = ₹50,000. The discount is on ₹9,50,000 at 36 months = ₹2,51,000 (rounded down).
        assertEquals(5_000_000L, row.commissionMinor)
        assertEquals(25_100_000L, row.discountMinor)
        assertEquals(100_000_000L - 25_100_000L - 5_000_000L, row.netMinor)
    }

    @Test
    fun `typed discount replaces the calculated one and other stages still calculate`() {
        val stages = automatic.toMutableList()
        stages[2] = StageInput(discountMinor = 20_000_000L)
        val result = rows(stages = stages)
        assertEquals(20_000_000L, result[2].discountMinor)
        assertEquals(242000L, result[1].discountMinor / 100)
    }

    @Test
    fun `monthly amount paid fixes net received as monthly times instalments`() {
        val stages = automatic.toMutableList()
        stages[0] = StageInput(monthlyPaidMinor = 7_300_000L)
        val row = rows(stages = stages)[0]
        // ₹73,000 a month × 10 instalments = ₹7,30,000 received; the discount is ₹2,70,000
        assertEquals(7_300_000L, row.instalmentMinor)
        assertEquals(73_000_000L, row.netMinor)
        assertEquals(27_000_000L, row.discountMinor)
        assertTrue(row.monthlyPaidTyped)
    }

    @Test
    fun `flat model paid equals net received, so XIRR is zero for every stage`() {
        val flat = rows(defaults.copy(model = PaymentModel.FLAT))
        flat.forEach { r -> assertEquals(0.0, r.xirr ?: Double.NaN, 1e-9, "stage ${r.no}") }
    }

    @Test
    fun `period model stage 1 has the expected paid, gain and returns`() {
        val row = rows()[0]
        assertEquals(7_360_000L, row.instalmentMinor)
        assertEquals(85_610_000L, row.paidMinor)
        assertEquals(-12_010_000L, row.gainMinor)
        assertEquals(0.1025, row.xirr!!, 0.0002)
        assertEquals(0.0826, row.mirr!!, 0.0002)
    }

    @Test
    fun `XIRR is null for stages with more than one root`() {
        val result = rows()
        listOf(3, 4, 5).forEach { i -> assertNull(result[i].xirr, "stage ${i + 1}") }
        assertEquals(0.1127, result[9].xirr!!, 0.0002)
    }

    @Test
    fun `MIRR matches the calculator for every stage`() {
        val expected = listOf(0.0826, 0.0844, 0.0867, 0.0891, 0.0919, 0.0953, 0.0986, 0.1026, 0.1072, 0.1121)
        rows().forEachIndexed { i, r ->
            assertEquals(expected[i], r.mirr!!, 0.0002, "stage ${i + 1}")
        }
    }

    @Test
    fun `lending maturity matches the calculator within one rupee`() {
        val expected = listOf(1275705L, 1247784L, 1221805L, 1195922L, 1171438L, 1148036L, 1124169L, 1102159L, 1081562L, 1060906L)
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
    fun `typed lending period replaces the automatic one`() {
        val stages = automatic.toMutableList()
        stages[0] = StageInput(lendMonths = 20)
        val row = rows(stages = stages)[0]
        assertEquals(20, row.lendMonths)
        assertTrue(row.lendTyped)
    }

    @Test
    fun `gaps between auctions move the months, the labels and the duration`() {
        val stages = automatic.toMutableList()
        stages[1] = StageInput(gapMonths = 3)
        stages[2] = StageInput(gapMonths = 4)
        val terms = defaults
        assertEquals(listOf(0, 3, 7, 11, 15, 19, 23, 27, 31, 35), auctionOffsets(terms, stages))
        assertEquals(39, chitDurationMonths(terms, stages))
        val result = rows(stages = stages)
        assertEquals(35, result[0].monthsForBid)
        assertEquals(YearMonth.of(2026, 6), result[1].month)
        assertEquals(3, result[1].gapMonths)
        assertEquals(259000L, result[0].discountMinor / 100)
    }

    @Test
    fun `typed months for bid carry down the chain by each gap`() {
        val stages = automatic.toMutableList()
        stages[0] = StageInput(monthsForBid = 35)
        val months = monthsForBidOf(defaults, stages)
        assertEquals(35, months[0])
        assertEquals(31, months[1])
        assertEquals(27, months[2])
    }

    @Test
    fun `auction months are the stages still to come`() {
        assertEquals(36, monthsForBidOf(defaults, automatic)[0])
        assertEquals(0, monthsForBidOf(defaults, automatic)[9])
    }

    @Test
    fun `auction month labels move by the gaps`() {
        val result = rows()
        assertEquals(YearMonth.of(2026, 3), result[0].month)
        assertEquals(YearMonth.of(2026, 7), result[1].month)
        assertEquals(YearMonth.of(2029, 3), result[9].month)
    }

    @Test
    fun `tick size is a display step and does not change the calculation`() {
        val small = rows(defaults.copy(tickSizeMinor = 100_000L))
        val large = rows(defaults.copy(tickSizeMinor = 2_500_000L))
        assertEquals(small.map { it.discountMinor }, large.map { it.discountMinor })
    }
}
