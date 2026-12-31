package com.parseus.codecinfo.data

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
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
import androidx.tracing.trace
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path.Companion.toOkioPath

private val dataStoreLock = Any()
@Volatile private var dataStoreInstance: DataStore<Preferences>? = null
val Context.dataStore: DataStore<Preferences>
    get() =
        dataStoreInstance
            ?: synchronized(dataStoreLock) {
                dataStoreInstance
                    ?: PreferenceDataStoreFactory.create(
                            storage =
                                OkioStorage(
                                    fileSystem = FileSystem.SYSTEM,
                                    serializer = PreferencesSerializer,
                                    producePath = {
                                        applicationContext.filesDir
                                            .resolve("datastore/settings.preferences_pb")
                                            .toOkioPath()
                                    },
                                ),
                            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                            migrations = createDataStoreMigrations(applicationContext),
                        )
                        .also { dataStoreInstance = it }
            }

private val repositoryLock = Any()
@Volatile private var repositoryInstance: SettingsRepository? = null
val Context.settingsRepository: SettingsRepository
    get() {
        return repositoryInstance
            ?: synchronized(repositoryLock) {
                repositoryInstance
                    ?: SettingsRepository(applicationContext).also { repositoryInstance = it }
            }
    }

data class Settings(
    val darkTheme: Int = 0,
    val dynamicTheme: Boolean = false,
    val dynamicThemeWallpaperSource: String = "1",
    val immersiveMode: Boolean = true,
    val knownValuesColorProfiles: String,
    val knownValuesProfileLevels: String,
    val knownResolutions: String,
    val showHwIcon: Boolean,
    val saveDetailsToLogcat: Boolean,
    val openExternalLinks: String = "0",
    val filterType: String,
    val sortType: String,
    val showAliases: Boolean,
    val showHwCodecsOnly: Boolean,
    val exportFormat: String = "txt",
    val exportDrmIdentifiers: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private val dataStore = context.dataStore
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    suspend fun awaitLoaded() {
        isLoaded.first { it }.let {}
    }

    private val preferencesStateFlow: StateFlow<Preferences> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            // After catch, so the fallback value also marks settings as loaded.
            .onEach { _isLoaded.value = true }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyPreferences(),
            )

    val settingsStateFlow: StateFlow<Settings> =
        preferencesStateFlow
            .map { mapSettings(it) }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = mapSettings(preferencesStateFlow.value),
            )
    val settingsFlow: Flow<Settings> = settingsStateFlow

    val searchHistory: Flow<ObjectList<String>> =
        preferencesStateFlow
            .map { it[SEARCH_HISTORY] }
            .distinctUntilChanged()
            .map { parseSearchHistory(it) }

    fun getSearchHistorySync(): ObjectList<String> =
        parseSearchHistory(preferencesStateFlow.value[SEARCH_HISTORY])

    private fun parseSearchHistory(set: Set<String>?): ObjectList<String> {
        val list = mutableObjectListOf<String>()
        if (set != null) {
            val setList = set.toList()
            for (i in setList.indices.reversed()) {
                list.add(setList[i])
            }
        }
        return list
    }

    fun getSettingsSync(): Settings = settingsStateFlow.value

    private fun <T> Preferences.getOrDefault(key: Preferences.Key<T>, defaultValue: T): T =
        this[key] ?: defaultValue

    private fun mapSettings(preferences: Preferences): Settings =
        trace("Settings.map") {
            return Settings(
                darkTheme = resolveDarkTheme(context, preferences[DARK_THEME]),
                dynamicTheme = preferences.getOrDefault(DYNAMIC_THEME, false),
                dynamicThemeWallpaperSource =
                    preferences.getOrDefault(DYNAMIC_THEME_WALLPAPER_SOURCE, "1"),
                immersiveMode = preferences.getOrDefault(IMMERSIVE_MODE, true),
                knownValuesColorProfiles =
                    preferences.getOrDefault(KNOWN_VALUES_COLOR_PROFILES, "1"),
                knownValuesProfileLevels =
                    preferences.getOrDefault(KNOWN_VALUES_PROFILE_LEVELS, "1"),
                knownResolutions = preferences.getOrDefault(KNOWN_RESOLUTIONS, "0"),
                showHwIcon = preferences.getOrDefault(SHOW_HW_ICON, true),
                saveDetailsToLogcat = preferences.getOrDefault(SAVE_DETAILS_TO_LOGCAT, false),
                openExternalLinks = preferences.getOrDefault(OPEN_EXTERNAL_LINKS, "0"),
                filterType = preferences.getOrDefault(FILTER_TYPE, "2"),
                sortType = preferences.getOrDefault(SORT_TYPE, "0"),
                showAliases = preferences.getOrDefault(SHOW_ALIASES, false),
                showHwCodecsOnly = preferences.getOrDefault(SHOW_HW_CODECS_ONLY, false),
                exportFormat = preferences.getOrDefault(EXPORT_FORMAT, "txt"),
                exportDrmIdentifiers = preferences.getOrDefault(EXPORT_DRM_IDENTIFIERS, false),
            )
        }

    // Rate Bottom Sheet Preferences
    val installDays: Flow<Long> = preferencesStateFlow.map { it[PREF_INSTALL_DAYS] ?: 0L }
    val cptLaunchTimes: Flow<Int> = preferencesStateFlow.map { it[PREF_CPT_LAUNCH_TIMES] ?: 0 }
    val isAgreeShowBottomSheet: Flow<Boolean> = preferencesStateFlow.map {
        it[PREF_IS_AGREE_SHOW_BOTTOM_SHEET] ?: true
    }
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

    suspend fun addSearchHistory(query: String) {
        dataStore.edit { preferences ->
            val currentHistory = preferences[SEARCH_HISTORY]?.toMutableSet() ?: mutableSetOf()
            currentHistory.remove(query) // Move to top/latest
            currentHistory.add(query)

            // Keep a reasonable limit (10 for now, maybe more in the future)
            val result =
                if (currentHistory.size > 10) currentHistory.toList().takeLast(10).toSet()
                else currentHistory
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

    suspend fun setFilterType(value: String) {
        dataStore.edit { it[FILTER_TYPE] = value }
        settingsStateFlow.first { it.filterType == value }.let {}
    }

    suspend fun setShowHwCodecsOnly(value: Boolean) {
        dataStore.edit { it[SHOW_HW_CODECS_ONLY] = value }
        settingsStateFlow.first { it.showHwCodecsOnly == value }.let {}
    }

    suspend fun setExportFormat(value: String) {
        dataStore.edit { it[EXPORT_FORMAT] = value }
    }

    fun putString(key: String, value: String?) {
        val prefKey = stringPreferencesKey(key)
        val newValue = value.orEmpty()
        if (preferencesStateFlow.value[prefKey] == newValue) return
        scope.launch { dataStore.edit { it[prefKey] = newValue } }
    }

    fun getString(key: String, defValue: String?): String? {
        val value = preferencesStateFlow.value[stringPreferencesKey(key)]
        if (value != null) return value
        if (defValue != null) return defValue

        return when (key) {
            DARK_THEME.name -> defaultDarkThemeString(context)
            DYNAMIC_THEME_WALLPAPER_SOURCE.name -> "1"
            KNOWN_VALUES_COLOR_PROFILES.name -> "1"
            KNOWN_VALUES_PROFILE_LEVELS.name -> "1"
            KNOWN_RESOLUTIONS.name -> "0"
            OPEN_EXTERNAL_LINKS.name -> "0"
            FILTER_TYPE.name -> "2"
            SORT_TYPE.name -> "0"
            EXPORT_FORMAT.name -> "txt"
            else -> null
        }
    }

    fun putBoolean(key: String, value: Boolean) {
        val prefKey = booleanPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    fun getBoolean(key: String, defValue: Boolean): Boolean {
        val value = preferencesStateFlow.value[booleanPreferencesKey(key)]
        if (value != null) return value

        return when (key) {
            DYNAMIC_THEME.name -> false
            IMMERSIVE_MODE.name -> true
            SHOW_HW_ICON.name -> true
            SAVE_DETAILS_TO_LOGCAT.name -> false
            SHOW_ALIASES.name -> false
            SHOW_HW_CODECS_ONLY.name -> false
            EXPORT_DRM_IDENTIFIERS.name -> false
            else -> defValue
        }
    }

    fun putInt(key: String, value: Int) {
        val prefKey = intPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    fun getInt(key: String, defValue: Int): Int {
        return preferencesStateFlow.value[intPreferencesKey(key)] ?: defValue
    }

    fun putLong(key: String, value: Long) {
        val prefKey = longPreferencesKey(key)
        if (preferencesStateFlow.value[prefKey] == value) return
        scope.launch { dataStore.edit { it[prefKey] = value } }
    }

    fun getLong(key: String, defValue: Long): Long {
        return preferencesStateFlow.value[longPreferencesKey(key)] ?: defValue
    }

    companion object {
        val DARK_THEME = stringPreferencesKey("dark_theme")
        val DYNAMIC_THEME = booleanPreferencesKey("dynamic_theme")
        val DYNAMIC_THEME_WALLPAPER_SOURCE = stringPreferencesKey("dynamic_theme_wallpaper_source")
        val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
        val KNOWN_VALUES_COLOR_PROFILES = stringPreferencesKey("known_values_color_profiles")
        val KNOWN_VALUES_PROFILE_LEVELS = stringPreferencesKey("known_values_profile_levels")
        val KNOWN_RESOLUTIONS = stringPreferencesKey("known_resolutions")
        val SHOW_HW_ICON = booleanPreferencesKey("show_hw_icon")
        val SAVE_DETAILS_TO_LOGCAT = booleanPreferencesKey("save_details_to_logcat")
        val OPEN_EXTERNAL_LINKS = stringPreferencesKey("open_external_links")
        val FILTER_TYPE = stringPreferencesKey("filter_type")
        val SORT_TYPE = stringPreferencesKey("sort_type")
        val SHOW_ALIASES = booleanPreferencesKey("show_aliases")
        val SHOW_HW_CODECS_ONLY = booleanPreferencesKey("show_hw_codecs_only")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val EXPORT_DRM_IDENTIFIERS = booleanPreferencesKey("export_drm_identifiers")

        val SEARCH_HISTORY = stringSetPreferencesKey("search_history")

        private val PREF_INSTALL_DAYS = longPreferencesKey("pref_rate_install_days")
        private val PREF_CPT_LAUNCH_TIMES = intPreferencesKey("pref_rate_cpt_launch_times")
        private val PREF_IS_AGREE_SHOW_BOTTOM_SHEET =
            booleanPreferencesKey("pref_rate_is_agree_show_bottom_sheet")
        private val PREF_REMIND_INTERVAL = longPreferencesKey("pref_rate_remind_interval")

        fun createDefaultSettings(showHwIcon: Boolean): Settings {
            return Settings(
                darkTheme = 0,
                dynamicTheme = false,
                dynamicThemeWallpaperSource = "1",
                immersiveMode = true,
                knownValuesColorProfiles = "1",
                knownValuesProfileLevels = "1",
                knownResolutions = "0",
                showHwIcon = showHwIcon,
                saveDetailsToLogcat = false,
                openExternalLinks = "0",
                filterType = "2",
                sortType = "0",
                showAliases = false,
                showHwCodecsOnly = false,
                exportFormat = "txt",
                exportDrmIdentifiers = false,
            )
        }
    }
}
