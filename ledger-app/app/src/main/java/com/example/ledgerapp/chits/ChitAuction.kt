package com.example.ledgerapp.chits

import com.example.ledger.core.calc.AuctionTerms
import com.example.ledger.core.calc.PaymentModel
import com.example.ledger.core.calc.StageInput
import com.example.ledger.core.calc.StageRow
import com.example.ledger.core.calc.computeAuction
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.ChitStageEntity
import java.time.YearMonth

/** Auction terms of a stored chit. The chit value is the monthly amount times the number of instalments. */
fun auctionTermsOf(c: ChitEntity): AuctionTerms = AuctionTerms(
    chitValueMinor = poolOf(c),
    instalments = c.total,
    intervalMonths = everyOf(c),
    minBidPct = c.minBid,
    commissionPct = c.commPct,
    borrowRatePct = c.borrowRatePct,
    reinvestRatePct = c.reinvestRatePct,
    model = c.paymentModel ?: PaymentModel.PERIOD,
    lendRatePct = c.lendRatePct,
    lendReinvestPct = c.lendReinvestPct,
    tickSizeMinor = c.tickSizeMinor,
)

/** Month of the first auction, from the first instalment date. Null when no date is set. */
fun firstAuctionMonthOf(c: ChitEntity): YearMonth? =
    c.startDate?.let { runCatching { YearMonth.parse(it.take(7)) }.getOrNull() }

/** Stage inputs in stage order (index 0 is stage 1). Stages without a saved row use automatic values. */
fun stageInputsOf(c: ChitEntity, stages: List<ChitStageEntity>): List<StageInput> {
    val byNo = stages.filter { it.chitId == c.id }.associateBy { it.stageNo }
    return (1..c.total.coerceAtLeast(1)).map { n ->
        val row = byNo[n]
        StageInput(
            discountMinor = row?.discountMinor,
            monthsForBid = row?.monthsForBid,
            gapMonths = row?.gapMonths,
            monthlyPaidMinor = row?.instalmentOverrideMinor,
            lendMonths = row?.lendMonths,
        )
    }
}

/** Auction and lending analysis of one chit, one row per stage. */
fun analyseAuction(c: ChitEntity, stages: List<ChitStageEntity>): List<StageRow> =
    computeAuction(auctionTermsOf(c), stageInputsOf(c, stages), firstAuctionMonthOf(c))

/** One line for the chit list: the stage with the best MIRR, or a note when there is none. */
fun bestStageText(rows: List<StageRow>): String {
    val best = rows.filter { it.mirr != null }.maxByOrNull { it.mirr!! }
    return if (best == null) "No stage has a MIRR yet"
    else "Best stage ${best.no}, MIRR ${pctText(best.mirr)} a year"
}

const val MODEL_FLAT_LABEL = "Winner pays their stage instalment every period"
const val MODEL_PERIOD_LABEL = "Each period's own instalment"

/** The form label for a stored payment model. */
fun paymentModelLabel(model: String?): String =
    if (model == PaymentModel.FLAT) MODEL_FLAT_LABEL else MODEL_PERIOD_LABEL

/** The stored payment model for a form label. Anything else is "period". */
fun paymentModelFromLabel(label: String?): String =
    if (label == MODEL_FLAT_LABEL) PaymentModel.FLAT else PaymentModel.PERIOD
