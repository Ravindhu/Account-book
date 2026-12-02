package com.example.ledgerapp.ui

import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

data class CustomCategory(val name: String, val kind: String, val fields: List<FormField>)

/**
 * Custom categories loaded from the database. Screens read this list directly,
 * so a new category shows up in every picker as soon as it is saved.
 */
object CustomCategories {
    val items = mutableStateListOf<CustomCategory>()
}

fun encodeFields(fields: List<FormField>): String {
    val array = JSONArray()
    fields.forEach { field ->
        array.put(
            JSONObject()
                .put("kind", field.kind.name)
                .put("label", field.label)
                .put("hint", field.hint)
                .put("options", JSONArray(field.options)),
        )
    }
    return array.toString()
}

fun decodeFields(json: String): List<FormField> {
    val array = JSONArray(json)
    return (0 until array.length()).map { i ->
        val obj = array.getJSONObject(i)
        val options = obj.getJSONArray("options")
        val kind = FieldKind.valueOf(obj.getString("kind"))
        val hint = obj.getString("hint")
        FormField(
            // Photo fields saved before attachments existed were plain text fields with a placeholder hint.
            kind = if (kind == FieldKind.TEXT && hint == LEGACY_PHOTO_HINT) FieldKind.PHOTO else kind,
            label = obj.getString("label"),
            hint = hint,
            options = (0 until options.length()).map { options.getString(it) },
        )
    }
}
