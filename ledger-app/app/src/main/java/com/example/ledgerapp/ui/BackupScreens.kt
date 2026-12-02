package com.example.ledgerapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.backup.RestorePreview

/** What the backup screen can do. The actions run in MainActivity, which owns the files and the database. */
data class BackupUi(
    val hasRestoreFile: Boolean,
    val restorePreview: RestorePreview?,
    val onCreate: (String) -> Unit,
    /** Sends the encrypted backup to the signed-in Google account (its hidden app folder on Drive). */
    val onCreateGoogle: (String) -> Unit,
    val onExportCsv: () -> Unit,
    val onPickRestoreFile: () -> Unit,
    /** Downloads the backup stored in the Google account, then asks for its password like a file. */
    val onRestoreGoogle: () -> Unit,
    val onUnlockRestore: (String) -> Unit,
    val onConfirmRestore: () -> Unit,
    val onCancelRestore: () -> Unit,
)

private const val MIN_PASSWORD = 8

@Composable
fun BackupScreen(backup: BackupUi, onBack: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var unlockPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Backup and restore", onBack)

        AppCard {
            Text("Create encrypted backup", fontWeight = FontWeight.SemiBold)
            MutedText(
                "Saves every table into one file locked with a password. The password is not stored, " +
                    "and the backup cannot be opened without it.",
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (at least $MIN_PASSWORD characters)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Confirm password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val problem = when {
                        password.length < MIN_PASSWORD -> "Use at least $MIN_PASSWORD characters."
                        password != confirm -> "The passwords do not match."
                        else -> null
                    }
                    error = problem
                    if (problem == null) {
                        backup.onCreate(password)
                        password = ""
                        confirm = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Create backup") }
            OutlinedButton(
                onClick = {
                    val problem = when {
                        password.length < MIN_PASSWORD -> "Use at least $MIN_PASSWORD characters."
                        password != confirm -> "The passwords do not match."
                        else -> null
                    }
                    error = problem
                    if (problem == null) {
                        backup.onCreateGoogle(password)
                        password = ""
                        confirm = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Back up to Google account") }
        }

        AppCard {
            Text("Restore backup", fontWeight = FontWeight.SemiBold)
            val preview = backup.restorePreview
            when {
                preview != null -> {
                    MutedText(
                        "Backup made ${preview.createdAt}. Restoring replaces all current data with this backup. " +
                            "Nothing changes until you confirm.",
                    )
                    preview.tables.forEach { table ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(table.table, style = MaterialTheme.typography.bodySmall)
                            MutedText("${table.current} now, ${table.backup} in backup")
                        }
                    }
                    Button(
                        onClick = backup.onConfirmRestore,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Replace everything with this backup") }
                    OutlinedButton(onClick = backup.onCancelRestore, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                }
                backup.hasRestoreFile -> {
                    MutedText("Enter the password for this backup.")
                    OutlinedTextField(
                        value = unlockPassword,
                        onValueChange = { unlockPassword = it },
                        label = { Text("Backup password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            backup.onUnlockRestore(unlockPassword)
                            unlockPassword = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Unlock backup") }
                    OutlinedButton(onClick = backup.onCancelRestore, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                }
                else -> {
                    MutedText("Choose a backup file. It shows what will be replaced before anything changes.")
                    OutlinedButton(onClick = backup.onRestoreGoogle, modifier = Modifier.fillMaxWidth()) {
                        Text("Restore from Google account")
                    }
                    OutlinedButton(onClick = backup.onPickRestoreFile, modifier = Modifier.fillMaxWidth()) {
                        Text("Choose backup file")
                    }
                }
            }
            error?.let { Text(it, color = ExpenseRed) }
        }

        AppCard {
            Text("Export CSV", fontWeight = FontWeight.SemiBold)
            MutedText("One CSV file per table, in a zip. CSV is not encrypted, so keep it somewhere safe.")
            OutlinedButton(onClick = backup.onExportCsv, modifier = Modifier.fillMaxWidth()) { Text("Export CSV zip") }
        }
    }
}
