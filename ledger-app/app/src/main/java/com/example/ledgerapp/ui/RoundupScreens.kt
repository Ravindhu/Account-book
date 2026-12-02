package com.example.ledgerapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.data.SubCategoryEntity
import com.example.ledgerapp.roundup.roundupByMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ROUNDUP_CHOICES = listOf(0 to "Off", 10 to "₹10", 50 to "₹50", 100 to "₹100")

/** Tracks how much each expense would have been rounded up. Nothing is moved between accounts. */
@Composable
fun RoundupScreen(entries: List<EntryRow>, onBack: () -> Unit) {
    val unit = AppSettings.roundupUnit
    val months = roundupByMonth(entries, unit)
    val total = months.sumOf { it.roundupMinor }
    val monthName = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Roundup tracker", onBack)
        AppCard {
            MutedText("Each expense is rounded up to the chosen amount. The difference is tracked here; no money is moved.")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ROUNDUP_CHOICES.forEach { (value, label) ->
                    FilterChip(
                        selected = unit == value,
                        onClick = { AppSettings.updateRoundupUnit(value) },
                        label = { Text(label) },
                    )
                }
            }
        }
        AppCard {
            MutedText("Total rounded up")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText(if (unit == 0) "Roundup is off. Choose an amount above to track it." else "Rounding each expense up to the next ₹$unit")
        }
        if (months.isEmpty()) AppCard { MutedText("No expenses to round yet.") }
        months.forEach { m ->
            AppCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.month.format(monthName), fontWeight = FontWeight.SemiBold)
                        MutedText("${m.entries} expenses · spent ${formatInr(m.expenseMinor)}")
                    }
                    Text(formatInr(m.roundupMinor), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SubCategoriesScreen(
    parent: String,
    subs: List<SubCategoryEntity>,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Sub-categories of $parent", onBack)
        AppCard {
            MutedText("Entries under $parent can be filed under one of these, for example Diesel, Maintenance or FASTag.")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New sub-category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onAdd(name); name = "" }) { Text("Add") }
            }
        }
        if (subs.isEmpty()) AppCard { MutedText("No sub-categories yet.") }
        subs.forEach { sub ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(sub.name, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onDelete(sub.id) }) { Text("Delete") }
                }
            }
        }
    }
}
