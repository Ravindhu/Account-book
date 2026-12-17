package com.example.ledger.core.calc

import java.time.YearMonth
import kotlin.math.floor
import kotlin.math.pow

/**
 * Auction analysis for a chit (CALCULATIONS.md section 15). Ported from the chit investment analysis page.
 * Money is Long paise. Rates are percentages as typed by the owner. Only the returns (XIRR, MIRR) and the
 * implied bid rate are Double, because they are rates.
 */

/** Stored as text in the chit row: "flat" or "period". */
object PaymentModel {
    const val FLAT = "flat"
    const val PERIOD = "period"
}

/** Owner-typed terms of one chit's auction analysis. */
data class AuctionTerms(
    /** Chit value, in paise (the total pool). */
    val chitValueMinor: Long,
    val instalments: Int,
    /** Default months between auctions. A stage can set its own gap from the previous auction. */
    val intervalMonths: Int,
    /** Monthly minimum bid, percent of chit value per month, e.g. 1.0. Drives the calculated discount. */
    val minBidPct: Double,
    /** Foreman commission, percent of the chit value. */
    val commissionPct: Double,
    /** MIRR finance rate for negative flows, percent a year. */
    val borrowRatePct: Double,
    /** MIRR reinvestment rate for positive flows, percent a year. */
    val reinvestRatePct: Double,
    /** [PaymentModel.FLAT] or [PaymentModel.PERIOD]. */
    val model: String,
    /** Lending rate on the net received, percent a year. */
    val lendRatePct: Double,
    /** Return on reinvested lending interest, percent a year. */
    val lendReinvestPct: Double,
    /** Step for the +/- buttons on a discount, in paise. */
    val tickSizeMinor: Long = 1_000_000L,
)

/** Per-stage inputs. A null field means "use the automatic value". Only the last value typed applies. */
data class StageInput(
    /** Discount typed for this stage, in paise. Null means calculated from the minimum bid. */
    val discountMinor: Long? = null,
    /** Months left for the bid, typed. Null means automatic. */
    val monthsForBid: Int? = null,
    /** Months from the previous auction to this one. Null means the default interval. Ignored for stage 1. */
    val gapMonths: Int? = null,
    /** Amount paid each month for this stage, in paise. Net received = this × instalments. */
    val monthlyPaidMinor: Long? = null,
    /** Lending period in months, typed. Null means automatic. */
    val lendMonths: Int? = null,
)

data class StageRow(
    val no: Int,
    /** Auction month, when the first auction month is known. */
    val month: YearMonth?,
    /** Months since the previous auction. Zero for stage 1. */
    val gapMonths: Int,
    val monthsForBid: Int,
    val discountMinor: Long,
    /** Monthly bid interest the discount implies, percent. Null when there are no months left. */
    val bidRatePct: Double?,
    val commissionMinor: Long,
    /** Amount received at this auction. */
    val netMinor: Long,
    /** Amount paid each month for this stage. */
    val instalmentMinor: Long,
    /** True when the monthly amount paid was typed, so net received follows from it. */
    val monthlyPaidTyped: Boolean,
    /** Total the owner pays in across all periods under the chosen payment model. */
    val paidMinor: Long,
    /** Net received minus total paid in. */
    val gainMinor: Long,
    val xirr: Double?,
    val mirr: Double?,
    /** Lending period in months from the auction to the end of the chit. Zero when none is left. */
    val lendMonths: Int,
    val lendTyped: Boolean,
    val monthlyInterestMinor: Long,
    val interestReinvestedMinor: Long,
    val maturityMinor: Long,
    /** Maturity minus total paid. */
    val lendGainMinor: Long,
    val lendXirr: Double?,
    val lendMirr: Double?,
)

private fun stepOf(terms: AuctionTerms): Int = terms.intervalMonths.coerceAtLeast(1)
private fun instalmentsOf(terms: AuctionTerms): Int = terms.instalments.coerceAtLeast(1)

/** Months since the previous auction for each stage. Stage 1 is 0; other stages use their gap or the default. */
fun gapsOf(terms: AuctionTerms, stages: List<StageInput>): List<Int> {
    val step = stepOf(terms)
    return (0 until instalmentsOf(terms)).map { i ->
        if (i == 0) 0 else stages.getOrNull(i)?.gapMonths?.takeIf { it > 0 } ?: step
    }
}

/** Months from the first auction to each stage. */
fun auctionOffsets(terms: AuctionTerms, stages: List<StageInput>): List<Int> =
    gapsOf(terms, stages).runningFold(0) { total, gap -> total + gap }.drop(1)

