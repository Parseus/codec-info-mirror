package com.parseus.codecinfo.ui.widgets

import android.content.Context
import androidx.collection.ObjectList
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.fastAny
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class WidgetSummary(
    val audioCodecs: Int,
    val videoCodecs: Int,
    val drms: Int,
    val hwAudioCodecs: Int,
    val hwVideoCodecs: Int,
    val showHwSublabel: Boolean,
    val hasDeviceWarnings: Boolean,
) {
    val totalCodecs: Int
        get() = audioCodecs + videoCodecs
}

suspend fun loadWidgetSummary(context: Context): WidgetSummary =
    withContext(Dispatchers.IO) {
        context.settingsRepository.isLoaded.first { it }
        val audioDeferred = async { getSimpleCodecInfoList(context, isAudio = true) }
        val videoDeferred = async { getSimpleCodecInfoList(context, isAudio = false) }
        val drmDeferred = async { getSimpleDrmInfoList(context) }
        val dbDeferred = async { loadDatabases(context) }

        val audioCodecs = audioDeferred.await()
        val videoCodecs = videoDeferred.await()
        val drms = drmDeferred.await()
        dbDeferred.await()

        val settings = context.settingsRepository.getSettingsSync()
        val hasDeviceWarnings = DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) }

        WidgetSummary(
            audioCodecs = audioCodecs.size,
            videoCodecs = videoCodecs.size,
            drms = drms.size,
            hwAudioCodecs = countHardwareCodecs(audioCodecs),
            hwVideoCodecs = countHardwareCodecs(videoCodecs),
            showHwSublabel = !settings.showHwCodecsOnly,
            hasDeviceWarnings = hasDeviceWarnings,
        )
    }

private fun countHardwareCodecs(codecs: ObjectList<CodecSimpleInfo>): Int {
    var count = 0
    codecs.forEach { codec ->
        if (codec.isHardwareAccelereated) {
            count++
        }
    }
    return count
}

internal fun previewWidgetSummary(): WidgetSummary =
    WidgetSummary(
        audioCodecs = 24,
        videoCodecs = 18,
        drms = 2,
        hwAudioCodecs = 12,
        hwVideoCodecs = 8,
        showHwSublabel = true,
        hasDeviceWarnings = false,
    )
