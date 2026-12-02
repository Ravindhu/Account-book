package com.example.ledgerapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.reminders.Reminder
import com.example.ledgerapp.reminders.ReminderGroup

private val BellCountColor = Color(0xFFFDE68A)

/** Top bar shown on the main tabs: app name on the left, alert bell with its count on the right. */
@Composable
fun AlertsBar(count: Int, onAlerts: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Teal)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Account Book", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
        Row(
            modifier = Modifier.clickable(onClick = onAlerts).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🔔", style = MaterialTheme.typography.titleLarge)
            if (count > 0) {
                Text(
                    " $count",
                    fontWeight = FontWeight.Bold,
                    color = BellCountColor,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun ReminderScreen(reminders: List<Reminder>, leadDays: Int, onBack: () -> Unit, onOpen: (Reminder) -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Reminders", onBack)
        if (reminders.isEmpty()) {
            AppCard { MutedText("No reminders. Nothing is due in the next $leadDays days.") }
        }
        ReminderGroup.entries.forEach { group ->
            val items = reminders.filter { it.group == group }
            if (items.isNotEmpty()) {
                Text(group.label, fontWeight = FontWeight.SemiBold)
                AppCard {
                    items.forEach { reminder ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (reminder.target != null) Modifier.clickable { onOpen(reminder) } else Modifier)
                                .padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.text, fontWeight = FontWeight.SemiBold)
                                MutedText(reminder.whenText)
                            }
                            Text(reminder.kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        MutedText(
            "Shows due dates within $leadDays days: obligations, recurring entries to confirm, " +
                "loans and pledges. Also shows inventory that needs a fresh valuation.",
        )
    }
}