/** Chit duration in months: from the first auction to the last, plus one default interval. */
fun chitDurationMonths(terms: AuctionTerms, stages: List<StageInput> = emptyList()): Int =
    auctionOffsets(terms, stages).last() + stepOf(terms)

/**
 * Months left for the bid at each stage. A typed value applies to its stage. Any other stage is the
 * stage before less the gap to it, and stage 1 is the months from the first auction to the last.
 */
fun monthsForBidOf(terms: AuctionTerms, stages: List<StageInput>): List<Int> {
    val n = instalmentsOf(terms)
    val off = auctionOffsets(terms, stages)
    val gaps = gapsOf(terms, stages)
    val months = IntArray(n)
    for (i in 0 until n) {
        val typed = stages.getOrNull(i)?.monthsForBid
        months[i] = typed?.coerceAtLeast(0)
            ?: if (i == 0) off[n - 1] else (months[i - 1] - gaps[i]).coerceAtLeast(0)
    }
    return months.toList()
}

/** Months left for the bid at [index] when that stage's own typed value is ignored. Shown as a hint. */
fun autoMonthsForBid(terms: AuctionTerms, stages: List<StageInput>, index: Int): Int =
    monthsForBidOf(terms, stages.mapIndexed { i, s -> if (i == index) s.copy(monthsForBid = null) else s })[index]

/**
 * Discount for a bid of [minBidPct] a month over [months] months, on the chit value after commission.
 * Discount = r·m·C ÷ (1 + r·m), rounded down to the nearest ₹1,000 as in the calculator.
 */
fun calcDiscountMinor(terms: AuctionTerms, months: Int): Long {
    val r = terms.minBidPct / 100.0
    val baseAfterCommission = terms.chitValueMinor * (1 - terms.commissionPct / 100.0)
    val raw = r * months * baseAfterCommission / (1 + r * months)
    val thousandRupees = 100_000.0 // paise in ₹1,000
    return floor(raw / thousandRupees).toLong() * 100_000L
}

/**
 * Monthly bid interest implied by a discount, percent: D ÷ (m × (C after commission − D)).
 * It is the minimum bid when the discount is calculated. Null when there are no months left.
 */
fun impliedBidRatePct(terms: AuctionTerms, discountMinor: Long, months: Int): Double? {
    val commission = terms.chitValueMinor * terms.commissionPct / 100.0
    val baseAfterCommission = terms.chitValueMinor - commission
    val denominator = months * (baseAfterCommission - discountMinor)
    return if (months > 0 && denominator > 0) discountMinor / denominator * 100.0 else null
}

/** Runs the auction analysis for every stage. [stages] is indexed by stage (0-based). */
fun computeAuction(
    terms: AuctionTerms,
    stages: List<StageInput>,
    firstAuctionMonth: YearMonth?,
): List<StageRow> {
    val n = instalmentsOf(terms)
    val off = auctionOffsets(terms, stages)
    val gaps = gapsOf(terms, stages)
    val months = monthsForBidOf(terms, stages)
    val duration = chitDurationMonths(terms, stages)
    val commission = Math.round(terms.chitValueMinor * terms.commissionPct / 100.0)

    val base = (0 until n).map { i ->
        val input = stages.getOrNull(i) ?: StageInput()
        val m = months[i]
        val monthlyPaid = input.monthlyPaidMinor
        // A monthly amount paid fixes net received (monthly × instalments); otherwise the discount applies
        val discount = when {
            monthlyPaid != null -> terms.chitValueMinor - commission - monthlyPaid * n
            input.discountMinor != null -> input.discountMinor
            else -> calcDiscountMinor(terms, m)
        }
        val net = terms.chitValueMinor - discount - commission
        val inst = Math.round(net.toDouble() / n)
        BaseStage(i, m, discount, impliedBidRatePct(terms, discount, m), net, inst, monthlyPaid != null)
    }

    return base.map { row ->
        val k = row.index
        val paid = base.sumOf { p -> if (terms.model == PaymentModel.FLAT) base[k].inst else p.inst }
        val chitFlows = buildList<AuctionFlow> {
            base.forEachIndexed { j, p ->
                add(AuctionFlow(off[j] / 12.0, -(if (terms.model == PaymentModel.FLAT) base[k].inst else p.inst).toDouble()))
            }
            add(AuctionFlow(off[k] / 12.0, row.net.toDouble()))
        }

        // Lending: the net received is lent from the auction to the end of the chit, unless a period is typed
        val typedLend = stages.getOrNull(k)?.lendMonths?.takeIf { it >= 0 }
        val lendMonths = typedLend ?: (duration - off[k])
        val valid = lendMonths > 0
        val lendRate = terms.lendRatePct / 1200.0
        val reinvestRate = terms.lendReinvestPct / 1200.0
        val monthlyInterest = if (valid) Math.round(row.net * lendRate) else 0L
        val reinvested = if (!valid) 0L else {
            val fv = if (reinvestRate > 0) monthlyInterest * ((1 + reinvestRate).pow(lendMonths) - 1) / reinvestRate
            else monthlyInterest.toDouble() * lendMonths
            Math.round(fv)
        }
        val maturity = if (valid) row.net + reinvested else 0L
        val lendFlows = buildList<AuctionFlow> {
            base.forEachIndexed { j, p ->
                add(AuctionFlow(off[j] / 12.0, -(if (terms.model == PaymentModel.FLAT) base[k].inst else p.inst).toDouble()))
            }
            add(AuctionFlow((off[k] + lendMonths) / 12.0, maturity.toDouble()))
        }

        StageRow(
            no = k + 1,
            month = firstAuctionMonth?.plusMonths(off[k].toLong()),
            gapMonths = gaps[k],
            monthsForBid = row.months,
            discountMinor = row.discount,
            bidRatePct = row.bidRatePct,
            commissionMinor = commission,
            netMinor = row.net,
            instalmentMinor = row.inst,
            monthlyPaidTyped = row.monthlyPaidTyped,
            paidMinor = paid,
            gainMinor = row.net - paid,
            xirr = xirrRate(chitFlows),
            mirr = mirrRate(chitFlows, duration / 12.0, terms.borrowRatePct, terms.reinvestRatePct),
            lendMonths = if (valid) lendMonths else 0,
            lendTyped = typedLend != null,
            monthlyInterestMinor = monthlyInterest,
            interestReinvestedMinor = reinvested,
            maturityMinor = maturity,
            lendGainMinor = maturity - paid,
            lendXirr = if (valid) xirrRate(lendFlows) else null,
            lendMirr = if (valid) mirrRate(lendFlows, duration / 12.0, terms.borrowRatePct, terms.reinvestRatePct) else null,
        )
    }
}

