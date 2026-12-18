package com.parseus.codecinfo.data

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.preference.PreferenceDataStore
import androidx.tracing.trace
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

private val dataStoreLock = Any()
private var dataStoreInstance: DataStore<Preferences>? = null
val Context.dataStore: DataStore<Preferences>
    get() = dataStoreInstance ?: synchronized(dataStoreLock) {
        dataStoreInstance ?: PreferenceDataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = PreferencesSerializer,
                producePath = { applicationContext.filesDir.resolve("datastore/settings.preferences_pb").toOkioPath() }
            ),
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = listOf(
                SharedPreferencesMigration(applicationContext, "${applicationContext.packageName}_preferences")
            )
        ).also { dataStoreInstance = it }
    }

private val repositoryLock = Any()
private var repositoryInstance: SettingsRepository? = null
val Context.settingsRepository: SettingsRepository
    get() {
        return repositoryInstance ?: synchronized(repositoryLock) {
            repositoryInstance ?: SettingsRepository(applicationContext).also { repositoryInstance = it }
        }
    }

data class Settings(
    val knownValuesColorProfiles: String,
    val knownValuesProfileLevels: String,
    val knownResolutions: String,
    val showHwIcon: Boolean,
    val saveDetailsToLogcat: Boolean,
    val filterType: String,
    val sortType: String,
    val showAliases: Boolean,
    val showHwCodecsOnly: Boolean
)

class SettingsRepository(context: Context) : PreferenceDataStore() {

