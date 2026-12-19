package com.parseus.codecinfo.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences

internal fun createDataStoreMigrations(context: Context): List<DataMigration<Preferences>> = listOf(
    SharedPreferencesMigration(context, "${context.packageName}_preferences")
)

internal fun resolveDarkTheme(context: Context, storedValue: String?): Int = 0

internal fun defaultDarkThemeString(context: Context): String? = null
