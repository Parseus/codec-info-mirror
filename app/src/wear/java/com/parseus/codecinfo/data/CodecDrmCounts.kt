package com.parseus.codecinfo.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Immutable data class CodecDrmCounts(val codecs: Int, val drms: Int)

suspend fun getCodecDrmCounts(context: Context): CodecDrmCounts =
    withContext(Dispatchers.IO) {
        context.settingsRepository.isLoaded.first { it }
        val audioCodecs = async { getSimpleCodecInfoList(context, true) }
        val videoCodecs = async { getSimpleCodecInfoList(context, false) }
        val drmInfo = async { getSimpleDrmInfoList(context) }
        CodecDrmCounts(
            codecs = audioCodecs.await().size + videoCodecs.await().size,
            drms = drmInfo.await().size,
        )
    }
