package com.example.ledgerapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    lockOn: Boolean,
    onSetLock: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    themeMode: ThemeMode,
    onSetTheme: (ThemeMode) -> Unit,
    autoLockMinutes: Int,
    onSetAutoLock: (Int) -> Unit,
    blockCapture: Boolean,
    onSetBlockCapture: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Settings", onBack)
        AppCard {
            Text("App lock", fontWeight = FontWeight.SemiBold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lock app with fingerprint")
                    MutedText("Asks for your fingerprint or screen lock each time you open the app or return to it.")
                }
                Switch(checked = lockOn, onCheckedChange = onSetLock)
            }
        }
        AppCard {
            Text("Lock now", fontWeight = FontWeight.SemiBold)
            MutedText(
                if (lockOn) {
                    "Locks the app straight away. Your fingerprint or screen lock opens it again."
                } else {
                    "Turn on the app lock above to use this."
                },
            )
            Button(onClick = onLockNow, enabled = lockOn, modifier = Modifier.fillMaxWidth()) {
                Text("Lock app now")
            }
        }
        AppCard {
            Text("Theme", fontWeight = FontWeight.SemiBold)
            listOf(
                ThemeMode.SYSTEM to "Follow the phone",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark",
            ).forEach { (mode, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onSetTheme(mode) },
                ) {
                    RadioButton(selected = themeMode == mode, onClick = { onSetTheme(mode) })
                    Text(label)
                }
            }
        }
        AppCard {
            Text("Auto-lock", fontWeight = FontWeight.SemiBold)
            MutedText("How long the app can be away before it asks for your fingerprint again.")
            listOf(0 to "Immediately", 1 to "After 1 minute", 5 to "After 5 minutes", 15 to "After 15 minutes").forEach { (minutes, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = lockOn) { onSetAutoLock(minutes) },
                ) {
                    RadioButton(selected = autoLockMinutes == minutes, onClick = { onSetAutoLock(minutes) }, enabled = lockOn)
                    Text(label)
                }
            }
        }
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Block screenshots", fontWeight = FontWeight.SemiBold)
                    MutedText("Hides the app in screenshots, screen recordings and the recent-apps preview.")
                }
                Switch(checked = blockCapture, onCheckedChange = onSetBlockCapture)
            }
        }
        AppCard {
            Text("Reminder lead time", fontWeight = FontWeight.SemiBold)
            MutedText("Due dates this close, or closer, show up on the bell.")
            listOf(3, 7, 14).forEach { days ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { AppSettings.updateLeadDays(days) },
                ) {
                    RadioButton(selected = AppSettings.leadDays == days, onClick = { AppSettings.updateLeadDays(days) })
                    Text("$days days")
                }
            }
        }
        AppCard {
            Text("Pledge LTV warning", fontWeight = FontWeight.SemiBold)
            MutedText("A pledge whose loan is a larger share of the item's value than this is flagged.")
            listOf(60, 70, 75, 80).forEach { percent ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { AppSettings.updateLtvWarning(percent) },
                ) {
                    RadioButton(selected = AppSettings.ltvWarning == percent, onClick = { AppSettings.updateLtvWarning(percent) })
                    Text("$percent%")
                }
            }
        }
        MutedText("Currency (INR) and financial year (April) are fixed in this build.")
    }
}
