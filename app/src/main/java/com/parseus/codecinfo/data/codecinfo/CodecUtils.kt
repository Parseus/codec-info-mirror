package com.parseus.codecinfo.data.codecinfo

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat.*
import android.media.CamcorderProfile
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecInfo.CodecCapabilities.*
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.util.Log
import android.util.Range
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.collection.*
import androidx.tracing.trace
import com.parseus.codecinfo.*
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.codecinfo.colorformats.*
import com.parseus.codecinfo.data.codecinfo.profilelevels.*
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.*
import java.util.*
import java.util.Locale
import kotlin.math.min
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Source:
// https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android10-release/media/java/android/media/MediaCodecInfo.java#1052
private const val DEFAULT_MAX_INPUT_CHANNEL_LIMIT = 30
private const val DEFAULT_MAX_FRAME_RATE = 960
private const val DEFAULT_MAX_SIZE = 32768

// Source:
// https://web.archive.org/web/20170503180053/http://www.divx.com/files/DivX-Profiles_Tech-Specs.pdf
// Assume the best possible resolution and framerate, if unknown.
private const val DIVX4_480P_MAX_FRAME_RATE = 30
private const val DIVX4_576P_MAX_FRAME_RATE = 25
private const val DIVX6_720P_MAX_FRAME_RATE = 60
private const val DIVX6_1080P_MAX_FRAME_RATE = 30
private val DIVX4_MAX_RESOLUTION = intArrayOf(720, 576)
private val DIVX6_MAX_RESOLUTION = intArrayOf(1920, 1080)

// Source:
// https://web.archive.org/web/20061231025413/http://www.sparta.lu.se/~bjorn/whitney/references/ac3spec.pdf
private const val AC3_MAX_SAMPLE_RATE = 48000

private const val GOOGLE_RAW_DECODER = "OMX.google.raw.decoder"
private const val MEDIATEK_RAW_DECODER = "OMX.MTK.AUDIO.DECODER.RAW"

// Source:
// https://android.googlesource.com/platform/frameworks/base/+/master/media/java/android/media/MediaCodecInfo.java#1883
private const val SECURITY_MODEL_TRUSTED_CONTENT_ONLY = 2

private val incorrectMpeg4ResolutionModelList =
    objectListOf(
        "Nokia 1",
        "moto c",
        "infinix x650",
        "LG-X230",
        "twist 2 pro",
    )

private val platformSupportedTypes =
    arrayOf(
        "audio/3gpp",
        "audio/amr-mb",
        "audio/amr-wb",
        "audio/flac",
        "audio/g711-alaw",
        "audio/g711-mlaw",
        "audio/gsm",
        "audio/mp4a-latm",
        "audio/mpeg",
        "audio/opus",
        "audio/raw",
        "audio/vorbis",
    )

private val framerateResolutions =
    arrayOf(
        intArrayOf(176, 144),
        intArrayOf(256, 144),
        intArrayOf(320, 240),
        intArrayOf(426, 240),
        intArrayOf(480, 360),
        intArrayOf(640, 360),
        intArrayOf(640, 480),
        intArrayOf(854, 480),
        intArrayOf(720, 576),
        intArrayOf(1280, 720),
        intArrayOf(1920, 1080),
        intArrayOf(2560, 1440),
        intArrayOf(3840, 2160),
        intArrayOf(7680, 4320),
    )
// Resolution class paired with an optional format string resource (0 = none) for its variant.
private val framerateClasses =
    arrayOf(
        "144p" to 0,
        "144p" to R.string.resolution_youtube,
        "240p" to 0,
        "240p" to R.string.resolution_widescreen,
        "360p" to 0,
        "360p" to R.string.resolution_widescreen,
        "480p" to 0,
        "480p" to R.string.resolution_widescreen,
        "576p" to 0,
        "720p" to 0,
        "1080p" to 0,
        "1440p" to 0,
        "4K" to 0,
        "8K" to 0,
    )

private val knownVendorLowLatencyOptions =
    objectListOf(
        // Qualcomm
        // https://cs.android.com/android/platform/superproject/+/master:hardware/qcom/sdm845/media/mm-video-v4l2/vidc/vdec/src/omx_vdec_extensions.hpp
        "vendor.qti-ext-dec-picture-order.enable",
        "vendor.qti-ext-dec-low-latency.enable",
        // https://cs.android.com/android/platform/superproject/+/master:hardware/qcom/sdm845/media/mm-video-v4l2/vidc/venc/src/omx_video_extensions.hpp
        "vendor.gti-ext-enc-low-latency.enable",

        // Samsung (Exynos only)
        // https://github.com/LineageOS/android_hardware_samsung_slsi-linaro_codec2/blob/lineage-22.2/include/api/ExynosC2Constants.h
        "vendor.rtc-ext-dec-low-latency.enable",
        "vendor.rtc-ext-enc-low-latency.enable",

        // Mediatek
        // https://github.com/yuan1617/Framwork/blob/master/frameworks/av/media/libstagefright/ACodec.cpp
        "vdec-lowlatency",
        "vendor.mtk-codec2.low-latency-mode",
        "vendor.mtk.ext.venc.wfd.low-latency-enabled",

        // HiSilicon
        // https://developer.huawei.com/consumer/cn/forum/topic/0202325564295980115
        "vendor.hisi-ext-low-latency-video-dec.video-scene-for-low-latency-req",

        // Amlogic
        // https://github.com/codewalkerster/android_vendor_amlogic_common_prebuilt_libstagefrighthw/commit/41fefc4e035c476d58491324a5fe7666bfc2989e
        "vendor.low-latency.enable",
    )

private val codecListLock = Any()
@Volatile private var mediaCodecInfos: Array<MediaCodecInfo> = emptyArray()
@Volatile private var mediaCodecInfoMap: ScatterMap<String, MediaCodecInfo> = emptyScatterMap()
@Volatile private var knownProblemsMap: ScatterMap<String, ObjectList<KnownProblem>>? = null

private var audioCodecList: ObjectList<CodecSimpleInfo>? = null
private var videoCodecList: ObjectList<CodecSimpleInfo>? = null

private const val VENDOR_LOW_LATENCY_PROPERTY_ID = -1L
private const val VENDOR_PARAMETERS_PROPERTY_ID = -2L

private class CachedCodecDetails(
    val properties: ObjectList<DetailsProperty>,
    val hasVendorDetails: Boolean,
    val lowLatencyInsertIndex: Int = -1,
    val vendorParamsInsertIndex: Int = -1,
)

private val detailedCodecInfos = mutableScatterMapOf<String, CachedCodecDetails>()
private val cachedCapabilities = mutableScatterMapOf<String, MediaCodecInfo.CodecCapabilities>()

private val codecListMutex = Mutex()

fun clearCodecCaches() {
    synchronized(codecListLock) {
        audioCodecList = null
        videoCodecList = null
        knownProblemsMap = null
    }
    synchronized(detailedCodecInfos) {
        detailedCodecInfos.clear()
    }
    synchronized(cachedCapabilities) {
        cachedCapabilities.clear()
    }
}

