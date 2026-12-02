package com.example.ledgerapp.ui

import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.UUID

private data class BuilderType(val code: String, val title: String, val icon: String)

/** The field types offered in the builder, as in the prototype. */
private val BUILDER_TYPES = listOf(
    BuilderType("a", "Amount", "💰"),
    BuilderType("d", "Date", "📅"),
    BuilderType("t", "Text", "✏️"),
    BuilderType("n", "Number", "🔢"),
    BuilderType("s", "Choice list", "📋"),
    BuilderType("y", "Yes or no", "✅"),
    BuilderType("p", "Photo", "📷"),
    BuilderType("m", "Long note", "📝"),
)

private data class FieldDraft(val id: String, val code: String, val label: String, val options: String)

/** Maps a builder field onto the form fields the entry screen already understands. */
private fun toFormField(draft: FieldDraft): FormField {
    val label = draft.label.ifBlank { "Field" }
    return when (draft.code) {
        "a" -> FormField(FieldKind.AMOUNT, label)
        "d" -> FormField(FieldKind.DATE, label)
        "s" -> FormField(FieldKind.CHOICE, label, options = choicesOf(draft.options))
        "y" -> FormField(FieldKind.CHOICE, label, options = listOf("Yes", "No"))
        "n" -> FormField(FieldKind.TEXT, label, "e.g. 10")
        "p" -> FormField(FieldKind.TEXT, label, "Attach photo later")
        "m" -> FormField(FieldKind.TEXT, label, "Long note")
        else -> FormField(FieldKind.TEXT, label)
    }
}

private fun choicesOf(text: String): List<String> =
    text.split(",").map { it.trim() }.filter { it.isNotEmpty() }

@Composable
fun CategoriesScreen(
    onNew: () -> Unit,
    onOpen: (kind: String, category: String) -> Unit,
    onSubs: (kind: String, category: String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Categories", onBack)
        listOf("EXPENSE" to "Expense", "INCOME" to "Income").forEach { (kind, label) ->
            Text(label, fontWeight = FontWeight.SemiBold)
            AppCard {
                val builtIn = if (kind == "INCOME") INCOME_CATEGORIES.keys.toList() else EXPENSE_CATEGORIES.keys.toList()
                val custom = CustomCategories.items.filter { it.kind == kind }.map { it.name }
                (builtIn + custom).forEach { name ->
                    val archived = AppSettings.archivedCategories.contains(name)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).clickable { onOpen(kind, name) }) {
                            Text(name, fontWeight = FontWeight.SemiBold)
                            MutedText(
                                listOfNotNull(
                                    if (name in custom) "custom" else "built in",
                                    if (archived) "archived" else null,
                                ).joinToString(" · "),
                            )
                        }
                        TextButton(onClick = { onSubs(kind, name) }) { Text("Subs") }
                        TextButton(onClick = { AppSettings.setCategoryArchived(name, !archived) }) {
                            Text(if (archived) "Restore" else "Archive")
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("+ Custom category") }
        MutedText(
            "An archived category leaves the entry pickers. Tap it to see its old entries.",
        )
    }
}

@Composable
fun NewCategoryScreen(
    onBack: () -> Unit,
    onSave: (CustomCategory) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("EXPENSE") }
    val fields = remember { mutableStateListOf<FieldDraft>() }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("New category", onBack)
        AppCard {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category name") },
                placeholder = { Text("e.g. Pet care") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("This is a", fontWeight = FontWeight.SemiBold)
            listOf("EXPENSE" to "Expense", "INCOME" to "Income").forEach { (value, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = kind == value, onClick = { kind = value })
                    Text(label)
                }
            }
        }

        Text("Add fields. Tap to add.", fontWeight = FontWeight.SemiBold)
        BUILDER_TYPES.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { type ->
                    OutlinedButton(
                        onClick = {
                            fields.add(
                                FieldDraft(
                                    id = UUID.randomUUID().toString(),
                                    code = type.code,
                                    label = type.title,
                                    options = "Option 1, Option 2",
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("${type.icon} ${type.title}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        AppCard {
            Text("Your entry form", fontWeight = FontWeight.SemiBold)
            if (fields.isEmpty()) MutedText("No fields yet. Tap a field type above to add it.")
            fields.forEachIndexed { index, field ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MutedText(BUILDER_TYPES.first { it.code == field.code }.title)
                    OutlinedTextField(
                        value = field.label,
                        onValueChange = { fields[index] = field.copy(label = it) },
                        label = { Text("Field name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (field.code == "s") {
                        OutlinedTextField(
                            value = field.options,
                            onValueChange = { fields[index] = field.copy(options = it) },
                            label = { Text("Choices, comma separated") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (index > 0) {
                                    val moved = fields.removeAt(index)
                                    fields.add(index - 1, moved)
                                }
                            },
                        ) { Text("Up") }
                        OutlinedButton(
                            onClick = {
                                if (index < fields.size - 1) {
                                    val moved = fields.removeAt(index)
                                    fields.add(index + 1, moved)
                                }
                            },
                        ) { Text("Down") }
                        OutlinedButton(onClick = { fields.removeAt(index) }) {
                            Text("Remove", color = ExpenseRed)
                        }
                    }
                }
            }
        }

        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val trimmed = name.trim()
                val existing = allCategoryNames()
                val formFields = fields.map { toFormField(it) }
                error = when {
                    trimmed.isEmpty() -> "Give the category a name."
                    trimmed in existing -> "That category already exists."
                    formFields.isEmpty() -> "Add at least one field."
                    formFields.none { it.kind == FieldKind.AMOUNT } -> "Add an amount field, so entries have a value."
                    fields.any { it.code == "s" && choicesOf(it.options).isEmpty() } ->
                        "A choice list needs at least one choice."
                    else -> null
                }
                if (error == null) onSave(CustomCategory(trimmed, kind, formFields))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save category") }
    }
}
