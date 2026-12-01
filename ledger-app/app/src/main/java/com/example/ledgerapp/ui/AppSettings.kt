package com.example.ledgerapp.ui

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue

/** User-chosen values from Settings, saved in the app's preferences. */
object AppSettings {
    private const val KEY_LEAD_DAYS = "lead_days"
    private const val KEY_LTV_WARNING = "ltv_warning"
    private const val KEY_ARCHIVED = "archived_categories"

    /** Due dates this many days ahead or less show up as reminders. */
    var leadDays by mutableIntStateOf(7)
        private set

    /** Pledges above this loan-to-value percentage show a warning. */
    var ltvWarning by mutableIntStateOf(75)
        private set

    /** Categories hidden from entry pickers. Their old entries stay visible. */
    val archivedCategories = mutableStateListOf<String>()

    private var prefs: SharedPreferences? = null

    fun init(preferences: SharedPreferences) {
        prefs = preferences
        leadDays = preferences.getInt(KEY_LEAD_DAYS, 7)
        ltvWarning = preferences.getInt(KEY_LTV_WARNING, 75)
        archivedCategories.clear()
        archivedCategories.addAll((preferences.getStringSet(KEY_ARCHIVED, null) ?: emptySet()).sorted())
    }

    fun setLeadDays(days: Int) {
        leadDays = days
        prefs?.edit()?.putInt(KEY_LEAD_DAYS, days)?.apply()
    }

    fun setLtvWarning(percent: Int) {
        ltvWarning = percent
        prefs?.edit()?.putInt(KEY_LTV_WARNING, percent)?.apply()
    }

    fun setCategoryArchived(name: String, archived: Boolean) {
        if (archived) {
            if (!archivedCategories.contains(name)) archivedCategories.add(name)
        } else {
            archivedCategories.remove(name)
        }
        prefs?.edit()?.putStringSet(KEY_ARCHIVED, archivedCategories.toSet())?.apply()
    }
}