suspend fun getSimpleCodecInfoList(
    context: Context,
    isAudio: Boolean,
): ObjectList<CodecSimpleInfo> {
    synchronized(codecListLock) {
        val list = if (isAudio) audioCodecList else videoCodecList
        if (list != null) {
            return list
        }
    }

    return codecListMutex.withLock {
        synchronized(codecListLock) {
            val list = if (isAudio) audioCodecList else videoCodecList
            if (list != null) {
                return@withLock list
            }
        }

        if (mediaCodecInfos.isEmpty()) {
            synchronized(codecListLock) {
                if (mediaCodecInfos.isEmpty()) {
                    mediaCodecInfos =
                        try {
                            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
                        } catch (_: Exception) {
                            // Some devices (like Xiaomi Redmi Note 4) seem to
                            // throw an exception when trying to list codecs.
                            // Return an empty list to inform the user abput it.
                            return emptyObjectList()
                        }

                    val isOppoR9 = SDK_INT <= Build.VERSION_CODES.N_MR1 && Build.DEVICE == "R9"
                    if (
                        isOppoR9 &&
                            mediaCodecInfos.none { it.name == GOOGLE_RAW_DECODER } &&
                            mediaCodecInfos.any { it.name == MEDIATEK_RAW_DECODER }
                    ) {
                        // Oppo R9 does not list a generic raw audio decoder, yet it can be
                        // instantiated by name.
                        try {
                            val rawMediaCodec = MediaCodec.createByCodecName(GOOGLE_RAW_DECODER)
                            try {
                                //noinspection NewApi
                                mediaCodecInfos += rawMediaCodec.codecInfo
                            } finally {
                                rawMediaCodec.release()
                            }
                        } catch (_: Exception) {}
                    }

                    mediaCodecInfoMap =
                        mutableScatterMapOf<String, MediaCodecInfo>().apply {
                            mediaCodecInfos.forEach { put(it.name, it) }
                        }
                }
            }
        }

        loadDatabases(context)

        val settings = context.settingsRepository.getSettingsSync()
        val showHwCodecsOnly = settings.showHwCodecsOnly
        val showAliases = settings.showAliases
        val filteringOption = settings.filterType.toInt()
        val audioList = mutableObjectListOf<CodecSimpleInfo>()
        val videoList = mutableObjectListOf<CodecSimpleInfo>()

        if (knownProblemsMap == null && KNOWN_PROBLEMS_DB.isNotEmpty()) {
            synchronized(codecListLock) {
                if (knownProblemsMap == null) {
                    knownProblemsMap =
                        mutableScatterMapOf<String, ObjectList<KnownProblem>>().apply {
                            KNOWN_PROBLEMS_DB.fastGroupBy {
                                    it.codecName?.lowercase(Locale.ENGLISH)
                                }
                                .forEach { [name, list] -> if (name != null) put(name, list) }
                        }
                }
            }
        }

        val seenAudioCodecs = mutableScatterSetOf<String>()
        val seenVideoCodecs = mutableScatterSetOf<String>()

        trace("iterateAndQueryCodecs") {
            for ([codecIndex, mediaCodecInfo] in mediaCodecInfos.withIndex()) {
                val types = mediaCodecInfo.supportedTypes
                // Code for extension function is copied here to reduce the number of array
                // allocations.
                val isAudioCodec = types.any { it.contains("audio", true) }
                val isHardwareAccelerated = isHardwareAccelerated(mediaCodecInfo, isAudioCodec)

                if (showHwCodecsOnly && !isHardwareAccelerated) {
                    continue
                }

                if (
                    (filteringOption == 0 && mediaCodecInfo.isEncoder) ||
                        (filteringOption == 1 && !mediaCodecInfo.isEncoder)
                ) {
                    continue
                }

                if (SDK_INT >= Build.VERSION_CODES.Q) {
                    if (!showAliases && mediaCodecInfo.isAlias) {
                        continue
                    }
                }

                types.forEachIndexed { index, codecId ->
                    val codecName = mediaCodecInfo.name
                    val seenSet = if (isAudioCodec) seenAudioCodecs else seenVideoCodecs
                    val seenKey = "$codecId:$codecName"

                    if (seenKey in seenSet) {
                        return@forEachIndexed
                    }

                    val capabilities =
                        try {
                            mediaCodecInfo.getCapabilitiesForType(codecId)
                        } catch (_: Exception) {
                            // Some devices (e.g. Kindle Fire HD) can report a codec in the
                            // supported list
                            // but don't really implement it (or it's buggy). In this case just skip
                            // this.
                            return@forEachIndexed
                        }

                    if (codecId.startsWith("wfd")) {
                        // This type of video codecs can't be properly queried.
                        return@forEachIndexed
                    }

                    val overrideM4pvEsdp =
                        codecId == "video/mp4v-esdp" && codecName == "OMX.google.mpeg4.decoder"
                    if (!overrideM4pvEsdp) {
                        synchronized(cachedCapabilities) {
                            cachedCapabilities["$codecId/$codecName"] = capabilities
                        }
                    }

                    val hasKnownProblem =
                        knownProblemsMap?.get(codecName.lowercase(Locale.ENGLISH))?.any {
                            it.isAffected(context, codecName)
                        } ?: false

                    val codecSimpleInfo =
                        CodecSimpleInfo(
                            (codecIndex * 100 + index).toLong(),
                            codecId,
                            codecName,
                            isAudioCodec,
                            mediaCodecInfo.isEncoder,
                            isHardwareAccelerated,
                            hasKnownProblem,
                        )

                    val targetList = if (isAudioCodec) audioList else videoList
                    targetList.add(codecSimpleInfo)
                    seenSet.add(seenKey)
                }
            }
        }

        val sortType = settings.sortType.toInt()
        val comparator: Comparator<CodecSimpleInfo> =
            when (sortType) {
                0 -> compareBy({ it.codecId }, { it.codecName })
                1 -> compareByDescending<CodecSimpleInfo> { it.codecId }.thenBy { it.codecName }
                2 -> compareBy({ it.codecName }, { it.codecId })
                else -> compareByDescending<CodecSimpleInfo> { it.codecName }.thenBy { it.codecId }
            }

        if (!audioList.isEmpty()) audioList.asMutableList().sortWith(comparator)
        if (!videoList.isEmpty()) videoList.asMutableList().sortWith(comparator)

        synchronized(codecListLock) {
            if (audioCodecList == null) audioCodecList = audioList
            if (videoCodecList == null) videoCodecList = videoList
            (if (isAudio) audioCodecList else videoCodecList) ?: emptyObjectList()
        }
    }
}

fun isDetailedCodecInfoCached(codecId: String, codecName: String): Boolean {
    val combinedCodecName = "$codecId/$codecName"
    synchronized(detailedCodecInfos) {
        return detailedCodecInfos[combinedCodecName] != null
    }
}

fun isDetailedCodecInfoComplete(codecId: String, codecName: String): Boolean {
    val combinedCodecName = "$codecId/$codecName"
    synchronized(detailedCodecInfos) {
        return detailedCodecInfos[combinedCodecName]?.hasVendorDetails == true
    }
}

fun getCachedDetailedCodecInfo(codecId: String, codecName: String): ObjectList<DetailsProperty>? {
    val combinedCodecName = "$codecId/$codecName"
    synchronized(detailedCodecInfos) {
        return detailedCodecInfos[combinedCodecName]?.properties
    }
}

