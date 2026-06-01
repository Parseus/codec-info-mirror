package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.mutableScatterSetOf
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.WHITESPACE_REGEX
import com.parseus.codecinfo.utils.matches
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Immutable
data class SearchResultState(
    val audioResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val videoResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val drmResults: ObjectList<DrmSimpleInfo> = emptyObjectList(),
    val isQueryEmpty: Boolean = true,
    val query: String = ""
)

@Immutable
data class SearchSuggestionState(
    val historySuggestions: ObjectList<String> = emptyObjectList(),
    val quickMatches: ObjectList<String> = emptyObjectList()
)

@OptIn(FlowPreview::class)
class SearchViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val searchQuery = savedStateHandle.getStateFlow("search_query", "")

    private val _searchResultState = MutableStateFlow(SearchResultState())
    val searchResultState: StateFlow<SearchResultState> = _searchResultState.asStateFlow()

    private val _suggestionState = MutableStateFlow(SearchSuggestionState())
    val suggestionState: StateFlow<SearchSuggestionState> = _suggestionState.asStateFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    private var allAudio: ObjectList<CodecSimpleInfo> = emptyObjectList()
    private var allVideo: ObjectList<CodecSimpleInfo> = emptyObjectList()
    private var allDrms: ObjectList<DrmSimpleInfo> = emptyObjectList()

    private var allNames: ObjectList<String> = emptyObjectList()

    private var initJob: Job? = null

    fun initData(context: Context) {
        if (allAudio.isNotEmpty() || initJob?.isActive == true) return
        val appContext = context.applicationContext

        initJob = viewModelScope.launch(Dispatchers.IO) {
            appContext.settingsRepository.isLoaded.first { it }

            launch {
                appContext.settingsRepository.searchHistory.collect { history ->
                    _suggestionState.update { it.copy(historySuggestions = history) }
                }
            }

            try {
                val audioDeferred = async { trace("Search:loadAudio") { getSimpleCodecInfoList(appContext, true) } }
                val videoDeferred = async { trace("Search:loadVideo") { getSimpleCodecInfoList(appContext, false) } }
                val drmDeferred = async { trace("Search:loadDrm") { getSimpleDrmInfoList(appContext) } }

                allAudio = audioDeferred.await()
                allVideo = videoDeferred.await()
                allDrms = drmDeferred.await()

                val namesSet = mutableScatterSetOf<String>()
                allAudio.forEach { namesSet.add(it.codecName) }
                allVideo.forEach { namesSet.add(it.codecName) }
                allDrms.forEach { namesSet.add(it.drmName) }

                val namesList = mutableObjectListOf<String>()
                namesSet.forEach { namesList.add(it) }
                allNames = namesList

                searchQuery
                    .debounce(100L)
                    .filter { !_isAmbientMode.value }
                    .onEach { query ->
                        if (query.isNotEmpty()) {
                            val matches = mutableObjectListOf<String>()
                            allNames.forEach {
                                if (it.contains(query, ignoreCase = true)) {
                                    matches.add(it)
                                    if (matches.size >= 5) return@forEach
                                }
                            }
                            _suggestionState.update { it.copy(quickMatches = matches) }
                        } else {
                            _suggestionState.update { it.copy(quickMatches = emptyObjectList()) }
                        }
                    }
                    .map { query ->
                        if (query.isBlank()) {
                            SearchResultState(isQueryEmpty = true, query = query)
                        } else {
                            trace("Search:filter") {
                                val queryWords = query.trim().split(WHITESPACE_REGEX)
                                val filteredAudio = mutableObjectListOf<CodecSimpleInfo>()
                                allAudio.forEach { if (it.matches(queryWords)) filteredAudio.add(it) }
                                val filteredVideo = mutableObjectListOf<CodecSimpleInfo>()
                                allVideo.forEach { if (it.matches(queryWords)) filteredVideo.add(it) }
                                val filteredDrms = mutableObjectListOf<DrmSimpleInfo>()
                                allDrms.forEach { if (it.matches(queryWords)) filteredDrms.add(it) }
                                SearchResultState(filteredAudio, filteredVideo, filteredDrms, false, query)
                            }
                        }
                    }
                    .flowOn(Dispatchers.Default)
                    .collect { state ->
                        _searchResultState.update { state }
                    }
            } catch (_: Exception) {}
        }
    }

    fun setSearchQuery(query: String) {
        savedStateHandle["search_query"] = query
    }

    fun addToHistory(context: Context, query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            context.applicationContext.settingsRepository.addSearchHistory(query)
        }
    }

    fun removeFromHistory(context: Context, query: String) {
        viewModelScope.launch {
            context.applicationContext.settingsRepository.removeSearchHistory(query)
        }
    }
}
