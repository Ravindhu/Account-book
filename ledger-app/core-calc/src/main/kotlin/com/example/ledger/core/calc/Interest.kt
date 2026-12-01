package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Rates are micro-units: 12% = 120_000 (1.0 = 1_000_000).
 * Formulas follow CALCULATIONS.md sections 4 and 5. Exact decimal arithmetic only.
 */
object Interest {

    private val MICRO = BigDecimal("1000000")
    private val MC = MathContext(40, RoundingMode.HALF_EVEN)

    private fun rate(micro: Long): BigDecimal = BigDecimal.valueOf(micro).divide(MICRO, MC)

    /** Section 4: interest = P × r × days / 365 (Actual/365). */
    fun simple(principal: Money, annualRateMicro: Long, days: Long): Money {
        require(principal.minor >= 0) { "Principal must not be negative" }
        require(annualRateMicro >= 0) { "Rate must not be negative" }
        require(days >= 0) { "Days must not be negative" }
        val amount = principal.toDecimal()
            .multiply(rate(annualRateMicro), MC)
            .multiply(BigDecimal.valueOf(days), MC)
            .divide(BigDecimal("365"), MC)
        return Money.fromDecimal(amount, principal.currency)
    }

    /**
     * Section 5: A = P × (1 + r/n)^(n × days/365). Returns interest A − P.
     * The power is computed as exp(e × ln(base)) in BigDecimal, so no doubles are used.
     */
    fun compound(principal: Money, annualRateMicro: Long, compoundingPerYear: Int, days: Long): Money {
        require(compoundingPerYear in listOf(1, 2, 4, 12, 365)) { "Unsupported compounding: $compoundingPerYear" }
        require(principal.minor >= 0 && annualRateMicro >= 0 && days >= 0) { "Negative input" }
        val n = BigDecimal.valueOf(compoundingPerYear.toLong())
        val base = BigDecimal.ONE.add(rate(annualRateMicro).divide(n, MC), MC)
        val exponent = n.multiply(BigDecimal.valueOf(days), MC).divide(BigDecimal("365"), MC)
        val factor = power(base, exponent)
        val p = principal.toDecimal()
        val interest = p.multiply(factor, MC).subtract(p, MC)
        return Money.fromDecimal(interest, principal.currency)
    }

    /** base^e for base > 0 and e >= 0, as exp(e × ln(base)). */
    internal fun power(base: BigDecimal, e: BigDecimal): BigDecimal {
        if (e.signum() == 0) return BigDecimal.ONE
        return exp(e.multiply(ln(base, MC), MC), MC)
    }

    /** Natural log via ln(x) = 2·atanh((x−1)/(x+1)); converges quickly for x near 1. */
    internal fun ln(x: BigDecimal, mc: MathContext): BigDecimal {
        require(x.signum() > 0) { "ln requires a positive argument" }
        val y = x.subtract(BigDecimal.ONE).divide(x.add(BigDecimal.ONE), mc)
        val y2 = y.multiply(y, mc)
        var term = y
        var sum = BigDecimal.ZERO
        var k = 1
        val eps = BigDecimal.ONE.movePointLeft(mc.precision + 2)
        while (true) {
            val contribution = term.divide(BigDecimal(k), mc)
            sum = sum.add(contribution, mc)
            if (contribution.abs() < eps) break
            term = term.multiply(y2, mc)
            k += 2
        }
        return sum.multiply(BigDecimal(2), mc)
    }

    /** exp(z) = Σ z^k / k!, with z range-reduced by halving so the series converges fast. */
    internal fun exp(z: BigDecimal, mc: MathContext): BigDecimal {
        var halvings = 0
        var r = z
        while (r.abs() > BigDecimal("0.5")) {
            r = r.divide(BigDecimal(2), mc)
            halvings++
        }
        var term = BigDecimal.ONE
        var sum = BigDecimal.ONE
        val eps = BigDecimal.ONE.movePointLeft(mc.precision + 2)
        var k = 1
        while (true) {
            term = term.multiply(r, mc).divide(BigDecimal(k), mc)
            sum = sum.add(term, mc)
            if (term.abs() < eps) break
            k++
        }
        repeat(halvings) { sum = sum.multiply(sum, mc) }
        return sum
    }
}