suspend fun getDetailedCodecInfo(
    context: Context,
    codecId: String,
    codecName: String,
    includeVendorParams: Boolean = true,
    logToLogcat: Boolean = true,
): ObjectList<DetailsProperty> =
    trace("getDetailedCodecInfo") {
        val combinedCodecName = "$codecId/$codecName"
        val existing =
            synchronized(detailedCodecInfos) {
                detailedCodecInfos[combinedCodecName]
            }
        if (existing != null) {
            if (
                !includeVendorParams || existing.hasVendorDetails || SDK_INT < Build.VERSION_CODES.S
            ) {
                return@trace existing.properties.also {
                    if (logToLogcat) {
                        saveToLogcat(context, codecId, codecName, it)
                    }
                }
            }

            val enriched = enrichCodecDetailsWithVendorParams(context, codecName, existing)
            synchronized(detailedCodecInfos) {
                val current = detailedCodecInfos[combinedCodecName]
                if (current == null || !current.hasVendorDetails) {
                    detailedCodecInfos[combinedCodecName] = enriched
                }
            }
            return@trace enriched.properties.also {
                if (logToLogcat) {
                    saveToLogcat(context, codecId, codecName, it)
                }
            }
        }

        loadDatabases(context)

        val mediaCodecInfo = mediaCodecInfoMap[codecName] ?: return@trace emptyObjectList()

        // Google uses the same decoder for both DP and non-DP content for MPEG-4,
        // but in the first case codec capabilities can't be queried properly,
        // so copying capabilities for video/mp4v-es seems like the best possible thing to do.
        val overrideM4pvEsdp =
            codecId == "video/mp4v-esdp" && codecName == "OMX.google.mpeg4.decoder"
        val capabilities =
            if (!overrideM4pvEsdp) {
                synchronized(cachedCapabilities) {
                    cachedCapabilities.remove(combinedCodecName)
                } ?: mediaCodecInfo.getCapabilitiesForType(codecId)
            } else {
                mediaCodecInfo.getCapabilitiesForType("video/mp4v-es")
            }

        val isAudio = mediaCodecInfo.isAudioCodec()
        val isEncoder = mediaCodecInfo.isEncoder
        val needsVendorQuery = SDK_INT >= Build.VERSION_CODES.S && isVendor(mediaCodecInfo)

        val propertyList = mutableObjectListOf<DetailsProperty>()

        if (SDK_INT >= Build.VERSION_CODES.Q && mediaCodecInfo.isAlias) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.alias_for),
                    mediaCodecInfo.canonicalName,
                )
            )
        }

        val isSoftwareOnly = isSoftwareOnly(mediaCodecInfo, isAudio)
        if (SDK_INT >= Build.VERSION_CODES.Q) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.hardware_acceleration),
                    isHardwareAccelerated(mediaCodecInfo, isAudio).toString(),
                )
            )
        } else {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.hardware_acceleration),
                    (!isSoftwareOnly).toString(),
                )
            )
        }
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.software_only),
                isSoftwareOnly.toString(),
            )
        )

        var lowLatencyInsertIndex = -1
        var vendorParamsInsertIndex = -1

        try {
            if (SDK_INT >= Build.VERSION_CODES.R) {
                if (!isEncoder && capabilities.isFeatureSupported(FEATURE_LowLatency)) {
                    propertyList.addFeature(
                        context,
                        capabilities,
                        FEATURE_LowLatency,
                        R.string.low_latency_decoder,
                    )
                } else if (needsVendorQuery) {
                    lowLatencyInsertIndex = propertyList.size
                }
            }

            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.codec_provider),
                    context.getString(
                        if (isVendor(mediaCodecInfo)) R.string.codec_provider_oem
                        else R.string.codec_provider_android
                    ),
                )
            )

            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.max_instances),
                    capabilities.maxSupportedInstances.toString(),
                )
            )

            if (SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                // getSecurityModel() returns a hardcoded value on API 36,
                // so there is no point in checking it on Android 16.
                addSecurityModel(context, mediaCodecInfo, propertyList)
            }

            if (isAudio) {
                getAudioCapabilities(context, codecId, codecName, capabilities, propertyList)
            } else {
                getVideoCapabilities(context, codecId, codecName, capabilities, propertyList)

                if (!isEncoder) {
                    propertyList.addFeature(
                        context,
                        capabilities,
                        FEATURE_AdaptivePlayback,
                        R.string.adaptive_playback,
                    )

                    if (SDK_INT >= Build.VERSION_CODES.O) {
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_PartialFrame,
                            R.string.partial_frames,
                        )
                    }

                    propertyList.addFeature(
                        context,
                        capabilities,
                        FEATURE_SecurePlayback,
                        R.string.secure_playback,
                    )

                    if (SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_DetachedSurface,
                            R.string.detached_surface,
                        )
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_DynamicColorAspects,
                            R.string.dynamic_color_aspects,
                        )
                    }
                } else {
                    propertyList.addFeature(
                        context,
                        capabilities,
                        FEATURE_IntraRefresh,
                        R.string.intra_refresh,
                    )

                    if (SDK_INT >= Build.VERSION_CODES.S) {
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_QpBounds,
                            R.string.qp_bounds,
                        )
                    }
                    if (SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_EncodingStatistics,
                            R.string.encoding_statistics,
                        )
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_HdrEditing,
                            R.string.hdr_editing,
                        )
                    }
                    if (SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_HlgEditing,
                            R.string.hlg_editing,
                        )
                        propertyList.addFeature(
                            context,
                            capabilities,
                            FEATURE_Roi,
                            R.string.roi_encoding,
                        )
                    }
                    if (SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                        val schemas =
                            capabilities.encoderCapabilities?.supportedLayeringSchemas.orEmpty()
                        val schemasString =
                            if (schemas.isNotEmpty()) {
                                schemas.joinToString("\n")
                            } else {
                                context.getString(R.string.unknown_or_not_supported)
                            }
                        propertyList.add(
                            DetailsProperty(
                                propertyList.size.toLong(),
                                context.getString(R.string.supported_layering_schemas),
                                schemasString,
                            )
                        )
                    }
                }
            }

            if (SDK_INT >= Build.VERSION_CODES.Q) {
                propertyList.addFeature(
                    context,
                    capabilities,
                    FEATURE_DynamicTimestamp,
                    R.string.dynamic_timestamp,
                )
                propertyList.addFeature(
                    context,
                    capabilities,
                    FEATURE_MultipleFrames,
                    R.string.multiple_access_units,
                )
            }

            if (!isEncoder) {
                propertyList.addFeature(
                    context,
                    capabilities,
                    FEATURE_TunneledPlayback,
                    R.string.tunneled_playback,
                )

                if (SDK_INT >= Build.VERSION_CODES.Q) {
                    propertyList.addFeature(
                        context,
                        capabilities,
                        FEATURE_FrameParsing,
                        R.string.partial_access_units,
                    )
                }
            }

            val defaultMediaFormat = capabilities.defaultFormat

            val encoderCapabilities = if (isEncoder) capabilities.encoderCapabilities else null
            if (encoderCapabilities != null) {
                var bitrateModesString =
                    "${context.getString(R.string.cbr)}: " +
                        "${encoderCapabilities.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)}" +
                        "\n${context.getString(R.string.cq)}: " +
                        "${encoderCapabilities.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CQ)}" +
                        "\n${context.getString(R.string.vbr)}: " +
                        "${encoderCapabilities.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)}"
                if (SDK_INT >= Build.VERSION_CODES.S) {
                    bitrateModesString +=
                        "\n${context.getString(R.string.cbr_fd)}: " +
                            "${encoderCapabilities.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR_FD)}"
                }
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        context.getString(R.string.bitrate_modes),
                        bitrateModesString,
                    )
                )

                handleComplexityRange(
                    encoderCapabilities,
                    defaultMediaFormat,
                    context,
                    propertyList,
                )
                handleQualityRange(encoderCapabilities, defaultMediaFormat, propertyList, context)
            }

            addDefaultFormatMetadata(context, defaultMediaFormat, propertyList)

            if (needsVendorQuery) {
                vendorParamsInsertIndex = propertyList.size
            }

            val profileString =
                if (
                    codecId.contains("mp4a-latm") ||
                        codecId.contains("wma") ||
                        codecId.contains("iamf")
                ) {
                    context.getString(R.string.profiles)
                } else {
                    context.getString(R.string.profile_levels)
                }

            trace("getProfileLevels") {
                    getProfileLevels(context, codecId, codecName, capabilities)
                }
                ?.let {
                    propertyList.add(DetailsProperty(propertyList.size.toLong(), profileString, it))
                }
        } catch (_: Exception) {}

        val baseCached =
            CachedCodecDetails(
                properties = propertyList,
                hasVendorDetails = !needsVendorQuery,
                lowLatencyInsertIndex = lowLatencyInsertIndex,
                vendorParamsInsertIndex = vendorParamsInsertIndex,
            )
        val result =
            if (includeVendorParams && needsVendorQuery) {
                enrichCodecDetailsWithVendorParams(context, codecName, baseCached)
            } else {
                baseCached
            }

        synchronized(detailedCodecInfos) {
            val current = detailedCodecInfos[combinedCodecName]
            if (current == null || (!current.hasVendorDetails && result.hasVendorDetails)) {
                detailedCodecInfos[combinedCodecName] = result
            }
        }

        result.properties.also {
            if (logToLogcat) {
                saveToLogcat(context, codecId, codecName, it)
            }
        }
    }

