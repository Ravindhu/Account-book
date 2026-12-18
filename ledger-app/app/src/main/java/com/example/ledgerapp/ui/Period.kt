package com.example.ledgerapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

enum class PeriodKey(val label: String) {
    THIS_MONTH("This month"),
    LAST_3("Last 3 months"),
    LAST_6("Last 6 months"),
    LAST_12("Last 12 months"),
    FINANCIAL_YEAR("This financial year"),
    CUSTOM("Custom"),
}

data class DateRange(val from: LocalDate, val to: LocalDate) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(from) && !date.isAfter(to)
}

fun rangeFor(key: PeriodKey, today: LocalDate, customFrom: LocalDate, customTo: LocalDate): DateRange =
    when (key) {
        PeriodKey.THIS_MONTH -> DateRange(today.withDayOfMonth(1), today)
        PeriodKey.LAST_3 -> DateRange(today.minusMonths(2).withDayOfMonth(1), today)
        PeriodKey.LAST_6 -> DateRange(today.minusMonths(5).withDayOfMonth(1), today)
        PeriodKey.LAST_12 -> DateRange(today.minusMonths(11).withDayOfMonth(1), today)
        PeriodKey.FINANCIAL_YEAR -> {
            val start = if (today.monthValue >= 4) LocalDate.of(today.year, 4, 1) else LocalDate.of(today.year - 1, 4, 1)
            DateRange(start, today)
        }
        PeriodKey.CUSTOM -> if (customFrom.isAfter(customTo)) DateRange(customTo, customFrom) else DateRange(customFrom, customTo)
    }

/** Holds the period filter shared by Home and the breakdown screens. */
class PeriodState {
    var key by mutableStateOf(PeriodKey.THIS_MONTH)
    var customFrom by mutableStateOf(LocalDate.now().withDayOfMonth(1))
    var customTo by mutableStateOf(LocalDate.now())

    fun range(today: LocalDate = LocalDate.now()): DateRange = rangeFor(key, today, customFrom, customTo)

    fun label(): String =
        if (key == PeriodKey.CUSTOM) "$customFrom to $customTo" else key.label
}

@Composable
fun PeriodBar(period: PeriodState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PeriodKey.entries.forEach { key ->
                FilterChip(
                    selected = period.key == key,
                    onClick = { period.key = key },
                    label = { Text(key.label) },
                )
            }
        }
        if (period.key == PeriodKey.CUSTOM) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateField(
                    label = "From (yyyy-mm-dd)",
                    value = period.customFrom,
                    onChange = { period.customFrom = it },
                    modifier = Modifier.weight(1f),
                )
                DateField(
                    label = "To (yyyy-mm-dd)",
                    value = period.customTo,
                    onChange = { period.customTo = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun DateField(label: String, value: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input
            runCatching { LocalDate.parse(input) }.onSuccess(onChange)
        },
        label = { Text(label) },
        singleLine = true,
        modifier = modifier,
    )
}
