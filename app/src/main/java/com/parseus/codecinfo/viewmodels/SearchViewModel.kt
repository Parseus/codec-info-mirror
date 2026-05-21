package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import com.parseus.codecinfo.data.settingsRepository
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

@OptIn(FlowPreview::class)
class SearchViewModel : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    private val _searchResultState = MutableStateFlow(SearchResultState())
    val searchResultState: StateFlow<SearchResultState> = _searchResultState.asStateFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    private var allAudio: ObjectList<CodecSimpleInfo> = emptyObjectList()
    private var allVideo: ObjectList<CodecSimpleInfo> = emptyObjectList()
    private var allDrms: ObjectList<DrmSimpleInfo> = emptyObjectList()

    private var initJob: Job? = null

    fun initData(context: Context) {
        if (allAudio.isNotEmpty() || initJob?.isActive == true) return
        val appContext = context.applicationContext

        initJob = viewModelScope.launch(Dispatchers.IO) {
            appContext.settingsRepository.isLoaded.first { it }
            try {
                val audioDeferred = async { trace("Search:loadAudio") { getSimpleCodecInfoList(appContext, true) } }
                val videoDeferred = async { trace("Search:loadVideo") { getSimpleCodecInfoList(appContext, false) } }
                val drmDeferred = async { trace("Search:loadDrm") { getSimpleDrmInfoList(appContext) } }

                allAudio = audioDeferred.await()
                allVideo = videoDeferred.await()
                allDrms = drmDeferred.await()

                searchQuery
                    .debounce(100L)
                    .filter { !_isAmbientMode.value }
                    .map { query ->
                        if (query.isBlank()) {
                            SearchResultState(isQueryEmpty = true, query = query)
                        } else {
                            trace("Search:filter") {
                                val queryWords = query.trim().split(Regex("\\s+"))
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
        searchQuery.value = query
    }
}