@RequiresApi(Build.VERSION_CODES.S)
private fun enrichCodecDetailsWithVendorParams(
    context: Context,
    codecName: String,
    cached: CachedCodecDetails,
): CachedCodecDetails {
    val mediaCodecInfo = mediaCodecInfoMap[codecName] ?: return cached
    val isEncoder = mediaCodecInfo.isEncoder
    val vendorParams =
        try {
            val codec =
                trace("MediaCodec.createByCodecName") {
                    MediaCodec.createByCodecName(codecName)
                }
            try {
                // Descriptors must be queried before the codec is released.
                codec.supportedVendorParameters.map { name ->
                    name to runCatching { codec.getParameterDescriptor(name) }.getOrNull()?.type
                }
            } finally {
                codec.release()
            }
        } catch (_: Exception) {
            null
        }

    val baseProperties = cached.properties
    if (vendorParams == null) {
        return CachedCodecDetails(baseProperties, hasVendorDetails = true)
    }

    val hasLowLatencyToInsert = cached.lowLatencyInsertIndex >= 0
    val hasVendorParamsToInsert = cached.vendorParamsInsertIndex >= 0 && vendorParams.isNotEmpty()
    if (!hasLowLatencyToInsert && !hasVendorParamsToInsert) {
        return CachedCodecDetails(baseProperties, hasVendorDetails = true)
    }

    val updatedProperties = mutableObjectListOf<DetailsProperty>()
    updatedProperties.addAll(baseProperties)

    var indexOffset = 0
    if (hasLowLatencyToInsert) {
        val vendorLowLatencyKey =
            vendorParams.find { it.first in knownVendorLowLatencyOptions }?.first
        val featureString =
            if (vendorLowLatencyKey != null) {
                val supportStringResId =
                    if (isEncoder) R.string.feature_low_latency_vendor_supported_encoder
                    else R.string.feature_low_latency_vendor_supported_decoder
                context.getString(supportStringResId, vendorLowLatencyKey)
            } else {
                false.toString()
            }
        val lowLatencyResId =
            if (isEncoder) R.string.low_latency_encoder else R.string.low_latency_decoder
        updatedProperties.add(
            cached.lowLatencyInsertIndex,
            DetailsProperty(
                VENDOR_LOW_LATENCY_PROPERTY_ID,
                context.getString(lowLatencyResId),
                featureString,
            ),
        )
        indexOffset++
    }

    if (hasVendorParamsToInsert) {
        updatedProperties.add(
            cached.vendorParamsInsertIndex + indexOffset,
            DetailsProperty(
                VENDOR_PARAMETERS_PROPERTY_ID,
                context.getString(R.string.vendor_parameters),
                vendorParams.joinToString("\n") { param ->
                    getVendorParameterTypeString(context, param.second)?.let {
                        context.getString(R.string.vendor_parameter_with_type, param.first, it)
                    } ?: param.first
                },
            ),
        )
    }

    return CachedCodecDetails(updatedProperties, hasVendorDetails = true)
}

private fun getVendorParameterTypeString(context: Context, type: Int?): String? {
    val typeResId =
        when (type) {
            MediaFormat.TYPE_INTEGER -> R.string.vendor_parameter_type_integer
            MediaFormat.TYPE_LONG -> R.string.vendor_parameter_type_long
            MediaFormat.TYPE_FLOAT -> R.string.vendor_parameter_type_float
            MediaFormat.TYPE_STRING -> R.string.vendor_parameter_type_string
            MediaFormat.TYPE_BYTE_BUFFER -> R.string.vendor_parameter_type_byte_buffer
            else -> return null
        }
    return context.getString(typeResId)
}

private fun addDefaultFormatMetadata(
    context: Context,
    format: MediaFormat,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
        val encodingString =
            when (val encoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                ENCODING_PCM_8BIT -> context.getString(R.string.pcm_encoding_8bit)
                ENCODING_PCM_16BIT -> context.getString(R.string.pcm_encoding_16bit)
                ENCODING_PCM_FLOAT -> context.getString(R.string.pcm_encoding_float)
                ENCODING_PCM_24BIT_PACKED -> context.getString(R.string.pcm_encoding_24bit)
                ENCODING_PCM_32BIT -> context.getString(R.string.pcm_encoding_32bit)
                else -> encoding.toString()
            }
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.pcm_encoding),
                encodingString,
            )
        )
    }

    if (SDK_INT >= Build.VERSION_CODES.O && format.containsKey(MediaFormat.KEY_LATENCY)) {
        val latency = format.getInteger(MediaFormat.KEY_LATENCY)
        if (latency > 0) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.latency),
                    latency.toString(),
                )
            )
        }
    }

    if (format.containsKey(MediaFormat.KEY_MAX_WIDTH)) {
        val maxWidth = format.getInteger(MediaFormat.KEY_MAX_WIDTH)
        if (maxWidth > 0) {
            val maxResolutionLabel = context.getString(R.string.max_resolution)
            val maxResolutionProperty =
                propertyList.asMutableList().find { it.name == maxResolutionLabel }
            if (
                maxResolutionProperty == null ||
                    !maxResolutionProperty.value.startsWith("${maxWidth}x")
            ) {
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        context.getString(R.string.max_width),
                        maxWidth.toString(),
                    )
                )
            }
        }
    }

    if (format.containsKey(MediaFormat.KEY_MAX_HEIGHT)) {
        val maxHeight = format.getInteger(MediaFormat.KEY_MAX_HEIGHT)
        if (maxHeight > 0) {
            val maxResolutionLabel = context.getString(R.string.max_resolution)
            val maxResolutionProperty =
                propertyList.asMutableList().find { it.name == maxResolutionLabel }
            if (
                maxResolutionProperty == null ||
                    !maxResolutionProperty.value.endsWith("x$maxHeight")
            ) {
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        context.getString(R.string.max_height),
                        maxHeight.toString(),
                    )
                )
            }
        }
    }

    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
        val maxInputSize = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
        if (maxInputSize > 0) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.max_input_size),
                    maxInputSize.toString(),
                )
            )
        }
    }

    if (format.containsKey(MediaFormat.KEY_STRIDE)) {
        val stride = format.getInteger(MediaFormat.KEY_STRIDE)
        if (stride > 0) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.stride),
                    stride.toString(),
                )
            )
        }
    }

    if (format.containsKey(MediaFormat.KEY_SLICE_HEIGHT)) {
        val sliceHeight = format.getInteger(MediaFormat.KEY_SLICE_HEIGHT)
        if (sliceHeight > 0) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.slice_height),
                    sliceHeight.toString(),
                )
            )
        }
    }

    if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
        val frameRate =
            try {
                format.getInteger(MediaFormat.KEY_FRAME_RATE)
            } catch (_: Exception) {
                format.getFloat(MediaFormat.KEY_FRAME_RATE).toInt()
            }
        if (frameRate > 0) {
            val frameRateLabel = context.getString(R.string.frame_rate)
            val frameRateProperty = propertyList.asMutableList().find { it.name == frameRateLabel }
            if (
                frameRateProperty == null || !frameRateProperty.value.contains(frameRate.toString())
            ) {
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        frameRateLabel,
                        frameRate.toString(),
                    )
                )
            }
        }
    }

    if (format.containsKey(MediaFormat.KEY_COLOR_FORMAT)) {
        val colorFormat = format.getInteger(MediaFormat.KEY_COLOR_FORMAT)
        if (colorFormat > 0) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.color_format),
                    colorFormat.toString(),
                )
            )
        }
    }
}

@SuppressLint("SwitchIntDef")
@RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
private fun addSecurityModel(
    context: Context,
    codecInfo: MediaCodecInfo,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val securityModelString =
        when (val securityModel = codecInfo.securityModel) {
            MediaCodecInfo.SECURITY_MODEL_SANDBOXED ->
                context.getString(R.string.security_model_sandboxed)
            MediaCodecInfo.SECURITY_MODEL_MEMORY_SAFE ->
                context.getString(R.string.security_model_memory_safe)
            SECURITY_MODEL_TRUSTED_CONTENT_ONLY ->
                context.getString(R.string.security_model_trusted_content_only)
            else -> "${context.getString(R.string.unknown)} ($securityModel)"
        }
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.security_model),
            securityModelString,
        )
    )
}

private fun handleQualityRange(
    encoderCapabilities: MediaCodecInfo.EncoderCapabilities,
    defaultMediaFormat: MediaFormat,
    propertyList: MutableObjectList<DetailsProperty>,
    context: Context,
) {
    @Suppress("UNCHECKED_CAST")
    val qualityRange =
        if (SDK_INT >= Build.VERSION_CODES.P) {
            encoderCapabilities.qualityRange
        } else {
            // Before P quality range was actually available, but hidden as a private API.
            try {
                val qualityRangeMethod =
                    encoderCapabilities::class.java.getDeclaredMethod("getQualityRange")
                qualityRangeMethod.invoke(encoderCapabilities) as Range<Int>
            } catch (_: Exception) {
                null
            }
        }

    qualityRange?.let {
        val qualityRangeLower = qualityRange.lower
        val qualityRangeUpper = qualityRange.upper

        var defaultQuality = 0

        if (defaultMediaFormat.containsKey("quality")) {
            defaultQuality = defaultMediaFormat.getInteger("quality")
        }

        if (qualityRangeLower != qualityRangeUpper) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.quality_range),
                    "${context.rangeString(qualityRangeLower, qualityRangeUpper)} " +
                        "(${context.getString(R.string.range_default)}: $defaultQuality)",
                )
            )
        }
    }
}

