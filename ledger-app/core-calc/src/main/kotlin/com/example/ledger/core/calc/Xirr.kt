package com.example.ledger.core.calc

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * XIRR (CALCULATIONS.md section 3): rate r with Σ CF / (1+r)^((d − d0)/365) = 0.
 * Returns null ("not computable") when there is no sign change in the flows.
 * Solved by bisection, which always converges for a valid sign change. The result is a rate, not money.
 */
object Xirr {

    fun solve(flows: List<Pair<LocalDate, Long>>): Double? {
        if (flows.none { it.second < 0 } || flows.none { it.second > 0 }) return null
        val d0 = flows.minOf { it.first }
        val points = flows.map { (d, cf) -> ChronoUnit.DAYS.between(d0, d) / 365.0 to cf.toDouble() }

        fun npv(r: Double): Double = points.sumOf { (t, cf) -> cf / Math.pow(1.0 + r, t) }

        var lo = -0.9999
        var hi = 10.0
        var fLo = npv(lo)
        val fHi = npv(hi)
        if (fLo * fHi > 0) return null
        repeat(300) {
            val mid = (lo + hi) / 2
            val fMid = npv(mid)
            if (fLo * fMid <= 0) {
                hi = mid
            } else {
                lo = mid
                fLo = fMid
            }
        }
        return (lo + hi) / 2
    }
}
