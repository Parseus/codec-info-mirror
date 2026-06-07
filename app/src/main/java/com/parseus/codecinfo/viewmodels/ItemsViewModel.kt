package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.isBatterySaverActive
import com.parseus.codecinfo.utils.isTv
import com.parseus.codecinfo.utils.isWear
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.time.Duration.Companion.milliseconds

class ItemsViewModel : ViewModel() {

    private val _allAudioState = MutableStateFlow<ObjectList<CodecSimpleInfo>?>(null)
    val allAudioState: StateFlow<ObjectList<CodecSimpleInfo>?> = _allAudioState.asStateFlow()

    private val _allVideoState = MutableStateFlow<ObjectList<CodecSimpleInfo>?>(null)
    val allVideoState: StateFlow<ObjectList<CodecSimpleInfo>?> = _allVideoState.asStateFlow()

    private val _allDrmsState = MutableStateFlow<ObjectList<DrmSimpleInfo>?>(null)
    val allDrmsState: StateFlow<ObjectList<DrmSimpleInfo>?> = _allDrmsState.asStateFlow()

    private val _refreshDetailsTrigger = MutableSharedFlow<Unit>()
    val refreshDetailsTrigger: SharedFlow<Unit> = _refreshDetailsTrigger.asSharedFlow()

    private val _selectTabFlow = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val selectTabFlow = _selectTabFlow.asSharedFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    private var preCacheJob: Job? = null

    private fun getPreCacheDelay(context: Context) =
        if (context.isTv() || context.isWear()) PRECACHE_DELAY_TV_AND_WEAR else PRECACHE_DELAY

    fun loadData(context: Context) {
        if (_allAudioState.value != null) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            appContext.settingsRepository.isLoaded.first { it }

            val audioJob = launch(Dispatchers.IO) {
                trace("loadAudioCodecs") {
                    _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
                }
            }
            val videoJob = launch(Dispatchers.IO) {
                trace("loadVideoCodecs") {
                    _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
                }
            }
            val drmJob = launch(Dispatchers.IO) {
                trace("loadDrmInfo") {
                    _allDrmsState.update { getSimpleDrmInfoList(appContext) }
                }
            }

            audioJob.join()
            videoJob.join()
            drmJob.join()

            preCacheDetails(appContext)
        }
    }

    fun refreshData(context: Context) = trace("refreshData") {
        val appContext = context.applicationContext
        viewModelScope.launch {
            appContext.settingsRepository.isLoaded.first { it }

            preCacheJob?.cancel()
            clearCodecCaches()
            clearDrmCaches()

            _allAudioState.update { null }
            _allVideoState.update { null }
            _allDrmsState.update { null }

            _refreshDetailsTrigger.emit(Unit)

            // Force immediate reload instead of waiting for next loadData call
            val audioJob = launch(Dispatchers.IO) {
                _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
            }
            val videoJob = launch(Dispatchers.IO) {
                _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
            }
            val drmJob = launch(Dispatchers.IO) {
                _allDrmsState.update { getSimpleDrmInfoList(appContext) }
            }

            audioJob.join()
            videoJob.join()
            drmJob.join()

            preCacheDetails(appContext)
        }
    }

    private fun preCacheDetails(context: Context) {
        preCacheJob?.cancel()
        val appContext = context.applicationContext
        preCacheJob = viewModelScope.launch(Dispatchers.IO) {
            trace("preCacheDetails") {
                val audio = _allAudioState.value ?: emptyObjectList()
                val video = _allVideoState.value ?: emptyObjectList()
                val drms = _allDrmsState.value ?: emptyObjectList()

                val highPriorityMimeTypes = objectListOf("avc", "hevc", "av01", "vp9", "aac", "mp3")

                val prioritizedCodecs = (audio.asList() + video.asList()).sortedWith(
                    compareByDescending<CodecSimpleInfo> { it.isHardwareAccelereated }
                        .thenByDescending { info ->
                            var anyMatches = false
                            for (i in 0 until highPriorityMimeTypes.size) {
                                if (info.codecId.contains(highPriorityMimeTypes[i], ignoreCase = true)) {
                                    anyMatches = true
                                    break
                                }
                            }
                            anyMatches
                        }
                )

                val prioritizedDrms = drms.asList().sortedByDescending {
                    it.drmName.contains("Widevine", true) || it.drmName.contains("Clearkey", true)
                }

                for (info in prioritizedCodecs) {
                    if (!isActive || _isAmbientMode.value || appContext.isBatterySaverActive()) break
                    trace("preCache: ${info.codecName}") {
                        getDetailedCodecInfo(appContext, info.codecId, info.codecName)
                    }
                    yield()
                    delay(getPreCacheDelay(appContext).milliseconds)
                }
                for (info in prioritizedDrms) {
                    if (!isActive || _isAmbientMode.value || appContext.isBatterySaverActive()) break
                    trace("preCache: ${info.drmName}") {
                        getDetailedDrmInfo(appContext, info.drmUuid, DrmVendor.getFromUuid(info.drmUuid))
                    }
                    yield()
                    delay(getPreCacheDelay(appContext).milliseconds)
                }
            }
        }
    }

    fun updateAudioList(context: Context) = trace("updateAudioList") {
        if (_allAudioState.value != null) return@trace
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            appContext.settingsRepository.isLoaded.first { it }
            _allAudioState.update { getSimpleCodecInfoList(appContext, true) }
        }
    }

    fun updateVideoList(context: Context) = trace("updateVideoList") {
        if (_allVideoState.value != null) return@trace
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            appContext.settingsRepository.isLoaded.first { it }
            _allVideoState.update { getSimpleCodecInfoList(appContext, false) }
        }
    }

    fun updateDrmList(context: Context) = trace("updateDrmList") {
        if (_allDrmsState.value != null) return@trace
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            appContext.settingsRepository.isLoaded.first { it }
            _allDrmsState.update { getSimpleDrmInfoList(appContext) }
        }
    }

    fun selectTab(position: Int) {
        _selectTabFlow.tryEmit(position)
    }

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    companion object {
        // Precaching all details could potentially cause CPU spikes on lower-end devices,
        // so a small delay like that should (at least partially) avoid them.
        private const val PRECACHE_DELAY = 50L
        // Typically TV and wear devices feature an underpowered hardware, so I'm not confident
        // that mobile's 50 ms delay would be enough here.
        private const val PRECACHE_DELAY_TV_AND_WEAR = 100L
    }

}