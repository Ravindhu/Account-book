package com.example.ledgerapp.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.networth.NetWorthReport

/**
 * Switch on a module screen that decides whether the module counts in the net worth summary.
 * Liquidity is not changed by it.
 */
@Composable
fun NetWorthToggle(module: String, title: String = "Include in net worth summary") {
    val included = module !in AppSettings.excludedModules
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                MutedText(if (included) "Counted in the net worth total" else "Left out of the net worth total")
            }
            Switch(
                checked = included,
                onCheckedChange = { AppSettings.setModuleIncluded(module, it) },
            )
        }
    }
}

@Composable
fun NetWorthReportScreen(report: NetWorthReport?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Full net worth report", onBack)
        if (report == null) {
            MutedText("Loading your figures.")
        } else {
            AppCard {
                MutedText("Net worth")
                Text(
                    formatInr(report.netWorthMinor),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                MutedText("Assets less amounts owed, counting only the modules that are switched on.")
            }
            AppCard {
                Text("Liquidity", fontWeight = FontWeight.SemiBold)
                report.liquidityParts.forEach { part ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(part.label, modifier = Modifier.weight(1f))
                        Text(formatInr(part.valueMinor))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Liquidity total", fontWeight = FontWeight.SemiBold)
                    Text(formatInr(report.liquidityMinor), fontWeight = FontWeight.SemiBold)
                }
                MutedText("Not changed by the switches on each screen.")
            }
            report.modules.groupBy { it.group }.forEach { (group, modules) ->
                val groupTotal = modules.filter { it.included }.sumOf { it.valueMinor }
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(group, fontWeight = FontWeight.SemiBold)
                        Text(formatInr(groupTotal), fontWeight = FontWeight.SemiBold)
                    }
                    modules.forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.label)
                                if (!m.included) MutedText("Left out of the total")
                            }
                            Text(
                                formatInr(m.valueMinor),
                                color = if (m.valueMinor < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
