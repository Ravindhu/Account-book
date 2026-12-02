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
    private const val KEY_EXCLUDED = "excluded_modules"
    private const val KEY_ROUNDUP = "roundup_unit"

    /** Due dates this many days ahead or less show up as reminders. */
    var leadDays by mutableIntStateOf(7)
        private set

    /** Pledges above this loan-to-value percentage show a warning. */
    var ltvWarning by mutableIntStateOf(75)
        private set

    /** Categories hidden from entry pickers. Their old entries stay visible. */
    val archivedCategories = mutableStateListOf<String>()

    /** Net worth modules left out of the summary, by module key (see networth/NetWorthCalc.kt). */
    val excludedModules = mutableStateListOf<String>()

    /** Expenses are rounded up to this many rupees for the roundup report. 0 turns it off. */
    var roundupUnit by mutableIntStateOf(10)
        private set

    private var prefs: SharedPreferences? = null

    fun init(preferences: SharedPreferences) {
        prefs = preferences
        leadDays = preferences.getInt(KEY_LEAD_DAYS, 7)
        ltvWarning = preferences.getInt(KEY_LTV_WARNING, 75)
        archivedCategories.clear()
        archivedCategories.addAll((preferences.getStringSet(KEY_ARCHIVED, null) ?: emptySet()).sorted())
        roundupUnit = preferences.getInt(KEY_ROUNDUP, 10)
        excludedModules.clear()
        excludedModules.addAll((preferences.getStringSet(KEY_EXCLUDED, null) ?: emptySet()).sorted())
    }

    fun setModuleIncluded(key: String, included: Boolean) {
        if (included) excludedModules.remove(key) else if (!excludedModules.contains(key)) excludedModules.add(key)
        prefs?.edit()?.putStringSet(KEY_EXCLUDED, excludedModules.toSet())?.apply()
    }

    fun updateRoundupUnit(rupees: Int) {
        roundupUnit = rupees
        prefs?.edit()?.putInt(KEY_ROUNDUP, rupees)?.apply()
    }

    fun updateLeadDays(days: Int) {
        leadDays = days
        prefs?.edit()?.putInt(KEY_LEAD_DAYS, days)?.apply()
    }

    fun updateLtvWarning(percent: Int) {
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