private fun handleComplexityRange(
    encoderCapabilities: MediaCodecInfo.EncoderCapabilities,
    defaultMediaFormat: MediaFormat,
    context: Context,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val complexityLower = encoderCapabilities.complexityRange.lower
    val complexityUpper = encoderCapabilities.complexityRange.upper

    if (complexityLower != complexityUpper) {
        var defaultComplexity = 0

        if (defaultMediaFormat.containsKey(MediaFormat.KEY_COMPLEXITY)) {
            defaultComplexity = defaultMediaFormat.getInteger(MediaFormat.KEY_COMPLEXITY)
        }

        val complexityRangeString =
            "${context.rangeString(complexityLower, complexityUpper)} " +
                "(${context.getString(R.string.range_default)}: $defaultComplexity)"

        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.complexity_range),
                complexityRangeString,
            )
        )
    }
}

private fun getAudioCapabilities(
    context: Context,
    codecId: String,
    codecName: String,
    capabilities: MediaCodecInfo.CodecCapabilities,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val audioCapabilities = capabilities.audioCapabilities ?: return

    var minChannelCount = 1
    val maxChannelCount =
        adjustMaxInputChannelCount(
            codecId,
            codecName,
            audioCapabilities.maxInputChannelCount,
            capabilities,
        )

    val channelsString =
        if (
            SDK_INT >= Build.VERSION_CODES.S &&
                audioCapabilities.inputChannelCountRanges.isNotEmpty()
        ) {
            audioCapabilities.inputChannelCountRanges.joinToString(", ") { range ->
                if (range.lower == range.upper) {
                    range.lower.toString()
                } else {
                    context.rangeString(range.lower, range.upper)
                }
            }
        } else {
            if (SDK_INT >= Build.VERSION_CODES.S) {
                minChannelCount = audioCapabilities.minInputChannelCount
            }

            if (minChannelCount != maxChannelCount) {
                context.rangeString(minChannelCount, maxChannelCount)
            } else {
                maxChannelCount.toString()
            }
        }

    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.input_channels),
            channelsString,
        )
    )

    val bitrateRangeString =
        when {
            codecId == "audio/amr-wb-plus" -> // Source: http://www.voiceage.com/AMR-WBplus.html
            context.getString(
                    R.string.bitrate_range_mono_stereo,
                    context.bitrateRangeString(6_000, 36_000),
                    context.bitrateRangeString(7_000, 48_000),
                )

            // Source:
            // https://web.archive.org/web/20070901193343/http://www.microsoft.com/windows/windowsmedia/forpros/codecs/audio.aspx
            codecId.contains("wma") ->
                when {
                    codecId.endsWith("wma-voice") || codecName.contains("wmsVoice", true) ->
                        context.bitrateRangeString(4_000, 20_000)
                    codecName.endsWith("wma10Pro", true) ||
                        codecName.contains("WMAPRODecoder", true) ||
                        codecId.endsWith("wma-pro") ||
                        codecId.endsWith("wmapro") -> context.bitrateRangeString(24_000, 768_000)
                    codecName.endsWith("wmaLossLess", true) || codecId.endsWith("wma-lossless") ->
                        context.bitrateRangeString(470_000, 940_000)
                    else -> context.bitrateRangeString(64_000, 192_000)
                }

            else -> {
                val bitrateRange = audioCapabilities.bitrateRange
                if (bitrateRange.lower == bitrateRange.upper || bitrateRange.lower == 1) {
                    bitrateRange.upper.toBytesPerSecond(context)
                } else {
                    context.bitrateRangeString(bitrateRange.lower, bitrateRange.upper)
                }
            }
        }

    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.bitrate_range),
            bitrateRangeString,
        )
    )

    val sampleRates = audioCapabilities.supportedSampleRateRanges
    val sampleRatesString =
        when {
            // Source: https://github.com/macosforge/alac/blob/master/ReadMe.txt
            codecId.contains("alac") ->
                context.rangeString(
                    context.getString(R.string.unit_khz, "1"),
                    context.getString(R.string.unit_khz, "384"),
                )

            // Source: http://www.3gpp.org/ftp/Specs/html-info/26290.htm
            codecId == "audio/amr-wb-plus" -> {
                context.getString(R.string.unit_khz, "16.0, 24.0, 32.0, 48.0")
            }

            // Source:
            // https://web.archive.org/web/20070901193343/http://www.microsoft.com/windows/windowsmedia/forpros/codecs/audio.aspx
            codecId.contains("wma") ->
                when {
                    codecId.endsWith("wma-voice") || codecName.contains("wmsVoice", true) ->
                        context.getString(R.string.unit_khz, "8.0, 11.025, 12.0, 16.0, 22.05")
                    codecName.endsWith("wma10Pro", true) ||
                        codecName.contains("WMAPRODecoder", true) ||
                        codecId.endsWith("wma-pro") ||
                        codecId.endsWith("wmapro") ->
                        context.getString(
                            R.string.unit_khz,
                            "8.0, 11.025, 12.0, 16.0, 22.05, 24.0, 32.0, 44.1, 48.0, 88.2, 96.0",
                        )
                    codecName.endsWith("wmaLossLess", true) || codecId.endsWith("wma-lossless") ->
                        context.getString(
                            R.string.unit_khz,
                            "8.0, 11.025, 12.0, 16.0, 22.05, 24.0, 32.0, 44.1, 48.0, 88.2, 96.0",
                        )
                    else ->
                        context.getString(
                            R.string.unit_khz,
                            "8.0, 11.025, 12.0, 16.0, 22.05, 24.0, 32.0, 44.1, 48.0",
                        )
                }

            sampleRates.size > 1 -> {
                val rates = StringBuilder(sampleRates[0].upper.toKiloHertz().toString())

                for (rate in 1 until sampleRates.size) {
                    rates.append(", ").append(sampleRates[rate].upper.toKiloHertz())
                }

                context.getString(R.string.unit_khz, rates.toString())
            }

            else -> {
                var lower = sampleRates[0].lower
                var upper = sampleRates[0].upper

                // Some AC3 codecs, especially on older devices, provide maximum sample rate
                // bigger than it's actually allowed by the spec.
                if (codecId.endsWith("ac3")) {
                    lower = min(lower, AC3_MAX_SAMPLE_RATE)
                    upper = min(upper, AC3_MAX_SAMPLE_RATE)
                }
                if (lower == upper) {
                    context.getString(R.string.unit_khz, upper.toKiloHertz().toString())
                } else {
                    context.rangeString(
                        context.getString(R.string.unit_khz, lower.toKiloHertz().toString()),
                        context.getString(R.string.unit_khz, upper.toKiloHertz().toString()),
                    )
                }
            }
        }

    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.sample_rates),
            sampleRatesString,
        )
    )
}

/**
 * Tries to adjust max input channel count for non-platform codecs.
 *
 * AudioCapabilities incorrectly assumes that non-platform codecs support only one input channel.
 * This function provides a somewhat better, assumed guess.
 */
