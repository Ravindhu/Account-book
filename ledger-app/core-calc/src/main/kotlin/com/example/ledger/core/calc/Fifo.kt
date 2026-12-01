package com.example.ledger.core.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate

/** An open tax lot. Quantities are micro-units (1 unit = 1_000_000). Unit cost is minor units per whole unit, fees included. */
data class Lot(
    val id: String,
    val acquiredOn: LocalDate,
    val remainingMicro: Long,
    val unitCostMinor: BigDecimal,
)

/** Part of a sale matched against one lot. */
data class Consumption(
    val lotId: String,
    val qtyMicro: Long,
    val costMinor: Long,
    val proceedsMinor: Long,
) {
    val gainMinor: Long get() = proceedsMinor - costMinor
}

data class SellResult(
    val consumptions: List<Consumption>,
    val lotsAfter: List<Lot>,
    val realizedGainMinor: Long,
)

/**
 * FIFO lot matching (CALCULATIONS.md section 1).
 * Each lot's share of net proceeds is rounded HALF_EVEN; the last lot takes the remainder so totals always match.
 */
object Fifo {

    private val MICRO = BigDecimal("1000000")
    private val MC = MathContext(40, RoundingMode.HALF_EVEN)

    /**
     * @param lots open lots in acquisition order (earliest first)
     * @param qtyMicro quantity sold, must be positive and at most the open quantity
     * @param netProceedsMinor price × qty minus fees and taxes, in minor units
     */
    fun sell(lots: List<Lot>, qtyMicro: Long, netProceedsMinor: Long): SellResult {
        require(qtyMicro > 0) { "Sell quantity must be positive" }
        val open = lots.sumOf { it.remainingMicro }
        require(qtyMicro <= open) { "Cannot sell $qtyMicro; only $open open" }

        val consumptions = mutableListOf<Consumption>()
        val remainingLots = mutableListOf<Lot>()
        var need = qtyMicro
        var proceedsSoFar = 0L

        for (lot in lots) {
            if (need == 0L) {
                remainingLots.add(lot)
                continue
            }
            val take = minOf(lot.remainingMicro, need)
            val cost = lot.unitCostMinor
                .multiply(BigDecimal.valueOf(take), MC)
                .divide(MICRO, 0, RoundingMode.HALF_EVEN)
                .longValueExact()
            val proceeds = if (take == qtyMicro) {
                netProceedsMinor - proceedsSoFar
            } else {
                BigDecimal.valueOf(netProceedsMinor).multiply(BigDecimal.valueOf(take), MC)
                    .divide(BigDecimal.valueOf(qtyMicro), 0, RoundingMode.HALF_EVEN)
                    .longValueExact()
            }
            consumptions.add(Consumption(lot.id, take, cost, proceeds))
            proceedsSoFar += proceeds
            need -= take
            val left = lot.remainingMicro - take
            if (left > 0) remainingLots.add(lot.copy(remainingMicro = left))
        }

        // The last consumption carries the rounding remainder so proceeds add up exactly.
        val sumProceeds = consumptions.sumOf { it.proceedsMinor }
        if (consumptions.isNotEmpty() && sumProceeds != netProceedsMinor) {
            val last = consumptions.removeAt(consumptions.lastIndex)
            consumptions.add(last.copy(proceedsMinor = last.proceedsMinor + (netProceedsMinor - sumProceeds)))
        }

        val realized = consumptions.sumOf { it.gainMinor }
        return SellResult(consumptions, remainingLots, realized)
    }
}
