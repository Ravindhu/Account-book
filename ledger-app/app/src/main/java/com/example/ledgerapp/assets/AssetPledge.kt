package com.example.ledgerapp.assets

import java.time.LocalDate

/** What the user enters to pledge an asset as security for a loan. Amounts are in paise. */
data class AssetPledgeDraft(
    val lender: String,
    val sanctionedMinor: Long,
    val feeMinor: Long,
    val accountId: String,
    val ratePct: Double,
    val startDate: LocalDate,
)

/** What the user enters to record a repayment. Principal reduces the loan; interest is an expense. */
data class PledgeRepaymentDraft(
    val date: LocalDate,
    val principalMinor: Long,
    val interestMinor: Long,
    val accountId: String,
)

/** Returns the reason a pledge cannot be saved, or null when it can. */
fun pledgeProblem(draft: AssetPledgeDraft): String? = when {
    draft.lender.isBlank() -> "Enter the lender's name."
    draft.sanctionedMinor <= 0L -> "Enter the loan amount."
    draft.feeMinor < 0L -> "The processing fee cannot be negative."
    draft.feeMinor >= draft.sanctionedMinor -> "The processing fee must be less than the loan amount."
    draft.ratePct < 0.0 || draft.ratePct.isNaN() -> "Enter a valid interest rate."
    draft.accountId.isBlank() -> "Choose the account the money goes into."
    else -> null
}

/** Returns the reason a repayment cannot be saved, or null when it can. */
fun repaymentProblem(draft: PledgeRepaymentDraft, outstandingMinor: Long, accountBalanceMinor: Long): String? = when {
    draft.principalMinor < 0L || draft.interestMinor < 0L -> "Amounts cannot be negative."
    draft.principalMinor + draft.interestMinor <= 0L -> "Enter a principal or interest amount."
    draft.principalMinor > outstandingMinor -> "The principal is more than the amount still owed."
    draft.accountId.isBlank() -> "Choose the account the payment is made from."
    draft.principalMinor + draft.interestMinor > accountBalanceMinor -> "That account does not have enough money for this payment."
    else -> null
}

/**
 * Interest that has built up since [since] on the amount still owed. This is an estimate for display only:
 * nothing is booked until a repayment is recorded.
 */
fun accruedInterestEstimate(outstandingMinor: Long, ratePct: Double, since: LocalDate, asOf: LocalDate): Long {
    val days = java.time.temporal.ChronoUnit.DAYS.between(since, asOf)
    if (days <= 0L || outstandingMinor <= 0L || ratePct <= 0.0) return 0L
    return kotlin.math.round(outstandingMinor * ratePct / 100.0 * days / 365.0).toLong()
}