private fun adjustMaxInputChannelCount(
    codecId: String,
    codecName: String,
    maxChannelCount: Int,
    capabilities: MediaCodecInfo.CodecCapabilities,
): Int {
    if (maxChannelCount != DEFAULT_MAX_INPUT_CHANNEL_LIMIT) {
        if (maxChannelCount > 1) {
            // The maximum channel count looks like it's been set correctly.
            return maxChannelCount
        }

        if (codecId in platformSupportedTypes) {
            // Platform code should have set a default.
            return maxChannelCount
        }
    }

    if (CAN_USE_REFLECTION_FOR_MCAPABILITIESINFO) {
        /*
           mCapabilitiesInfo, a private MediaFormat instance hidden in MediaCodecInfo,
           can actually provide max input channel count (as well as other useful info).
           Android 9.0 put it on a dark greylist, though, so it can't be easily accessed anymore
           (although it is bypassed on a non-store mobile flavor). Newer versions are SOL here.
        */
        try {
            val capabilitiesInfo = capabilities::class.java.getDeclaredField("mCapabilitiesInfo")
            capabilitiesInfo.isAccessible = true
            val mediaFormat = capabilitiesInfo.get(capabilities) as MediaFormat

            if (mediaFormat.containsKey("max-channel-count")) {
                mediaFormat.getString("max-channel-count")?.toIntOrNull()?.let {
                    return it
                }
            }
        } catch (_: Exception) {}
    }

    if (codecId.endsWith("flac") || codecId.endsWith("alac")) {
        /* Some LG devices have ALAC and FLAC decoders with a non-standard mimetype,
           so the detection below won't work.
           I wouldn't be surprised if other OEMs do the same thing with their codecs.

           Sources for channel count:
           https://github.com/macosforge/alac/blob/c38887c5c5e64a4b31108733bd79ca9b2496d987/codec/ALACAudioTypes.h#L70
           https://xiph.org/flac/faq.html#general__channels
        */
        return 8
    }

    // Some WMA codecs provide their type in the mimetype, some in their name, some in both.
    // Why.
    // Source:
    // https://web.archive.org/web/20070901193343/http://www.microsoft.com/windows/windowsmedia/forpros/codecs/audio.aspx
    if (codecId.contains("wma")) {
        return when {
            codecId.endsWith("wma-voice") || codecName.contains("wmsVoice", true) -> 1
            codecName.endsWith("wma10Pro", true) ||
                codecName.contains("WMAPRODecoder", true) ||
                codecId.endsWith("wma-pro") ||
                codecId.endsWith("wmapro") -> 8
            codecName.endsWith("wmaLossLess", true) || codecId.endsWith("wma-lossless") -> 6
            else -> 2
        }
    }

    // The maximum channel count looks incorrect. Adjust it to an assumed default.
    return when (codecId) {
        "audio/ac3" -> 6
        "audio/ac4" -> 24
        // Source: http://www.voiceage.com/AMR-WBplus.html
        "audio/amr-wb-plus" -> 2
        "audio/dts" -> 8
        "audio/eac3" -> 16
        // source:
        // https://web.archive.org/web/20240616183622/https://mpeg.chiariglione.org/standards/mpeg-1/audio
        "audio/mpeg",
        "audio/mpeg-l1",
        "audio/mpeg-l2" -> 2
        // Default to the platform limit, which is 30.
        else -> DEFAULT_MAX_INPUT_CHANNEL_LIMIT
    }
}

private fun getVideoCapabilities(
    context: Context,
    codecId: String,
    codecName: String,
    capabilities: MediaCodecInfo.CodecCapabilities,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val videoCapabilities = capabilities.videoCapabilities ?: return

    val maxResolution = getMaxResolution(codecId, videoCapabilities)
    if (maxResolution.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.max_resolution),
                "${maxResolution[0]}x${maxResolution[1]}",
            )
        )
    }

    val widthAlignment = videoCapabilities.widthAlignment
    val heightAlignment = videoCapabilities.heightAlignment
    if (widthAlignment > 1) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.width_alignment),
                widthAlignment.toString(),
            )
        )
    }
    if (heightAlignment > 1) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.height_alignment),
                heightAlignment.toString(),
            )
        )
    }

    val bitrateRange = videoCapabilities.bitrateRange
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.max_bitrate),
            bitrateRange.upper.toBytesPerSecond(context),
        )
    )

    val framerates = getSupportedFrameRates(codecId, videoCapabilities)
    val framerateString =
        if (framerates.lower == framerates.upper) {
            "${framerates.upper} ${context.getString(R.string.frames_per_second)}"
        } else {
            "${context.rangeString(framerates.lower, framerates.upper)} ${context.getString(R.string.frames_per_second)}"
        }
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.frame_rate),
            framerateString,
        )
    )

    val frameRatePerResolutions =
        getFrameRatePerResolutions(context, codecId, videoCapabilities, maxResolution)
    if (frameRatePerResolutions.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.max_frame_rate_per_resolution),
                frameRatePerResolutions,
            )
        )
    }

    if (SDK_INT >= Build.VERSION_CODES.Q) {
        videoCapabilities.supportedPerformancePoints?.let {
            if (it.isNotEmpty()) {
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        context.getString(R.string.performance_points),
                        it.joinToString("\n"),
                    )
                )
            }
        }
    }

    addColorFormats(capabilities, codecName, context, propertyList)
}

private fun addColorFormats(
    capabilities: MediaCodecInfo.CodecCapabilities,
    codecName: String,
    context: Context,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val settings = context.settingsRepository.getSettingsSync()
    val colorFormats = capabilities.colorFormats
    val unknownString = context.getString(R.string.unknown)

    val vendorLookup: (Int) -> String? =
        when {
            codecName.contains("brcm", true) -> BroadcomColorFormat::from
            codecName.containsAny("qcom", "qti", "ittiam") -> QualcommColorFormat::from
            codecName.containsAny("OMX.SEC", "Exynos") -> SamsungColorFormat::from
            codecName.contains("OMX.MTK", true) -> MediaTekColorFormat::from
            codecName.contains("OMX.IMG", true) -> IMGColorFormat::from
            codecName.contains("Marvell", true) -> MarvellColorFormat::from
            codecName.contains("Nvidia", true) -> NvidiaColorFormat::from
            codecName.contains("OMX.ST", true) -> SonyColorFormat::from
            codecName.contains("Renesas", true) -> RenesasColorFormat::from
            codecName.containsAny("OMX.PSC", "OMX.SNI") -> PanasonicSNIColorFormat::from
            codecName.contains("OMX.sf", true) -> StarFiveColorFormat::from
            codecName.containsAny("OMX.TI", "INTEL", "OMX.rk", "OMX.sprd") -> OtherColorFormat::from
            else -> { _ ->
                null
            }
        }

    val colorFormatStrings =
        colorFormats
            .map { format ->
                // When in doubt, use a standard color formats from the SDK / OpenMAX IL
                // (at least MSVDX/Topaz codecs tend to use some of those from the second one)
                val colorFormatName =
                    vendorLookup(format) ?: StandardColorFormat.from(format) ?: unknownString

                getFormattedColorProfileString(settings, colorFormatName, format)
            }
            .toSortedSet()

    propertyList.add(
        DetailsProperty(
            id = propertyList.size.toLong(),
            name = context.getString(R.string.color_profiles),
            value = colorFormatStrings.joinToString("\n"),
        )
    )
}

private fun getFormattedColorProfileString(
    settings: Settings,
    colorFormat: String,
    colorFormatInt: Int,
): String {
    return when (settings.knownValuesColorProfiles.toInt()) {
        0 -> colorFormat
        1 -> "$colorFormat (${colorFormatInt.toHexHstring()})"
        else -> "$colorFormat ($colorFormatInt)"
    }
}

private fun getMaxResolution(
    codecId: String,
    videoCapabilities: MediaCodecInfo.VideoCapabilities,
): IntArray {
    val maxWidth = videoCapabilities.supportedWidths?.upper ?: return intArrayOf()
    val maxHeight = videoCapabilities.supportedHeights?.upper ?: return intArrayOf()
    val defaultResolution = intArrayOf(maxWidth, maxHeight)

    // Some devices (e.g. Samsung, Huawei, and Pixel 6) under-report their encoding
    // capabilities. The supported height reported for H265@3840x2160 is 2144,
    // and H264@1920x1080 is 1072.
    // Cross-reference with CamcorderProfile to ensure a resolution is supported.
    // Several other devices also indicate a wrong resolution (174x174) for MPEG-4 SP.
    // On Huawei Mate 9, HEVC reports only H265@3840x2112 instead of full 4K.
    if (maxHeight == 1072 && CamcorderProfile.hasProfile(CamcorderProfile.QUALITY_1080P)) {
        defaultResolution[0] = 1920
        defaultResolution[1] = 1080
    } else if (
        (maxHeight == 2144 || (maxHeight == 2112 && Build.MODEL == "mha-l29")) &&
            CamcorderProfile.hasProfile(CamcorderProfile.QUALITY_2160P)
    ) {
        defaultResolution[0] = 3840
        defaultResolution[1] = 2160
    } else if (needsMaxResolutionFixForMPEG4(codecId)) {
        defaultResolution[0] = 1280
        defaultResolution[1] = 720
    }

    return if (!areCapabilitiesUnknown(videoCapabilities)) {
        defaultResolution
    } else
        when {
            codecId.endsWith("divx311") || codecId.endsWith("divx4") -> DIVX4_MAX_RESOLUTION
            codecId.endsWith("divx") -> DIVX6_MAX_RESOLUTION
            else -> {
                defaultResolution
            }
        }
}

