package com.example.ledger.core.calc

import java.time.YearMonth
import kotlin.math.floor
import kotlin.math.pow

/**
 * Auction analysis for a chit (CALCULATIONS.md section 15). Ported from the calculator built in the
 * chit investment analysis page. Money is Long paise. Rates are percentages as typed by the owner.
 * Only the returns (XIRR, MIRR) are Double, because they are rates.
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
    /** Months between instalments (and between auctions). */
    val intervalMonths: Int,
    /** Monthly minimum bid, percent per month, e.g. 1.0. */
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
)

/** Per-stage inputs. A null field means "use the automatic value". */
data class StageInput(
    /** Discount locked with Finish, or typed, in paise. */
    val discountMinor: Long? = null,
    /** Months left for the bid, typed by the owner. Automatic when null. */
    val monthsForBid: Int? = null,
    /** Amount paid for the instalment, in paise, instead of net ÷ instalments. */
    val instalmentOverrideMinor: Long? = null,
    /** Whether the discount was locked with Finish. */
    val locked: Boolean = false,
)

data class StageRow(
    val no: Int,
    /** Auction month, when the first auction month is known. */
    val month: YearMonth?,
    val monthsForBid: Int,
    val discountMinor: Long,
    val commissionMinor: Long,
    /** Amount received at this auction. */
    val netMinor: Long,
    val instalmentMinor: Long,
    val instalmentOverridden: Boolean,
    val locked: Boolean,
    /** Total the owner pays in across all periods under the chosen payment model. */
    val paidMinor: Long,
    /** Net received minus total paid in. */
    val gainMinor: Long,
    val xirr: Double?,
    val mirr: Double?,
    /** Lending period in months from the auction to the end of the chit. Zero when none is left. */
    val lendMonths: Int,
    val monthlyInterestMinor: Long,
    val interestReinvestedMinor: Long,
    val maturityMinor: Long,
    /** Maturity minus total paid. */
    val lendGainMinor: Long,
    val lendXirr: Double?,
    val lendMirr: Double?,
)

/** Chit duration in months: instalments × interval. */
fun chitDurationMonths(terms: AuctionTerms): Int =
    terms.instalments.coerceAtLeast(1) * terms.intervalMonths.coerceAtLeast(1)

/** Months left for the bid at stage [index] (0-based) when not typed: the stages still to come. */
fun autoMonthsForBid(terms: AuctionTerms, index: Int): Int =
    (terms.instalments - (index + 1)).coerceAtLeast(0) * terms.intervalMonths.coerceAtLeast(1)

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

/** Runs the auction analysis for every stage. [stages] is indexed by stage (0-based). */
fun computeAuction(
    terms: AuctionTerms,
    stages: List<StageInput>,
    firstAuctionMonth: YearMonth?,
): List<StageRow> {
    val n = terms.instalments.coerceAtLeast(1)
    val step = terms.intervalMonths.coerceAtLeast(1)
    val duration = chitDurationMonths(terms)
    val commission = Math.round(terms.chitValueMinor * terms.commissionPct / 100.0)

    val base = (0 until n).map { i ->
        val input = stages.getOrNull(i) ?: StageInput()
        val months = input.monthsForBid ?: autoMonthsForBid(terms, i)
        val discount = input.discountMinor ?: calcDiscountMinor(terms, months)
        val net = terms.chitValueMinor - discount - commission
        val override = input.instalmentOverrideMinor
        val inst = override ?: Math.round(net.toDouble() / n)
        BaseStage(i, months, discount, net, inst, override != null, input.locked)
    }

    return base.map { row ->
        val k = row.index
        val paid = base.indices.sumOf { j ->
            if (terms.model == PaymentModel.FLAT) base[k].inst else base[j].inst
        }
        val chitFlows = buildList<AuctionFlow> {
            base.forEachIndexed { j, p ->
                add(AuctionFlow(j * step / 12.0, -(if (terms.model == PaymentModel.FLAT) base[k].inst else p.inst).toDouble()))
            }
            add(AuctionFlow(k * step / 12.0, row.net.toDouble()))
        }

        // Lending: the net received is lent from the auction to the end of the chit
        val lendMonths = duration - k * step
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
                add(AuctionFlow(j * step / 12.0, -(if (terms.model == PaymentModel.FLAT) base[k].inst else p.inst).toDouble()))
            }
            add(AuctionFlow(duration / 12.0, maturity.toDouble()))
        }

        StageRow(
            no = k + 1,
            month = firstAuctionMonth?.plusMonths((k * step).toLong()),
            monthsForBid = row.months,
            discountMinor = row.discount,
            commissionMinor = commission,
            netMinor = row.net,
            instalmentMinor = row.inst,
            instalmentOverridden = row.overridden,
            locked = row.locked,
            paidMinor = paid,
            gainMinor = row.net - paid,
            xirr = xirrRate(chitFlows),
            mirr = mirrRate(chitFlows, duration / 12.0, terms.borrowRatePct, terms.reinvestRatePct),
            lendMonths = if (valid) lendMonths else 0,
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
    val net: Long,
    val inst: Long,
    val overridden: Boolean,
    val locked: Boolean,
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
