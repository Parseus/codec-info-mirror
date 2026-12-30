package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Immutable
data class SearchResultState(
    val audioResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val videoResults: ObjectList<CodecSimpleInfo> = emptyObjectList(),
    val drmResults: ObjectList<DrmSimpleInfo> = emptyObjectList(),
    val isQueryEmpty: Boolean = true,
    val query: String = "",
    val isLoading: Boolean = false,
)

@Immutable
data class SearchSuggestionState(val historySuggestions: ObjectList<String> = emptyObjectList())

@OptIn(FlowPreview::class)
class SearchViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    val queryState = TextFieldState(initialText = savedStateHandle["search_query"] ?: "")

    private val searchQuery: Flow<String> = snapshotFlow {
        queryState.text.toString()
    }
        .distinctUntilChanged()
        .onEach { savedStateHandle["search_query"] = it }

    // Buffered, because external queries usually arrive in onCreate before the search bar is
    // composed.
    private val _expandRequests = Channel<Unit>(Channel.CONFLATED)
    val expandRequests: Flow<Unit> = _expandRequests.receiveAsFlow()

    var isSearchExpanded: Boolean
        get() = savedStateHandle[KEY_SEARCH_EXPANDED] ?: false
        set(value) {
            savedStateHandle[KEY_SEARCH_EXPANDED] = value
        }

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    private class LoadedItems(
        val audio: ObjectList<CodecSimpleInfo> = emptyObjectList(),
        val video: ObjectList<CodecSimpleInfo> = emptyObjectList(),
        val drms: ObjectList<DrmSimpleInfo> = emptyObjectList(),
    )

    private val _loadedItems = MutableStateFlow<LoadedItems?>(null)

    val searchResultState: StateFlow<SearchResultState> =
        combine(
                searchQuery.debounce(100L),
                _loadedItems,
            ) { query, items ->
                if (query.isBlank()) {
                    SearchResultState(isQueryEmpty = true, query = query)
                } else if (items == null) {
                    SearchResultState(isQueryEmpty = false, query = query, isLoading = true)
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
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResultState())

    private val _suggestionState = MutableStateFlow(SearchSuggestionState())
    val suggestionState: StateFlow<SearchSuggestionState> = _suggestionState.asStateFlow()

    private var historyJob: Job? = null
    private var loadItemsJob: Job? = null
    private var isInitialized = false

    fun initData(context: Context) {
        val appContext = context.applicationContext
        if (!isInitialized) {
            isInitialized = true
            _suggestionState.value =
                SearchSuggestionState(
                    historySuggestions = appContext.settingsRepository.getSearchHistorySync()
                )
            historyJob =
                viewModelScope.launch(Dispatchers.IO) {
                    appContext.settingsRepository.isLoaded.first { it }
                    appContext.settingsRepository.searchHistory.collect { history ->
                        _suggestionState.update { it.copy(historySuggestions = history) }
                    }
                }
        }

        if (_loadedItems.value != null || loadItemsJob?.isActive == true) return
        loadItems(appContext)
    }

    fun refreshIfInitialized(context: Context) {
        if (!isInitialized) return
        loadItemsJob?.cancel()
        _loadedItems.value = null
        loadItems(context.applicationContext)
    }

    private fun loadItems(appContext: Context) {
        loadItemsJob =
            viewModelScope.launch(Dispatchers.IO) {
                appContext.settingsRepository.isLoaded.first { it }

                try {
                    val audioDeferred = async {
                        trace("Search:loadAudio") { getSimpleCodecInfoList(appContext, true) }
                    }
                    val videoDeferred = async {
                        trace("Search:loadVideo") { getSimpleCodecInfoList(appContext, false) }
                    }
                    val drmDeferred = async {
                        trace("Search:loadDrm") { getSimpleDrmInfoList(appContext) }
                    }

                    _loadedItems.value =
                        LoadedItems(
                            audio = audioDeferred.await(),
                            video = videoDeferred.await(),
                            drms = drmDeferred.await(),
                        )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _loadedItems.value = LoadedItems()
                }
            }
    }

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    fun setSearchQuery(query: String) {
        if (queryState.text.toString() != query) {
            queryState.setTextAndPlaceCursorAtEnd(query)
        }
        savedStateHandle["search_query"] = query
    }

    fun requestExpand() {
        isSearchExpanded = true
        _expandRequests.trySend(Unit)
    }

    fun clearSearchQuery() {
        queryState.clearText()
        savedStateHandle["search_query"] = ""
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

    private companion object {
        const val KEY_SEARCH_EXPANDED = "search_expanded"
    }
}