private fun getSupportedFrameRates(
    codecId: String,
    videoCapabilities: MediaCodecInfo.VideoCapabilities,
): Range<Int> {
    val defaultFrameRates = videoCapabilities.supportedFrameRates

    return if (!areCapabilitiesUnknown(videoCapabilities)) {
        defaultFrameRates
    } else
        when {
            codecId.endsWith("divx311") || codecId.endsWith("divx4") ->
                Range(0, DIVX4_480P_MAX_FRAME_RATE)
            codecId.endsWith("divx") -> Range(0, DIVX6_720P_MAX_FRAME_RATE)
            else -> videoCapabilities.supportedFrameRates
        }
}

private fun getSupportedFrameRatesFor(
    codecId: String,
    videoCapabilities: MediaCodecInfo.VideoCapabilities,
    width: Int,
    height: Int,
): Range<Double> {
    return if (!areCapabilitiesUnknown(videoCapabilities)) {
        videoCapabilities.getSupportedFrameRatesFor(width, height)
    } else
        when {
            codecId.endsWith("divx311") || codecId.endsWith("divx4") -> {
                val upper =
                    (if (height < 576) DIVX4_480P_MAX_FRAME_RATE else DIVX4_576P_MAX_FRAME_RATE)
                        .toDouble()
                Range(0.0, upper)
            }
            codecId.endsWith("divx") -> {
                val upper =
                    (if (height < 1080) DIVX6_720P_MAX_FRAME_RATE else DIVX6_1080P_MAX_FRAME_RATE)
                        .toDouble()
                Range(0.0, upper)
            }
            else -> Range(0.0, getSupportedFrameRates(codecId, videoCapabilities).upper.toDouble())
        }
}

private fun getFrameRatePerResolutions(
    context: Context,
    codecId: String,
    videoCapabilities: MediaCodecInfo.VideoCapabilities,
    maxResolution: IntArray,
): String {
    val capabilities = StringBuilder()
    var maxFrameRate: Double
    val fpsString = context.getString(R.string.frames_per_second)
    val settings = context.settingsRepository.getSettingsSync()
    val option = settings.knownResolutions.toInt()
    if (maxResolution.isEmpty()) return ""

    framerateResolutions.forEachIndexed { index, resolution ->
        if (resolution[0] > maxResolution[0]) {
            return@forEachIndexed
        }

        try {
            if (isSizeSupported(videoCapabilities, resolution[0], resolution[1])) {
                maxFrameRate =
                    getSupportedFrameRatesFor(
                            codecId,
                            videoCapabilities,
                            resolution[0],
                            resolution[1],
                        )
                        .upper

                var achievableString = ""
                try {
                    val achievableRates =
                        videoCapabilities.getAchievableFrameRatesFor(resolution[0], resolution[1])
                    achievableRates?.let {
                        val achievableMax = it.upper
                        achievableString =
                            " " +
                                context.getString(
                                    R.string.achievable_frame_rate_format,
                                    "${"%.1f".format(Locale.US, achievableMax)} $fpsString",
                                )
                    }
                } catch (_: Throwable) {}

                val resolutionPrefix =
                    if (option == 0) {
                        val [resolutionClass, variantFormatRes] = framerateClasses[index]
                        if (variantFormatRes != 0) {
                            context.getString(variantFormatRes, resolutionClass)
                        } else {
                            resolutionClass
                        }
                    } else {
                        "${resolution[0]}x${resolution[1]}"
                    }

                capabilities.append(
                    "$resolutionPrefix: ${"%.1f".format(Locale.US, maxFrameRate)} $fpsString$achievableString\n"
                )
            }
        } catch (_: Throwable) {}
    }

    return capabilities.toString().dropLast(1) // Remove the last \n
}

// Values are passed as strings to keep Latin digits regardless of the locale.
private fun Context.rangeString(lower: Any, upper: Any) =
    getString(R.string.range_format, lower.toString(), upper.toString())

private fun Context.bitrateRangeString(lower: Int, upper: Int) =
    rangeString(lower.toBytesPerSecond(this), upper.toBytesPerSecond(this))

private fun isSizeSupported(
    videoCapabilities: MediaCodecInfo.VideoCapabilities,
    width: Int,
    height: Int,
): Boolean {
    if (videoCapabilities.isSizeSupported(width, height)) return true

    if (width == 1920 && height == 1080) {
        return CamcorderProfile.hasProfile(CamcorderProfile.QUALITY_1080P)
    }
    if (width == 3840 && height == 2160) {
        return CamcorderProfile.hasProfile(CamcorderProfile.QUALITY_2160P)
    }

    return false
}

@SuppressLint("NewApi")
private fun getProfileLevels(
    context: Context,
    codecId: String,
    codecName: String,
    capabilities: MediaCodecInfo.CodecCapabilities,
): String? {
    val profileLevels = capabilities.profileLevels
    if (profileLevels.isEmpty()) {
        return null
    }

    val settings = context.settingsRepository.getSettingsSync()
    val option = settings.knownValuesProfileLevels.toInt()
    val unknownString = context.getString(R.string.unknown)
    val profileList = mutableObjectListOf<String>()

    val sortedProfiles = profileLevels.sortedBy { it.profile }
    val uniqueProfiles = mutableIntSetOf()

    // Process unique profiles in reverse to keep the highest level for each profile
    for (i in sortedProfiles.lastIndex downTo 0) {
        val it = sortedProfiles[i]
        if (!uniqueProfiles.add(it.profile)) continue

        var profile: String?
        var level: String? = ""

        when {
            codecId.contains("mp4a-latm") -> {
                profile = AACProfiles.from(it.profile)
            }
            codecId.contains("ac4") -> {
                profile = AC4Profiles.from(it.profile)
                level = AC4Levels.from(it.level)
            }
            codecId.contains("apv") -> {
                profile = APVProfiles.from(it.profile)
                level = APVLevels.from(it.level)
            }
            codecId.contains("av01") -> {
                profile = AV1Profiles.from(it.profile)
                level = AV1Levels.from(it.level)
            }
            codecId.contains("avc") || codecId.contains("svc") -> {
                profile = AVCProfiles.from(it.profile)
                if (profile == null) {
                    if (codecName.contains("qcom", true) || codecName.contains("qti", true)) {
                        profile = AVCQualcommProfiles.from(it.profile)
                    } else if (
                        codecName.contains("OMX.SEC", true) || codecName.contains("Exynos", true)
                    ) {
                        profile = AVCSamsungProfiles.from(it.profile)
                    }
                }
                level = AVCLevels.from(it.level)
            }
            codecId.contains("avs") -> {
                profile = AVSProfiles.from(it.profile)
                level = AVSLevels.from(it.level)
            }
            codecId.contains("dolby-vision") -> {
                profile = DolbyVisionProfiles.from(it.profile)
                level = DolbyVisionLevels.from(it.level)
            }
            codecId.contains("vnd.dts.hd") -> {
                profile = DTSHDProfiles.from(it.profile)
            }
            codecId.contains("vnd.dts.uhd") -> {
                profile = DTSUHDProfiles.from(it.profile)
            }
            (codecId.contains("3gpp") && !codecName.contains("mpeg4", true)) ||
                codecId.contains("sorenson") ||
                codecId.contains("flv") -> {
                profile = H263Profiles.from(it.profile)
                level = H263Levels.from(it.level)
            }
            codecId.contains("hevc") || codecId.contains("heic") || codecId.contains("heif") -> {
                if (needsHevc10BitProfileExcluded(codecId, it.profile)) {
                    continue
                }
                profile = HEVCProfiles.from(it.profile)
                level = HEVCLevels.from(it.level)
            }
            codecId.contains("iamf") -> {
                profile = IAMFProfiles.from(it.profile)
            }
            codecId.endsWith("mpeg") || codecId.contains("mpeg2") -> {
                var extension = " "

                if (codecName.contains("Renesas", true)) {
                    extension = "OMF_MC"
                }

                profile = MPEG2Profiles.from(it.profile, extension)
                level = MPEG2Levels.from(it.level, extension)
            }
            codecId.contains("mp4v-es") ||
                codecId.contains("divx") ||
                codecId.contains("xvid") ||
                codecId.endsWith("mp4") ||
                (codecId.contains("3gpp") && codecName.contains("mpeg4", true)) -> {
                var extension = " "

                if (codecName.contains("qcom", true) || codecName.contains("qti", true)) {
                    extension = "QOMX"
                } else if (
                    codecName.contains("OMX.SEC", true) || codecName.contains("Exynos", true)
                ) {
                    extension = "OMX_SEC"
                } else if (codecName.contains("Renesas", true)) {
                    extension = "OMF_MC"
                }

                profile = MPEG4Profiles.from(it.profile)
                level = MPEG4Levels.from(it.level, extension)
            }
            codecId.contains("mvc") -> {
                profile = MVCProfiles.from(it.profile)
                level = MVCLevels.from(it.level)
            }
            codecId.contains("vc1") || codecId.contains("asf") || codecId.endsWith("wmv9") -> {
                val extension: String? =
                    if (codecName.contains("Renesas", true)) {
                        "OMF_MC"
                    } else {
                        null
                    }
                profile = VC1Profiles.from(it.profile, extension)
                level = VC1Levels.from(it.level, extension)
            }
            codecId.contains("vp6") -> {
                profile = VP6Profiles.from(it.profile)
                level = null
            }
            codecId.contains("vp8") -> {
                profile = VP8Profiles.from(it.profile)
                level = VP8Levels.from(it.level)
            }
            codecId.contains("vp9") -> {
                profile = VP9Profiles.from(it.profile)
                level = VP9Levels.from(it.level)
            }
            codecId.contains("vvc") -> {
                profile = VVCProfiles.from(it.profile)
                level = VVCLevels.from(it.level)
            }
            codecId.contains("wma") -> {
                profile = WMAProfiles.from(it.profile)
            }
            codecId.contains("wmv") -> {
                profile = WMVProfiles.from(it.profile)
                level = WMVLevels.from(it.level)
            }
            else -> {
                profile = null
                level = null
            }
        }

        profileList.add(
            getFormattedProfileLevelString(
                option,
                unknownString,
                profile,
                it.profile,
                level,
                it.level,
            )
        )
    }

    return if (!profileList.isEmpty()) {
        val mutableProfileList = profileList.asMutableList()
        mutableProfileList.reverse()
        mutableProfileList.joinToString("\n")
    } else {
        null
    }
}

