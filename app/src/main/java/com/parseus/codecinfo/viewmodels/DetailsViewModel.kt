package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.codecinfo.getCachedDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoCached
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoComplete
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getCachedDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.isDetailedDrmInfoCached
import com.parseus.codecinfo.data.knownproblems.DATABASES_INITIALIZED
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.fastFilter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

@Immutable
data class DetailsKey(
    val codecId: String? = null,
    val codecName: String? = null,
    val drmName: String? = null,
    val drmUuid: UUID? = null,
) {
    companion object {
        fun from(item: SimpleInfo): DetailsKey =
            when (item) {
                is CodecSimpleInfo -> DetailsKey(codecId = item.codecId, codecName = item.codecName)
                is DrmSimpleInfo -> DetailsKey(drmName = item.drmName, drmUuid = item.drmUuid)
            }
    }
}

@Immutable
data class DetailsUiState(
    val key: DetailsKey? = null,
    val propertyList: ObjectList<DetailsProperty> = emptyObjectList(),
    val knownProblems: ObjectList<KnownProblem> = emptyObjectList(),
    val isLoading: Boolean = false,
)

class DetailsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    private val _propertyList = MutableStateFlow<ObjectList<DetailsProperty>>(emptyObjectList())
    val propertyList: StateFlow<ObjectList<DetailsProperty>> = _propertyList.asStateFlow()

    private val _knownProblems = MutableStateFlow<ObjectList<KnownProblem>>(emptyObjectList())
    val knownProblems: StateFlow<ObjectList<KnownProblem>> = _knownProblems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    private var loadJob: Job? = null

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    fun loadDetails(
        context: Context,
        item: SimpleInfo,
        forceRefresh: Boolean = false,
    ) = loadDetails(context, DetailsKey.from(item), forceRefresh)

    fun loadDetails(
        context: Context,
        codecId: String?,
        codecName: String?,
        drmName: String?,
        drmUuid: UUID?,
        forceRefresh: Boolean = false,
    ) = loadDetails(context, DetailsKey(codecId, codecName, drmName, drmUuid), forceRefresh)

    fun loadDetails(
        context: Context,
        key: DetailsKey,
        forceRefresh: Boolean = false,
    ) =
        trace("loadDetails") {
            val currentState = _uiState.value
            if (
                !forceRefresh &&
                    currentState.key == key &&
                    (currentState.propertyList.isNotEmpty() || currentState.isLoading)
            ) {
                return@trace
            }

            loadJob?.cancel()
            val appContext = context.applicationContext

            if (!forceRefresh) {
                val cached = getCachedDetails(appContext, key)
                if (cached != null) {
                    updateState(key, cached.first, cached.second, isLoading = false)

                    val needsVendorEnrichment =
                        key.codecId != null &&
                            key.codecName != null &&
                            !isDetailedCodecInfoComplete(key.codecId, key.codecName)
                    if (needsVendorEnrichment) {
                        loadJob = viewModelScope.launch {
                            val enriched =
                                withContext(Dispatchers.IO) {
                                    getDetailedCodecInfo(appContext, key.codecId, key.codecName)
                                }
                            updateState(key, enriched, cached.second, isLoading = false)
                        }
                    } else if (
                        appContext.settingsRepository.getSettingsSync().saveDetailsToLogcat
                    ) {
                        loadJob =
                            viewModelScope.launch(Dispatchers.IO) {
                                when {
                                    key.codecId != null && key.codecName != null ->
                                        getDetailedCodecInfo(appContext, key.codecId, key.codecName)
                                    key.drmName != null && key.drmUuid != null ->
                                        getDetailedDrmInfo(
                                            appContext,
                                            key.drmUuid,
                                            DrmVendor.getFromUuid(key.drmUuid),
                                        )
                                }
                            }
                    }
                    return@trace
                }
            }

            val isCached = !forceRefresh && isDetailsCached(key)
            if (!isCached) {
                updateState(key, emptyObjectList(), emptyObjectList(), isLoading = true)
            }

            loadJob = viewModelScope.launch {
                var problems: ObjectList<KnownProblem> = emptyObjectList()
                if (key.codecName != null) {
                    loadDatabases(appContext)
                    problems = findKnownProblems(appContext, key.codecName)
                    // Show known problems while still loading properties
                    if (!isCached && problems.isNotEmpty()) {
                        updateState(key, emptyObjectList(), problems, isLoading = true)
                        yield()
                    }
                }

                val properties =
                    withContext(Dispatchers.IO) {
                        when {
                            key.codecId != null && key.codecName != null ->
                                getDetailedCodecInfo(appContext, key.codecId, key.codecName)
                            key.drmName != null && key.drmUuid != null ->
                                getDetailedDrmInfo(
                                    appContext,
                                    key.drmUuid,
                                    DrmVendor.getFromUuid(key.drmUuid),
                                )
                            else -> emptyObjectList()
                        }
                    }

                updateState(key, properties, problems, isLoading = false)
            }
        }

    private fun updateState(
        key: DetailsKey,
        properties: ObjectList<DetailsProperty>,
        problems: ObjectList<KnownProblem>,
        isLoading: Boolean,
    ) {
        _propertyList.value = properties
        _knownProblems.value = problems
        _isLoading.value = isLoading
        _uiState.value =
            DetailsUiState(
                key = key,
                propertyList = properties,
                knownProblems = problems,
                isLoading = isLoading,
            )
    }

    companion object {
        fun getCachedDetails(
            context: Context,
            key: DetailsKey,
        ): Pair<ObjectList<DetailsProperty>, ObjectList<KnownProblem>>? =
            when {
                key.codecId != null && key.codecName != null ->
                    if (DATABASES_INITIALIZED) {
                        getCachedDetailedCodecInfo(key.codecId, key.codecName)?.let {
                            it to findKnownProblems(context, key.codecName)
                        }
                    } else {
                        null
                    }
                key.drmUuid != null ->
                    getCachedDetailedDrmInfo(key.drmUuid)?.let { it to emptyObjectList() }
                else -> null
            }

        private fun isDetailsCached(key: DetailsKey): Boolean =
            when {
                key.codecId != null && key.codecName != null ->
                    isDetailedCodecInfoCached(key.codecId, key.codecName)
                key.drmName != null && key.drmUuid != null -> isDetailedDrmInfoCached(key.drmUuid)
                else -> false
            }

        private fun findKnownProblems(
            context: Context,
            codecName: String,
        ): ObjectList<KnownProblem> =
            if (KNOWN_PROBLEMS_DB.isNotEmpty()) {
                KNOWN_PROBLEMS_DB.fastFilter { it.isAffected(context, codecName) }
            } else {
                emptyObjectList()
            }
    }
}
