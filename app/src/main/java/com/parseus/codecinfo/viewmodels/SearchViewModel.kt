package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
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

data class SearchResultState(
    val audioResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val videoResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val drmResults: ObjectList<DrmSimpleInfo> = emptyObjectList(),
    val isQueryEmpty: Boolean = true,
    val query: String = ""
)

@Immutable
data class SearchSuggestionState(
    val historySuggestions: ObjectList<String> = emptyObjectList()
)

@OptIn(FlowPreview::class)
class SearchViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val searchQuery = savedStateHandle.getStateFlow("search_query", "")

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    private class LoadedItems(
        val audio: ObjectList<CodecSimpleInfo> = emptyObjectList(),
        val video: ObjectList<CodecSimpleInfo> = emptyObjectList(),
        val drms: ObjectList<DrmSimpleInfo> = emptyObjectList()
    )

    private val _loadedItems = MutableStateFlow(LoadedItems())

    val searchResultState: StateFlow<SearchResultState> = combine(
        searchQuery.debounce(100L),
        _isAmbientMode,
        _loadedItems
    ) { query, isAmbient, items ->
        if (isAmbient || query.isBlank()) {
            SearchResultState(isQueryEmpty = true, query = query)
        } else {
            trace("Search:filter") {
                val queryWords = query.trim().split(WHITESPACE_REGEX)
                val filteredAudio = mutableObjectListOf<CodecSimpleInfo>()
                items.audio.forEach { if (it.matches(queryWords)) filteredAudio.add(it) }
                val filteredVideo = mutableObjectListOf<CodecSimpleInfo>()
                items.video.forEach { if (it.matches(queryWords)) filteredVideo.add(it) }
                val filteredDrms = mutableObjectListOf<DrmSimpleInfo>()
                items.drms.forEach { if (it.matches(queryWords)) filteredDrms.add(it) }
                SearchResultState(filteredAudio, filteredVideo, filteredDrms, false, query)
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResultState())

    private val _suggestionState = MutableStateFlow(SearchSuggestionState())
    val suggestionState: StateFlow<SearchSuggestionState> = _suggestionState.asStateFlow()

    private var initJob: Job? = null

    fun initData(context: Context) {
        if (_loadedItems.value.audio.isNotEmpty() || initJob?.isActive == true) return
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

                _loadedItems.value = LoadedItems(
                    audio = audioDeferred.await(),
                    video = videoDeferred.await(),
                    drms = drmDeferred.await()
                )
            } catch (_: Exception) {}
        }
    }

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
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