private fun getFormattedProfileLevelString(
    option: Int,
    unknownString: String,
    profile: String?,
    profileInt: Int,
    level: String?,
    levelInt: Int,
): String {
    val profileString =
        when (option) {
            0 -> profile ?: unknownString
            1 -> "${profile ?: unknownString} (${profileInt.toHexHstring()})"
            else -> "${profile ?: unknownString} ($profileInt)"
        }

    val levelNameString = level?.ifEmpty { "" } ?: unknownString

    return if (levelNameString.isNotEmpty()) {
        val levelString =
            when (option) {
                0 -> levelNameString
                1 -> "$levelNameString (${levelInt.toHexHstring()})"
                else -> "$levelNameString ($levelInt)"
            }

        "$profileString: $levelString"
    } else {
        profileString
    }
}

private fun MutableObjectList<DetailsProperty>.addFeature(
    context: Context,
    capabilities: MediaCodecInfo.CodecCapabilities,
    capability: String,
    @StringRes featureResId: Int,
) {
    val featureSupported = capabilities.isFeatureSupported(capability)
    val featureValue =
        if (featureSupported) {
            context.getString(
                R.string.feature_support_format,
                true.toString(),
                capabilities.isFeatureRequired(capability).toString(),
            )
        } else {
            false.toString()
        }
    add(DetailsProperty(size.toLong(), context.getString(featureResId), featureValue))
}

private fun isVendor(codecInfo: MediaCodecInfo): Boolean {
    val codecName = codecInfo.name.lowercase(Locale.ENGLISH)
    return (!codecName.startsWith("omx.google.") &&
        !codecName.startsWith("c2.android.") &&
        !codecName.startsWith("c2.google.") &&
        !codecName.startsWith("c2.vda.arc") &&
        !codecName.startsWith("arc."))
}

private fun isSoftwareOnly(codecInfo: MediaCodecInfo, isAudio: Boolean): Boolean {
    if (SDK_INT >= Build.VERSION_CODES.Q) {
        return codecInfo.isSoftwareOnly
    }

    // Hardware audio decoders aren't really a thing, particularly on older devices.
    if (isAudio) {
        return true
    }

    val codecName = codecInfo.name.lowercase(Locale.ENGLISH)

    // Broadcom codecs which specifically mention HW acceleration in their names
    if (codecName.contains("omx.brcm.video", true) && codecName.contains("hw", true)) {
        return false
    }

    // Marvell codecs which specifically mention HW acceleration in their names
    if (codecName.startsWith("omx.marvell.video.hw", true)) {
        return false
    }

    // Intel codecs which are known to be HW-only
    if (codecName.startsWith("omx.intel.hw_vd", true)) {
        return false
    }
    if (codecName.contains("omx.intel.videodecoder", true)) {
        return false
    }

    // Qualcomm codecs which specifically mention HW acceleration in their names
    if (codecName.startsWith("omx.qcom") && codecName.endsWith("hw")) {
        return false
    }

    // ARC/ARC++ (App Runtime for Chrome) codecs are always HW-only.
    if (codecName.startsWith("c2.vda.arc") || codecName.startsWith("arc.")) {
        return false
    }

    return codecName.startsWith("omx.google.") ||
        codecName.contains("ffmpeg") // either OMX.ffmpeg or OMX.k3.ffmpeg
        || (codecName.startsWith("omx.sec.") && codecName.contains(".sw.")) ||
        codecName == "omx.qcom.video.decoder.hevcswvdec" ||
        codecName.startsWith("c2.android.") ||
        codecName.startsWith("c2.google.") ||
        codecName.startsWith("omx.sprd.soft.") ||
        codecName.startsWith("omx.avcodec.") ||
        codecName.startsWith("omx.pv") ||
        codecName.endsWith("sw", true) ||
        codecName.endsWith("sw.dec", true) ||
        codecName.contains("sw_vd", true) ||
        (!codecName.startsWith("omx.") && !codecName.startsWith("c2."))
}

private fun isHardwareAccelerated(codecInfo: MediaCodecInfo, isAudio: Boolean): Boolean {
    return if (SDK_INT >= Build.VERSION_CODES.Q) {
        codecInfo.isHardwareAccelerated
    } else {
        !isSoftwareOnly(codecInfo, isAudio)
    }
}

private fun areCapabilitiesUnknown(videoCapabilities: MediaCodecInfo.VideoCapabilities): Boolean {
    return videoCapabilities.supportedFrameRates.upper == DEFAULT_MAX_FRAME_RATE &&
        videoCapabilities.supportedWidths.upper == DEFAULT_MAX_SIZE &&
        videoCapabilities.supportedHeights.upper == DEFAULT_MAX_SIZE
}

private fun needsHevc10BitProfileExcluded(codecId: String, profile: Int): Boolean {
    // See https://github.com/google/ExoPlayer/issues/3537 for more info.
    return "video/hevc" == codecId &&
        HEVCProfiles.HEVCProfileMain10.value == profile &&
        ("sailfish" == Build.DEVICE || "marlin" == Build.DEVICE)
}

private fun needsMaxResolutionFixForMPEG4(codecId: String) =
    "video/mp4v-es" == codecId && Build.MODEL in incorrectMpeg4ResolutionModelList

private fun saveToLogcat(
    context: Context,
    codecId: String,
    codecName: String,
    detailsList: ObjectList<DetailsProperty>,
) {
    val settings = context.settingsRepository.getSettingsSync()
    val saveDetailsToLogcat = settings.saveDetailsToLogcat
    if (saveDetailsToLogcat) {
        Log.i("CodecUtils", "Codec MIME type: $codecId, codec name: $codecName")
        Log.i("CodecUtils", detailsList.joinToString("\n"))
    }
}
