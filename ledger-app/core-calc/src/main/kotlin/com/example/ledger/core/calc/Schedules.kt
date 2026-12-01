package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class ScheduleRow(
    val period: Int,
    val openingMinor: Long,
    val interestMinor: Long,
    val principalMinor: Long,
    val closingMinor: Long,
)

/** Section 7 (amortization) and section 10b (recurring deposits). */
object Schedules {

    private val MICRO = BigDecimal("1000000")
    private val MC = MathContext(40, RoundingMode.HALF_EVEN)

    /**
     * Reducing-balance schedule for an EMI loan. Each row is rounded to paise.
     * The last row repays the remaining opening balance, so the closing balance is exactly zero.
     */
    fun amortization(principal: Money, annualRateMicro: Long, months: Int): List<ScheduleRow> {
        val emi = Emi.monthlyInstallment(principal, annualRateMicro, months)
        val i = BigDecimal.valueOf(annualRateMicro).divide(MICRO, MC).divide(BigDecimal(12), MC)
        val rows = mutableListOf<ScheduleRow>()
        var opening = principal.minor
        for (k in 1..months) {
            val interest = BigDecimal.valueOf(opening).multiply(i, MC).setScale(0, RoundingMode.HALF_EVEN).toLong()
            val principalPart = if (k == months) opening else emi.minor - interest
            val closing = opening - principalPart
            rows.add(ScheduleRow(k, opening, interest, principalPart, closing))
            opening = closing
        }
        return rows
    }

    /**
     * Fixed deposit maturity (section 10): principal plus compound interest over the tenure.
     * Simple-interest FDs use [Interest.simple] instead.
     */
    fun fdMaturity(principal: Money, annualRateMicro: Long, compoundingPerYear: Int, days: Long): Money {
        val interest = Interest.compound(principal, annualRateMicro, compoundingPerYear, days)
        return Money(principal.minor + interest.minor, principal.currency)
    }

    /**
     * Recurring deposit maturity (section 10b): M = P × (1+i) × ((1+i)^n − 1) / i, i = r/12.
     * Returns maturity in minor units, rounded HALF_EVEN.
     */
    fun rdMaturity(installment: Money, annualRateMicro: Long, months: Int): Money {
        require(months > 0) { "Tenure must be positive" }
        val p = installment.toDecimal()
        if (annualRateMicro == 0L) {
            return Money.fromDecimal(p.multiply(BigDecimal(months), MC), installment.currency)
        }
        val i = BigDecimal.valueOf(annualRateMicro).divide(MICRO, MC).divide(BigDecimal(12), MC)
        val growth = BigDecimal.ONE.add(i, MC).pow(months, MC)
        val maturity = p.multiply(BigDecimal.ONE.add(i, MC), MC)
            .multiply(growth.subtract(BigDecimal.ONE, MC), MC)
            .divide(i, MC)
        return Money.fromDecimal(maturity, installment.currency)
    }
}
