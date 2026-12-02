package com.example.ledgerapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.EntryAttachmentEntity
import com.example.ledgerapp.data.EntryPhotos
import com.example.ledgerapp.data.EntryRow
import com.example.ledger.core.model.Money
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Composable
fun AddPickScreen(onPick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Add entry", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        ActionTile("Money out", "Groceries, dining, fuel and more") { onPick("EXPENSE") }
        ActionTile("Money in", "Salary, bonus, refund and more") { onPick("INCOME") }
        MutedText("Every entry can carry notes. Pick a category, then fill its fields.")
    }
}

@Composable
fun CategoryPickScreen(kind: String, onPick: (String) -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(if (kind == "INCOME") "Money in category" else "Money out category", onBack)
        LinkList(categoriesFor(kind).map { category -> category to { onPick(category) } })
    }
}

/** Everything the entry form produces when saved, for both new and edited entries. */
data class EntrySave(
    val accountId: String,
    val amountText: String,
    val date: LocalDate,
    val description: String,
    val fxRate: String?,
    val storedCategory: String,
    val fieldsJson: String,
    val newPhotos: List<Uri>,
    val keptPhotoIds: List<String>,
)

@Composable
fun CategoryFormScreen(
    kind: String,
    category: String,
    accounts: List<AccountWithBalance>,
    subCategories: List<String> = emptyList(),
    /** The entry being edited, or null for a new entry. */
    initial: EntryRow? = null,
    existingPhotos: List<EntryAttachmentEntity> = emptyList(),
    onBack: () -> Unit,
    onSave: (EntrySave) -> Unit,
) {
    val fields = remember(kind, category) { fieldsFor(kind, category) }
    val saved = remember(initial?.id) { savedValues(initial?.fieldsJson) }
    val values = remember(kind, category, initial) {
        mutableStateListOf<String>().apply {
            fields.forEachIndexed { i, _ -> add(saved.getOrElse(i) { "" }) }
            // The amount and date come from the stored entry, so they are right even for older entries.
            if (initial != null) {
                fields.forEachIndexed { i, field ->
                    when (field.kind) {
                        FieldKind.AMOUNT -> this[i] = Money(initial.amountMinor, initial.currency).toDecimal().toPlainString()
                        FieldKind.DATE -> this[i] = initial.date
                        else -> Unit
                    }
                }
            }
        }
    }
    var notes by remember(kind, category, initial) { mutableStateOf(savedNotes(initial?.fieldsJson)) }
    var accountIndex by remember(initial) {
        mutableIntStateOf(maxOf(0, accounts.indexOfFirst { it.account.id == initial?.accountId }))
    }
    var error by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val amountIndex = fields.indexOfFirst { it.kind == FieldKind.AMOUNT }
    val dateIndex = fields.indexOfFirst { it.kind == FieldKind.DATE }
    val photoIndex = fields.indexOfFirst { it.kind == FieldKind.PHOTO }
    val isIncome = kind == "INCOME"
    val accent = if (isIncome) IncomeGreen else ExpenseRed
    var rateText by remember(initial) { mutableStateOf(initial?.fxRate.orEmpty()) }
    var subCategory by remember(kind, category, initial) {
        mutableStateOf(initial?.categoryRef?.let { subCategoryOf(it) }.orEmpty())
    }
    val storedCategory = if (subCategory.isBlank()) category else category + SUB_CATEGORY_SEPARATOR + subCategory
    val selectedCurrency = accounts.getOrNull(accountIndex)?.account?.currency ?: "INR"

    // Photos: the ones already saved on this entry, and the ones picked in this session.
    val keptPhotos = remember(initial?.id) {
        mutableStateListOf<EntryAttachmentEntity>().apply { addAll(existingPhotos) }
    }
    val newPhotos = remember(initial?.id) { mutableStateListOf<Uri>() }
    var photoError by remember { mutableStateOf<String?>(null) }
    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(EntryPhotos.MAX_PER_ENTRY),
    ) { picked ->
        val room = EntryPhotos.MAX_PER_ENTRY - keptPhotos.size - newPhotos.size
        newPhotos.addAll(picked.take(room.coerceAtLeast(0)))
        photoError = if (picked.size > room) {
            "Only ${EntryPhotos.MAX_PER_ENTRY} photos can be attached to one entry."
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(category, onBack)
        MutedText(
            when {
                initial != null -> "Editing this entry. Saving replaces it with the changes."
                isIncome -> "Money in"
                else -> "Money out"
            },
        )
        if (subCategories.isNotEmpty()) {
            AppCard {
                Text("Sub-category", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = subCategory.isEmpty(), onClick = { subCategory = "" }, label = { Text("None") })
                    subCategories.forEach { option ->
                        FilterChip(
                            selected = subCategory == option,
                            onClick = { subCategory = if (subCategory == option) "" else option },
                            label = { Text(option) },
                        )
                    }
                }
            }
        }
        AppCard {
            Text("Account", fontWeight = FontWeight.SemiBold)
            if (accounts.isEmpty()) MutedText("Add an account first from the Accounts tab.")
            accounts.forEachIndexed { i, account ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { accountIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == accountIndex, onClick = { accountIndex = i })
                    Text(account.account.name)
                }
            }
        }
        AppCard {
            fields.forEachIndexed { i, field ->
                when (field.kind) {
                    FieldKind.AMOUNT -> OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(amountLabel(field.label, selectedCurrency)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.DATE -> DateField(
                        label = field.label,
                        value = LocalDate.parse(values[i].ifBlank { today.toString() }),
                        onChange = { values[i] = it.toString() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.TEXT -> OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(field.label) },
                        placeholder = { Text(field.hint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.CHOICE -> {
                        MutedText(field.label)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            field.options.forEach { option ->
                                FilterChip(
                                    selected = values[i] == option,
                                    onClick = { values[i] = if (values[i] == option) "" else option },
                                    label = { Text(option) },
                                )
                            }
                        }
                    }
                    // Photos are attached to the entry as a whole, so one section serves every photo field.
                    FieldKind.PHOTO -> if (i == photoIndex) {
                        PhotoSection(
                            label = field.label,
                            kept = keptPhotos,
                            added = newPhotos,
                            error = photoError,
                            onAdd = {
                                pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onRemoveKept = { keptPhotos.remove(it) },
                            onRemoveNew = { newPhotos.remove(it) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Anything to remember about this entry") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (selectedCurrency != "INR") {
            AppCard {
                MutedText("This account is in $selectedCurrency. Enter the amount in $selectedCurrency.")
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; error = null },
                    label = { Text("$selectedCurrency to INR rate for this entry") },
                    placeholder = { Text("e.g. 83.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val account = accounts.getOrNull(accountIndex)
                val amountText = if (amountIndex >= 0) values[amountIndex].trim() else ""
                val amountValue = amountText.replace(",", "").toBigDecimalOrNull()
                val date = if (dateIndex >= 0) {
                    runCatching { LocalDate.parse(values[dateIndex].ifBlank { today.toString() }) }
                        .getOrDefault(today)
                } else {
                    today
                }
                error = when {
                    account == null -> "Choose an account."
                    amountValue == null || amountValue.signum() <= 0 -> "Enter an amount greater than zero."
                    selectedCurrency != "INR" && rateText.trim().toBigDecimalOrNull()?.signum() != 1 ->
                        "Enter the $selectedCurrency to INR rate."
                    else -> null
                }
                if (error == null && account != null) {
                    onSave(
                        EntrySave(
                            accountId = account.account.id,
                            amountText = amountText.replace(",", ""),
                            date = date,
                            description = buildDescription(storedCategory, fields, values.toList(), notes),
                            fxRate = if (selectedCurrency != "INR") rateText.trim() else null,
                            storedCategory = storedCategory,
                            fieldsJson = encodeEntryValues(values.toList(), notes),
                            newPhotos = newPhotos.toList(),
                            keptPhotoIds = keptPhotos.map { it.id },
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent),
        ) {
            Text(if (initial != null) "Save changes" else "Save entry")
        }
    }
}

@Composable
private fun PhotoSection(
    label: String,
    kept: List<EntryAttachmentEntity>,
    added: List<Uri>,
    error: String?,
    onAdd: () -> Unit,
    onRemoveKept: (EntryAttachmentEntity) -> Unit,
    onRemoveNew: (Uri) -> Unit,
) {
    val count = kept.size + added.size
    Text(label, fontWeight = FontWeight.SemiBold)
    MutedText("$count of ${EntryPhotos.MAX_PER_ENTRY} photos")
    kept.forEachIndexed { index, photo ->
        PhotoRow("Photo ${index + 1} (saved)") { onRemoveKept(photo) }
    }
    added.forEachIndexed { index, uri ->
        PhotoRow("New photo ${index + 1}") { onRemoveNew(uri) }
    }
    OutlinedButton(
        onClick = onAdd,
        enabled = count < EntryPhotos.MAX_PER_ENTRY,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Add photos") }
    error?.let { Text(it, color = ExpenseRed) }
}

@Composable
private fun PhotoRow(text: String, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.weight(1f))
        TextButton(onClick = onRemove) { Text("Remove", color = ExpenseRed) }
    }
}

/** The sub-category part of a stored category reference, or "" when there is none. */
private fun subCategoryOf(categoryRef: String): String =
    categoryRef.removePrefix(CATEGORY_REF_PREFIX).substringAfter(SUB_CATEGORY_SEPARATOR, "")

private fun encodeEntryValues(values: List<String>, notes: String): String =
    JSONObject().put("values", JSONArray(values)).put("notes", notes.trim()).toString()

private fun savedValues(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONObject(json).getJSONArray("values")
        List(array.length()) { array.optString(it, "") }
    }.getOrDefault(emptyList())
}

private fun savedNotes(json: String?): String {
    if (json.isNullOrBlank()) return ""
    return runCatching { JSONObject(json).optString("notes", "") }.getOrDefault("")
}

/** "Amount (₹)" becomes "Amount (USD)" when the entry is in a foreign-currency account. */
private fun amountLabel(label: String, currency: String): String =
    if (currency == "INR") label else label.replace("₹", currency)
