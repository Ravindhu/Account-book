package com.example.ledgerapp.ui

import androidx.compose.runtime.Composable
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.data.PledgeEntity

private val RELEASE_FIELDS = listOf(
    AssetField("date", FormField(FieldKind.DATE, "Release date")),
    AssetField("principal", FormField(FieldKind.AMOUNT, "Loan principal repaid (₹)")),
    AssetField("interest", FormField(FieldKind.AMOUNT, "Interest paid on the loan (₹)")),
    AssetField("appraiser", FormField(FieldKind.AMOUNT, "Appraiser charges (₹)")),
)

/** A pledge is released once its loan is closed. Its record keeps the release figures. */
fun isReleased(pledge: PledgeEntity): Boolean =
    decodeAssetFields(pledge.fieldsJson)["status"] == "RELEASED"

/** Interest plus appraiser charges paid when the loan closed, in paise. */
fun releaseCost(pledge: PledgeEntity): Long {
    val fields = decodeAssetFields(pledge.fieldsJson)
    return parseRupees(fields["releaseInterest"]) + parseRupees(fields["releaseAppraiser"])
}

fun releaseDate(pledge: PledgeEntity): String = decodeAssetFields(pledge.fieldsJson)["releaseDate"].orEmpty()

@Composable
fun PledgeReleaseScreen(
    onBack: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    SimpleForm(
        title = "Release pledge",
        fields = RELEASE_FIELDS,
        onBack = onBack,
        validate = { v ->
            when {
                v["date"].isNullOrBlank() -> "Pick the release date."
                parseRupees(v["principal"]) <= 0L -> "Enter the principal repaid."
                else -> null
            }
        },
        onSave = onSave,
    )
}
