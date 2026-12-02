package com.example.ledgerapp.business

import com.example.ledgerapp.data.BusinessTransferEntity
import com.example.ledgerapp.data.BusinessValuationEntity

data class BusinessSummary(
    /** Money sent into the business, in paise. */
    val costMinor: Long,
    val latestValuation: BusinessValuationEntity?,
) {
    /** The latest valuation if one has been entered, otherwise the money sent in. */
    val valueMinor: Long get() = latestValuation?.amountMinor ?: costMinor
}

fun summarizeBusiness(
    transfers: List<BusinessTransferEntity>,
    valuations: List<BusinessValuationEntity>,
): BusinessSummary = BusinessSummary(
    costMinor = transfers.sumOf { it.amountMinor },
    latestValuation = valuations.maxWithOrNull(
        compareBy<BusinessValuationEntity>({ it.valuationDate }, { it.createdAt }),
    ),
)
