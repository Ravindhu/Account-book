package com.example.ledgerapp.trading

import com.example.ledgerapp.data.TradeEntity

data class Holding(
    val symbol: String,
    val quantity: Double,
    /** Average-cost basis of the shares still held, including charges, in paise. */
    val costMinor: Long,
    val priceMinor: Long?,
    val valueMinor: Long?,
    val unrealisedMinor: Long?,
    /** Gain or loss locked in by sales of this symbol, in paise. */
    val realisedMinor: Long,
)

private const val EPS = 1e-9

/**
 * Holdings by symbol, using the average-cost method. Trades are applied in date order.
 * Sales above the quantity held are ignored.
 */
fun holdingsOf(trades: List<TradeEntity>, prices: Map<String, Long>): List<Holding> =
    trades.groupBy { it.symbol }.map { (symbol, list) ->
        var qty = 0.0
        var cost = 0L
        var realised = 0L
        list.sortedWith(compareBy({ it.tradeDate }, { it.createdAt })).forEach { t ->
            if (t.side == "BUY") {
                qty += t.quantity
                cost += Math.round(t.quantity * t.priceMinor) + t.chargesMinor
            } else if (qty > EPS) {
                val sold = minOf(t.quantity, qty)
                val costOfSold = Math.round(cost / qty * sold)
                val chargesOfSold = if (t.quantity > 0) Math.round(t.chargesMinor * (sold / t.quantity)) else t.chargesMinor
                val proceeds = Math.round(sold * t.priceMinor) - chargesOfSold
                realised += proceeds - costOfSold
                cost -= costOfSold
                qty -= sold
            }
            if (qty <= EPS) {
                qty = 0.0
                cost = 0L
            }
        }
        val price = prices[symbol]
        val value = if (price != null && qty > EPS) Math.round(qty * price) else null
        Holding(
            symbol = symbol,
            quantity = qty,
            costMinor = cost,
            priceMinor = price,
            valueMinor = value,
            unrealisedMinor = value?.let { it - cost },
            realisedMinor = realised,
        )
    }.sortedBy { it.symbol }
