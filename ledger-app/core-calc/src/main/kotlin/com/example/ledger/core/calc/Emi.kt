package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Section 6 (EMI, reducing balance) and section 7 (amortization). */
object Emi {

    private val MICRO = BigDecimal("1000000")
    private val MC = MathContext(30, RoundingMode.HALF_EVEN)

    /** EMI = P × i × (1+i)^N / ((1+i)^N − 1), i = annualRate / 12. Rounded to paise. */
    fun monthlyInstallment(principal: Money, annualRateMicro: Long, months: Int): Money {
        require(months > 0) { "Months must be positive" }
        require(principal.minor > 0) { "Principal must be positive" }
        require(annualRateMicro >= 0) { "Rate must not be negative" }
        val p = principal.toDecimal()
        if (annualRateMicro == 0L) {
            return Money.fromDecimal(p.divide(BigDecimal(months), MC), principal.currency)
        }
        val i = BigDecimal.valueOf(annualRateMicro).divide(MICRO, MC).divide(BigDecimal("12"), MC)
        val growth = BigDecimal.ONE.add(i, MC).pow(months, MC)
        val emi = p.multiply(i, MC).multiply(growth, MC).divide(growth.subtract(BigDecimal.ONE, MC), MC)
        return Money.fromDecimal(emi, principal.currency)
    }
}
