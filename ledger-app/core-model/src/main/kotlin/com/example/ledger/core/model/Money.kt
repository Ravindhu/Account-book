package com.example.ledger.core.model

import java.math.BigDecimal
import java.math.RoundingMode

/** Money in minor units (paise for INR). Never a float. */
data class Money(val minor: Long, val currency: String) {

    init {
        require(currency.length == 3 && currency.all { it.isUpperCase() }) { "Invalid currency code: $currency" }
    }

    operator fun plus(other: Money): Money {
        require(currency == other.currency) { "Currency mismatch: $currency vs ${other.currency}" }
        return Money(Math.addExact(minor, other.minor), currency)
    }

    operator fun minus(other: Money): Money {
        require(currency == other.currency) { "Currency mismatch: $currency vs ${other.currency}" }
        return Money(Math.subtractExact(minor, other.minor), currency)
    }

    operator fun unaryMinus(): Money = Money(-minor, currency)

    fun toDecimal(): BigDecimal = BigDecimal.valueOf(minor, Currencies.exponentOf(currency))

    companion object {
        fun zero(currency: String) = Money(0L, currency)

        /** Rounds HALF_EVEN to the currency's minor-unit exponent. */
        fun fromDecimal(amount: BigDecimal, currency: String): Money {
            val scale = Currencies.exponentOf(currency)
            val scaled = amount.setScale(scale, RoundingMode.HALF_EVEN)
            return Money(scaled.movePointRight(scale).longValueExact(), currency)
        }
    }
}

object Currencies {
    // Subset for v1; extend from the ISO 4217 list when needed (see DECISIONS.md).
    private val exponents = mapOf("INR" to 2, "USD" to 2, "EUR" to 2, "GBP" to 2, "JPY" to 0, "KWD" to 3)

    fun exponentOf(currency: String): Int =
        exponents[currency] ?: throw IllegalArgumentException("Unsupported currency: $currency")
}
