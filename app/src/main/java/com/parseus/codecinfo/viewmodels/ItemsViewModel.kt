package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.objectListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import androidx.tracing.traceAsync
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoCached
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import com.parseus.codecinfo.data.drm.isDetailedDrmInfoCached
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.shouldLimitBackgroundWork
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

class ItemsViewModel : ViewModel() {

    private val _allAudioState = MutableStateFlow<ObjectList<CodecSimpleInfo>?>(null)
    val allAudioState: StateFlow<ObjectList<CodecSimpleInfo>?> = _allAudioState.asStateFlow()

    private val _allVideoState = MutableStateFlow<ObjectList<CodecSimpleInfo>?>(null)
    val allVideoState: StateFlow<ObjectList<CodecSimpleInfo>?> = _allVideoState.asStateFlow()

    private val _allDrmsState = MutableStateFlow<ObjectList<DrmSimpleInfo>?>(null)
    val allDrmsState: StateFlow<ObjectList<DrmSimpleInfo>?> = _allDrmsState.asStateFlow()

    private val _refreshDetailsTrigger = MutableSharedFlow<Unit>()
    val refreshDetailsTrigger: SharedFlow<Unit> = _refreshDetailsTrigger.asSharedFlow()

    // A channel keeps the request until the UI starts collecting, e.g. on a cold start.
    private val _selectTabRequests = Channel<Int>(Channel.CONFLATED)
    val selectTabFlow: Flow<Int> = _selectTabRequests.receiveAsFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    private val _activeScrollers = MutableStateFlow<Set<String>>(emptySet())

    private var loadDataJob: Job? = null
    private var preCacheJob: Job? = null
    private var visiblePrefetchJob: Job? = null

    private var loadedDataVersion = _dataVersion.value

    var currentHomePage: Int = InfoType.Audio.tabPosition

    fun loadData(context: Context) {
        if (_allAudioState.value != null || loadDataJob?.isActive == true) return
        val appContext = context.applicationContext
        loadDataJob =
            viewModelScope.launch {
                appContext.settingsRepository.isLoaded.first { it }

                val audioJob =
                    launch(Dispatchers.IO) {
                        trace("loadAudioCodecs") {
                            _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
                        }
                    }
                val videoJob =
                    launch(Dispatchers.IO) {
                        trace("loadVideoCodecs") {
                            _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
                        }
                    }
                launch(Dispatchers.IO) {
                    trace("loadDrmInfo") {
                        _allDrmsState.update { getSimpleDrmInfoList(appContext) }
                    }
                }

                audioJob.join()
                videoJob.join()

                preCacheHotCodecs(appContext)
            }
    }

    fun refreshData(context: Context) =
        trace("refreshData") {
            val appContext = context.applicationContext
            viewModelScope.launch {
                appContext.settingsRepository.isLoaded.first { it }

                preCacheJob?.cancel()
                visiblePrefetchJob?.cancel()
                clearCodecCaches()
                clearDrmCaches()
                loadedDataVersion = _dataVersion.updateAndGet { it + 1 }

                _allAudioState.update { null }
                _allVideoState.update { null }
                _allDrmsState.update { null }

                _refreshDetailsTrigger.emit(Unit)

                // Force immediate reload instead of waiting for next loadData call
                val audioJob =
                    launch(Dispatchers.IO) {
                        _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
                    }
                val videoJob =
                    launch(Dispatchers.IO) {
                        _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
                    }
                launch(Dispatchers.IO) {
                    _allDrmsState.update { getSimpleDrmInfoList(appContext) }
                }

                audioJob.join()
                videoJob.join()

                preCacheHotCodecs(appContext)
            }
        }

    fun refreshCodecs(context: Context) =
        trace("refreshCodecs") {
            val appContext = context.applicationContext
            viewModelScope.launch {
                appContext.settingsRepository.isLoaded.first { it }

                preCacheJob?.cancel()
                visiblePrefetchJob?.cancel()
                clearCodecCaches()
                loadedDataVersion = _dataVersion.updateAndGet { it + 1 }

                val audioJob =
                    launch(Dispatchers.IO) {
                        _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
                    }
                val videoJob =
                    launch(Dispatchers.IO) {
                        _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
                    }

                audioJob.join()
                videoJob.join()

                preCacheHotCodecs(appContext)
            }
        }

