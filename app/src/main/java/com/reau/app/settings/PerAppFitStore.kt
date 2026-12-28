package com.reau.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Persists [PerAppFit] overrides in a dedicated preferences file so [SettingsStore]'s
 * new-install migration detection remains unchanged.
 */
class PerAppFitStore(private val prefs: SharedPreferences) {
    fun load(): PerAppFit = PerAppFit.decode(prefs.getString(KEY_OVERRIDES, null))

    fun save(overrides: PerAppFit) {
        prefs.edit { putString(KEY_OVERRIDES, overrides.encode()) }
    }

    companion object {
        const val FILE = "reau_per_app_fit"
        private const val KEY_OVERRIDES = "overrides"

        fun open(context: Context): PerAppFitStore =
            PerAppFitStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