    private val dataStore = context.dataStore
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val preferencesStateFlow: StateFlow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        // After catch, so the fallback value also marks settings as loaded.
        .onEach { _isLoaded.value = true }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyPreferences()
        )

    val settingsStateFlow: StateFlow<Settings> = preferencesStateFlow
        .map { mapSettings(it) }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = mapSettings(preferencesStateFlow.value)
        )
    val settingsFlow: Flow<Settings> = settingsStateFlow

    val searchHistory: Flow<ObjectList<String>> = preferencesStateFlow
        .map { prefs ->
            val list = mutableObjectListOf<String>()
            val set = prefs[SEARCH_HISTORY] ?: emptySet()
            val setList = set.toList()
            for (i in setList.indices.reversed()) {
                list.add(setList[i])
            }
            list
        }

    fun getSettingsSync(): Settings = settingsStateFlow.value

    private fun mapSettings(preferences: Preferences): Settings = trace("Settings.map") {
        return Settings(
            knownValuesColorProfiles = preferences[KNOWN_VALUES_COLOR_PROFILES] ?: "1",
            knownValuesProfileLevels = preferences[KNOWN_VALUES_PROFILE_LEVELS] ?: "1",
            knownResolutions = preferences[KNOWN_RESOLUTIONS] ?: "0",
            showHwIcon = preferences[SHOW_HW_ICON] ?: true,
            saveDetailsToLogcat = preferences[SAVE_DETAILS_TO_LOGCAT] ?: false,
            filterType = preferences[FILTER_TYPE] ?: "2",
            sortType = preferences[SORT_TYPE] ?: "0",
            showAliases = preferences[SHOW_ALIASES] ?: false,
            showHwCodecsOnly = preferences[SHOW_HW_CODECS_ONLY] ?: false
        )
    }

    suspend fun addSearchHistory(query: String) {
        dataStore.edit { preferences ->
            val currentHistory = preferences[SEARCH_HISTORY]?.toMutableSet() ?: mutableSetOf()
            currentHistory.remove(query) // Move to top/latest
            currentHistory.add(query)

            // Keep a reasonable limit (10 for now, maybe more in the future)
            val result = if (currentHistory.size > 10) currentHistory.toList().takeLast(10).toSet() else currentHistory
            preferences[SEARCH_HISTORY] = result
        }
    }

    suspend fun removeSearchHistory(query: String) {
        dataStore.edit { preferences ->
            val currentHistory = preferences[SEARCH_HISTORY]?.toMutableSet() ?: mutableSetOf()
            currentHistory.remove(query)
            preferences[SEARCH_HISTORY] = currentHistory
        }
    }

    // Rate Bottom Sheet Preferences
    val installDays: Flow<Long> = preferencesStateFlow.map { it[PREF_INSTALL_DAYS] ?: 0L }
    val cptLaunchTimes: Flow<Int> = preferencesStateFlow.map { it[PREF_CPT_LAUNCH_TIMES] ?: 0 }
    val isAgreeShowBottomSheet: Flow<Boolean> = preferencesStateFlow.map { it[PREF_IS_AGREE_SHOW_BOTTOM_SHEET] ?: true }
    val remindInterval: Flow<Long> = preferencesStateFlow.map { it[PREF_REMIND_INTERVAL] ?: 0L }

    suspend fun setInstallDays(days: Long) {
        dataStore.edit { it[PREF_INSTALL_DAYS] = days }
    }

    suspend fun setCptLaunchTimes(times: Int) {
        dataStore.edit { it[PREF_CPT_LAUNCH_TIMES] = times }
    }

    suspend fun setAgreeShowBottomSheet(agree: Boolean) {
        dataStore.edit { it[PREF_IS_AGREE_SHOW_BOTTOM_SHEET] = agree }
    }

    suspend fun setRemindInterval(interval: Long) {
        dataStore.edit { it[PREF_REMIND_INTERVAL] = interval }
    }

    // PreferenceDataStore implementation
    override fun putString(key: String, value: String?) {
        val prefKey = stringPreferencesKey(key)
        val newValue = value ?: ""
        if (preferencesStateFlow.value[prefKey] == newValue) return
        scope.launch { dataStore.edit { it[prefKey] = newValue } }
    }

    override fun getString(key: String, defValue: String?): String? {
        val value = preferencesStateFlow.value[stringPreferencesKey(key)]
        if (value != null) return value
        if (defValue != null) return defValue

        return when (key) {
            KNOWN_VALUES_COLOR_PROFILES.name -> "1"
            KNOWN_VALUES_PROFILE_LEVELS.name -> "1"
            KNOWN_RESOLUTIONS.name -> "0"
            FILTER_TYPE.name -> "2"
            SORT_TYPE.name -> "0"
            else -> null
        }
    }

    override fun putBoolean(key: String, value: Boolean) {
        val prefKey = booleanPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean {
        val value = preferencesStateFlow.value[booleanPreferencesKey(key)]
        if (value != null) return value

        return when (key) {
            SHOW_HW_ICON.name -> true
            SAVE_DETAILS_TO_LOGCAT.name -> false
            SHOW_ALIASES.name -> false
            SHOW_HW_CODECS_ONLY.name -> false
            else -> defValue
        }
    }

    override fun putInt(key: String, value: Int) {
        val prefKey = intPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    override fun getInt(key: String, defValue: Int): Int {
        return preferencesStateFlow.value[intPreferencesKey(key)] ?: defValue
    }

    override fun putLong(key: String, value: Long) {
        val prefKey = longPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    override fun getLong(key: String, defValue: Long): Long {
        return preferencesStateFlow.value[longPreferencesKey(key)] ?: defValue
    }

    companion object {
        val KNOWN_VALUES_COLOR_PROFILES = stringPreferencesKey("known_values_color_profiles")
        val KNOWN_VALUES_PROFILE_LEVELS = stringPreferencesKey("known_values_profile_levels")
        val KNOWN_RESOLUTIONS = stringPreferencesKey("known_resolutions")
        val SHOW_HW_ICON = booleanPreferencesKey("show_hw_icon")
        val SAVE_DETAILS_TO_LOGCAT = booleanPreferencesKey("save_details_to_logcat")
        val FILTER_TYPE = stringPreferencesKey("filter_type")
        val SORT_TYPE = stringPreferencesKey("sort_type")
        val SHOW_ALIASES = booleanPreferencesKey("show_aliases")
        val SHOW_HW_CODECS_ONLY = booleanPreferencesKey("show_hw_codecs_only")
        val SEARCH_HISTORY = stringSetPreferencesKey("search_history")

        private val PREF_INSTALL_DAYS = longPreferencesKey("pref_rate_install_days")
        private val PREF_CPT_LAUNCH_TIMES = intPreferencesKey("pref_rate_cpt_launch_times")
        private val PREF_IS_AGREE_SHOW_BOTTOM_SHEET = booleanPreferencesKey("pref_rate_is_agree_show_bottom_sheet")
        private val PREF_REMIND_INTERVAL = longPreferencesKey("pref_rate_remind_interval")
    }
}