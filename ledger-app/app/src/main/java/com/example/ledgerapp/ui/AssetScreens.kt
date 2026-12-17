package com.example.ledgerapp.ui

import com.example.ledgerapp.assets.parseRupees
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.example.ledgerapp.networth.NetWorthModules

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.chits.pctText
import com.example.ledgerapp.assets.AssetType
import com.example.ledgerapp.assets.calcAsset
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.data.AssetEntity
import java.time.LocalDate

@Composable
fun AssetsScreen(
    assets: List<AssetEntity>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val asOf = remember { LocalDate.now() }
    val parsed = assets.map { entity ->
        val type = AssetType.valueOf(entity.type)
        Triple(entity, type, calcAsset(type, decodeAssetFields(entity.fieldsJson), asOf))
    }
    val total = parsed.sumOf { it.third.value ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Assets", onBack)
        NetWorthToggle(NetWorthModules.ASSETS, "Assets in net worth")
        AppCard {
            MutedText("Net total, all assets")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Chit funds without a valuation are not counted.")
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add asset") }
        AssetType.entries.forEach { type ->
            val group = parsed.filter { it.second == type }
            if (group.isNotEmpty()) {
                val subtotal = group.sumOf { it.third.value ?: 0L }
                Text("${type.label} · net ${formatInr(subtotal)}", fontWeight = FontWeight.SemiBold)
                AppCard {
                    group.forEach { (entity, _, workings) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(entity.id) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entity.name, fontWeight = FontWeight.SemiBold)
                                if (workings.deductionLabel.isNotBlank()) {
                                    MutedText("${workings.deductionLabel}: ${formatInr(workings.deduction)}")
                                }
                            }
                            Text(workings.value?.let { formatInr(it) } ?: "Not valued", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Text("Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        AppCard {
            AssetType.entries.forEach { type ->
                val group = parsed.filter { it.second == type }
                if (group.isNotEmpty()) {
                    val subtotal = group.sumOf { it.third.value ?: 0L }
                    val share = if (total > 0L) subtotal * 100 / total else 0L
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(type.label, fontWeight = FontWeight.SemiBold)
                            MutedText("${group.size} item(s) · $share% of total")
                        }
                        Text(formatInr(subtotal), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", fontWeight = FontWeight.SemiBold)
                Text(formatInr(total), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AssetPickScreen(onPick: (AssetType) -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Pick the asset type", onBack)
        AssetType.entries.forEach { type ->
            ActionTile(type.label, type.hint) { onPick(type) }
        }
    }
}

@Composable
fun AssetFormScreen(
    type: AssetType,
    onBack: () -> Unit,
    onSave: (name: String, values: Map<String, String>) -> Unit,
) {
    val values = remember(type) { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("New ${type.label.lowercase()}", onBack)
        AppCard {
            type.fields.forEach { asset ->
                AssetFieldInput(asset.field, values[asset.key].orEmpty()) {
                    values[asset.key] = it
                    error = null
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val name = values["name"].orEmpty().trim()
                if (name.isEmpty()) {
                    error = "Enter a name."
                    return@Button
                }
                onSave(name, values.toMap())
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Teal),
        ) {
            Text("Save")
        }
    }
}

@Composable
fun AssetFieldInput(field: FormField, value: String, onChange: (String) -> Unit) {
    when (field.kind) {
        FieldKind.AMOUNT -> OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(field.label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        FieldKind.DATE -> DateField(
            label = field.label,
            value = runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now()),
            onChange = { onChange(it.toString()) },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldKind.PHOTO -> Unit
        FieldKind.TEXT -> OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(field.label) },
            placeholder = { Text(field.hint) },
            singleLine = true,
            keyboardOptions = if (field.hint.startsWith("e.g. 1") || field.label.contains("%") || field.label.contains("(months)") || field.label.contains("Tenure")) {
                KeyboardOptions(keyboardType = KeyboardType.Decimal)
            } else {
                KeyboardOptions.Default
            },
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
                        selected = value == option,
                        onClick = { onChange(option) },
                        label = { Text(option) },
                    )
                }
            }
        }
    }
}

@Composable
fun AssetDetailScreen(asset: AssetEntity, onBack: () -> Unit, onRevalue: (Long, LocalDate) -> Unit) {
    val type = AssetType.valueOf(asset.type)
    val workings = calcAsset(type, decodeAssetFields(asset.fieldsJson))
    var showRevalue by remember { mutableStateOf(false) }
    var newValueText by remember { mutableStateOf("") }
    var valuationDate by remember { mutableStateOf(LocalDate.now()) }
    var revalueError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(asset.name, onBack)
        AppCard {
            MutedText(type.label)
            Text(
                workings.value?.let { formatInr(it) } ?: "Not valued",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            MutedText("Net value after deductions")
        }
        Button(
            onClick = {
                newValueText = ""
                valuationDate = LocalDate.now()
                revalueError = null
                showRevalue = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Update value") }
        workings.returns?.let { r ->
            AppCard {
                Text("Return", fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("In total")
                    Text(pctText(r.total), fontWeight = FontWeight.SemiBold, color = if (r.total < 0) ExpenseRed else IncomeGreen)
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("A year")
                    Text(pctText(r.annual), fontWeight = FontWeight.SemiBold, color = if ((r.annual ?: 0.0) < 0) ExpenseRed else IncomeGreen)
                }
                r.note?.let { MutedText(it) }
            }
        }
        if (showRevalue) {
            val newMinor = parseRupees(newValueText)
            val bookValue = workings.value ?: 0L
            val delta = newMinor - bookValue
            AlertDialog(
                onDismissRequest = { showRevalue = false },
                title = { Text("Update value") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateField(
                            label = "Valuation date",
                            value = valuationDate,
                            onChange = { valuationDate = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newValueText,
                            onValueChange = {
                                newValueText = it
                                revalueError = null
                            },
                            label = { Text("New market value (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MutedText("Current book value: ${workings.value?.let { formatInr(it) } ?: "Not valued"}")
                        if (newValueText.isNotBlank()) {
                            Text(
                                "Gain or loss: " + (if (delta < 0L) "−" else "+") + formatInr(kotlin.math.abs(delta)),
                                fontWeight = FontWeight.SemiBold,
                                color = if (delta < 0L) ExpenseRed else IncomeGreen,
                            )
                        }
                        MutedText("This is not cash. No bank or cash balance changes.")
                        revalueError?.let { Text(it, color = ExpenseRed) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newValueText.isBlank()) {
                            revalueError = "Enter the new market value."
                            return@TextButton
                        }
                        onRevalue(newMinor, valuationDate)
                        showRevalue = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showRevalue = false }) { Text("Cancel") } },
            )
        }
        AppCard {
            Text("Workings", fontWeight = FontWeight.SemiBold)
            workings.rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(row.label, fontWeight = if (row.total) FontWeight.SemiBold else FontWeight.Normal)
                    Text(
                        row.amount?.let { formatInr(it) } ?: "Not valued",
                        color = if (row.minus) ExpenseRed else Color.Unspecified,
                    )
                }
            }
        }
    }
}
