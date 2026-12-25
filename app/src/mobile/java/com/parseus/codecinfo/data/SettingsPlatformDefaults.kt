package com.parseus.codecinfo.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import com.parseus.codecinfo.ui.settings.AppTheme
import com.parseus.codecinfo.utils.getDefaultThemeOption

internal fun createDataStoreMigrations(context: Context): List<DataMigration<Preferences>> =
    listOf(
        SharedPreferencesMigration(context, "${context.packageName}_preferences"),
        SharedPreferencesMigration(context, "rate_bottom_sheet_pref"),
    )

internal fun resolveDarkTheme(context: Context, storedValue: String?): Int {
    val defaultThemeValue = getDefaultThemeOption(context)
    val appTheme = storedValue?.toIntOrNull() ?: defaultThemeValue
    val theme =
        AppTheme.fromValue(appTheme)
            ?: AppTheme.fromValue(defaultThemeValue)
            ?: AppTheme.SystemDefault
    return theme.value
}

internal fun defaultDarkThemeString(context: Context): String =
    getDefaultThemeOption(context).toString()