    /**
     * Reloads the lists if they were refreshed in another window. Shared caches are already up to
     * date, so they aren't cleared here.
     *
     * @return true if the lists were outdated
     */
    fun syncWithOtherWindows(context: Context): Boolean {
        val currentVersion = _dataVersion.value
        if (loadedDataVersion == currentVersion) return false
        loadedDataVersion = currentVersion

        val appContext = context.applicationContext
        viewModelScope.launch {
            launch(Dispatchers.IO) {
                _allAudioState.value = getSimpleCodecInfoList(appContext, true)
            }
            launch(Dispatchers.IO) {
                _allVideoState.value = getSimpleCodecInfoList(appContext, false)
            }
            launch(Dispatchers.IO) { _allDrmsState.value = getSimpleDrmInfoList(appContext) }
            _refreshDetailsTrigger.emit(Unit)
        }
        return true
    }

    private fun preCacheHotCodecs(context: Context) {
        preCacheJob?.cancel()
        val appContext = context.applicationContext
        preCacheJob =
            viewModelScope.launch(Dispatchers.IO) {
                traceAsync("preCacheHotCodecs", traceCookieCounter.incrementAndGet()) {
                    if (_isAmbientMode.value || appContext.shouldLimitBackgroundWork()) {
                        return@traceAsync
                    }

                    val audio = _allAudioState.value ?: emptyObjectList()
                    val video = _allVideoState.value ?: emptyObjectList()
                    val hotCodecs = selectHotCodecs(audio, video)

                    for (i in 0 until hotCodecs.size) {
                        if (!isActive || _isAmbientMode.value) break
                        _activeScrollers.first { it.isEmpty() }
                        val info = hotCodecs[i]
                        if (isDetailedCodecInfoCached(info.codecId, info.codecName)) continue
                        trace("preCache: ${info.codecName}") {
                            getDetailedCodecInfo(
                                appContext,
                                info.codecId,
                                info.codecName,
                                includeVendorParams = false,
                                logToLogcat = false,
                            )
                        }
                        yield()
                    }
                }
            }
    }

    fun prefetchVisibleItems(context: Context, items: List<SimpleInfo>) {
        if (items.isEmpty() || _isAmbientMode.value) return
        val appContext = context.applicationContext
        visiblePrefetchJob?.cancel()
        visiblePrefetchJob =
            viewModelScope.launch(Dispatchers.IO) {
                traceAsync("prefetchVisibleItems", traceCookieCounter.incrementAndGet()) {
                    if (appContext.shouldLimitBackgroundWork()) return@traceAsync

                    for (item in items) {
                        if (!isActive || _isAmbientMode.value) break
                        _activeScrollers.first { it.isEmpty() }
                        when (item) {
                            is CodecSimpleInfo -> {
                                if (isDetailedCodecInfoCached(item.codecId, item.codecName))
                                    continue
                                trace("preCacheVisible: ${item.codecName}") {
                                    getDetailedCodecInfo(
                                        appContext,
                                        item.codecId,
                                        item.codecName,
                                        includeVendorParams = false,
                                        logToLogcat = false,
                                    )
                                }
                            }
                            is DrmSimpleInfo -> {
                                if (isDetailedDrmInfoCached(item.drmUuid)) continue
                                trace("preCacheVisible: ${item.drmName}") {
                                    getDetailedDrmInfo(
                                        appContext,
                                        item.drmUuid,
                                        DrmVendor.getFromUuid(item.drmUuid),
                                        logToLogcat = false,
                                    )
                                }
                            }
                        }
                        yield()
                    }
                }
            }
    }

