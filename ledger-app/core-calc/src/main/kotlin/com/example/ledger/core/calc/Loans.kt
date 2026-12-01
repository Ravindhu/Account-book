package com.example.ledger.core.calc

import com.example.ledger.core.model.Money
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Section 9: overdue days and penalty. */
object Overdue {

    /** overdue_days = max(0, asOf − dueDate). */
    fun days(dueDate: LocalDate, asOf: LocalDate): Long =
        maxOf(0L, ChronoUnit.DAYS.between(dueDate, asOf))

    /**
     * penalty = overdueBase × penaltyRate × days / 365, capped at [capMinor] if set.
     * Uses the same Actual/365 simple interest as section 4.
     */
    fun penalty(overdueBase: Money, penaltyRateMicro: Long, days: Long, capMinor: Long?): Money {
        val raw = Interest.simple(overdueBase, penaltyRateMicro, days)
        if (capMinor == null || raw.minor <= capMinor) return raw
        return Money(capMinor, raw.currency)
    }
}

/** Result of splitting one payment (section 8). */
data class Allocation(
    val penaltyMinor: Long,
    val interestMinor: Long,
    val principalMinor: Long,
    val overpaymentMinor: Long,
)

/** Section 8: penalty first, then accrued interest, then principal. Overpayment only when allowed. */
object RepaymentAllocator {

    fun allocate(
        payment: Money,
        outstandingPrincipal: Money,
        penaltyDue: Money,
        accruedInterestDue: Money,
        overpaymentAllowed: Boolean,
    ): Allocation {
        require(payment.minor > 0) { "Payment must be positive" }
        require(payment.currency == outstandingPrincipal.currency &&
            payment.currency == penaltyDue.currency &&
            payment.currency == accruedInterestDue.currency) { "Currency mismatch" }

        var remaining = payment.minor
        val penalty = minOf(remaining, penaltyDue.minor).coerceAtLeast(0L)
        remaining -= penalty
        val interest = minOf(remaining, accruedInterestDue.minor).coerceAtLeast(0L)
        remaining -= interest
        val principal = minOf(remaining, outstandingPrincipal.minor).coerceAtLeast(0L)
        remaining -= principal
        require(remaining == 0L || overpaymentAllowed) {
            "Payment exceeds what is due by $remaining; overpayment needs the explicit flag"
        }
        return Allocation(penalty, interest, principal, remaining)
    }
}
