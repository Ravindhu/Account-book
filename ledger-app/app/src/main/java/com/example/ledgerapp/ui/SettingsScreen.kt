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
        MutedText("Currency (INR), financial year (April), reminder lead time (7 days) and pledge LTV warning (75%) are fixed in this build.")
    }
}