    fun setScrolling(sourceKey: String, isScrolling: Boolean) {
        _activeScrollers.update { current ->
            if (isScrolling) current + sourceKey else current - sourceKey
        }
    }

    fun updateAudioList(context: Context) =
        trace("updateAudioList") {
            if (_allAudioState.value != null || loadDataJob?.isActive == true) return@trace
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                appContext.settingsRepository.isLoaded.first { it }
                _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
            }
        }

    fun updateVideoList(context: Context) =
        trace("updateVideoList") {
            if (_allVideoState.value != null || loadDataJob?.isActive == true) return@trace
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                appContext.settingsRepository.isLoaded.first { it }
                _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
            }
        }

    fun updateDrmList(context: Context) =
        trace("updateDrmList") {
            if (_allDrmsState.value != null || loadDataJob?.isActive == true) return@trace
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                appContext.settingsRepository.isLoaded.first { it }
                _allDrmsState.update { getSimpleDrmInfoList(appContext) }
            }
        }

    /** Waits for the codec list to load. Returns null if the codec isn't on it. */
    suspend fun findCodec(codecId: String, codecName: String, isAudio: Boolean): CodecSimpleInfo? =
        (if (isAudio) allAudioState else allVideoState).filterNotNull().first().firstOrNull {
            it.codecId == codecId && it.codecName == codecName
        }

    /** Waits for the DRM list to load. Returns null if the DRM isn't on it. */
    suspend fun findDrm(drmUuid: UUID): DrmSimpleInfo? =
        allDrmsState.filterNotNull().first().firstOrNull { it.drmUuid == drmUuid }

    fun selectTab(position: Int) {
        currentHomePage = position
        _selectTabRequests.trySend(position)
    }

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
        if (isAmbient) {
            preCacheJob?.cancel()
            visiblePrefetchJob?.cancel()
        }
    }

    private fun selectHotCodecs(
        audio: ObjectList<CodecSimpleInfo>,
        video: ObjectList<CodecSimpleInfo>,
    ): ObjectList<CodecSimpleInfo> {
        val hotCodecs = mutableObjectListOf<CodecSimpleInfo>()
        for (i in 0 until HOT_MIME_TYPES.size) {
            val mimeType = HOT_MIME_TYPES[i]
            val source = if (mimeType.startsWith("audio/")) audio else video
            var best: CodecSimpleInfo? = null
            for (j in 0 until source.size) {
                val candidate = source[j]
                if (!candidate.codecId.equals(mimeType, ignoreCase = true)) continue
                if (best == null || isBetterHotCandidate(candidate, best)) {
                    best = candidate
                }
            }
            if (best != null) {
                hotCodecs.add(best)
            }
        }
        return hotCodecs
    }

    private fun isBetterHotCandidate(
        candidate: CodecSimpleInfo,
        current: CodecSimpleInfo,
    ): Boolean {
        if (candidate.isEncoder != current.isEncoder) return !candidate.isEncoder
        val candidateSecure = candidate.codecName.endsWith(".secure", ignoreCase = true)
        val currentSecure = current.codecName.endsWith(".secure", ignoreCase = true)
        if (candidateSecure != currentSecure) return !candidateSecure
        if (candidate.isHardwareAccelereated != current.isHardwareAccelereated) {
            return candidate.isHardwareAccelereated
        }
        return false
    }

    companion object {
        val VISIBLE_PREFETCH_DEBOUNCE = 100.milliseconds
        const val VISIBLE_PREFETCH_LOOKAHEAD = 2
        private val traceCookieCounter = AtomicInteger(0)

        // Shared between windows, incremented each time the lists are refreshed in any of them.
        private val _dataVersion = MutableStateFlow(0)
        val dataVersion: StateFlow<Int> = _dataVersion.asStateFlow()

        private val HOT_MIME_TYPES =
            objectListOf(
                "video/avc",
                "video/hevc",
                "video/av01",
                "video/x-vnd.on2.vp9",
                "audio/mp4a-latm",
                "audio/mpeg",
                "audio/opus",
                "audio/flac",
            )
    }
}