private data class BaseStage(
    val index: Int,
    val months: Int,
    val discount: Long,
    val bidRatePct: Double?,
    val net: Long,
    val inst: Long,
    val monthlyPaidTyped: Boolean,
)

/** A cash flow in rupee-scale doubles for the return maths. [t] is in years, negative values are paid out. */
data class AuctionFlow(val t: Double, val v: Double)

/**
 * Annual XIRR by scanning −50% to +500% and bisecting each sign change. Returns null unless there is
 * exactly one root, because several roots give no single answer (the calculator shows "—" for these).
 */
fun xirrRate(flows: List<AuctionFlow>): Double? {
    fun f(r: Double): Double = flows.sumOf { it.v / (1 + r).pow(it.t) }
    val scale = flows.sumOf { kotlin.math.abs(it.v) }.takeIf { it > 0 } ?: 1.0
    if (kotlin.math.abs(f(0.0)) <= 1e-9 * scale) return 0.0

    val roots = mutableListOf<Double>()
    var lo: Double? = null
    var flo = 0.0
    var r = -0.5
    while (r <= 5.0 + 1e-12) {
        val fr = f(r)
        if (fr.isFinite()) {
            if (lo != null && flo * fr <= 0) {
                var a = lo!!
                var b = r
                var fa = flo
                repeat(200) {
                    val mid = (a + b) / 2
                    val fm = f(mid)
                    if (kotlin.math.abs(fm) < 1e-7) {
                        a = mid
                        b = mid
                        return@repeat
                    }
                    if (fa * fm < 0) b = mid else {
                        a = mid
                        fa = fm
                    }
                }
                roots.add((a + b) / 2)
            }
            lo = r
            flo = fr
        } else {
            lo = null
        }
        r += 0.0025
    }
    return if (roots.size == 1) roots[0] else null
}

/**
 * MIRR: negative flows discounted at the borrowing rate, positive flows compounded at the reinvestment
 * rate, over [years]. Returns null when either side is missing.
 */
fun mirrRate(flows: List<AuctionFlow>, years: Double, borrowPct: Double, reinvestPct: Double): Double? {
    val t = maxOf(years, flows.maxOfOrNull { it.t } ?: 0.0)
    if (!(t > 0)) return null
    val fin = borrowPct / 100.0
    val reinv = reinvestPct / 100.0
    var pv = 0.0
    var fv = 0.0
    flows.forEach { c ->
        if (c.v < 0) pv += c.v / (1 + fin).pow(c.t)
        else if (c.v > 0) fv += c.v * (1 + reinv).pow(t - c.t)
    }
    if (pv >= 0 || fv <= 0) return null
    return (fv / -pv).pow(1 / t) - 1
}
