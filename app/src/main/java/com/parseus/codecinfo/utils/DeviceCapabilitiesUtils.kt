package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat.*
import android.media.AudioManager
import android.os.Build
import android.view.Display
import androidx.collection.MutableObjectList
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.mutableScatterMapOf
import androidx.core.content.ContextCompat
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import java.util.Locale

fun getDeviceInfoCapabilities(context: Context): ObjectList<DetailsProperty> =
    trace("getDeviceInfoCapabilities") {
        val propertyList = mutableObjectListOf<DetailsProperty>()
        val display = ContextCompat.getDisplayOrDefault(context)
        val audioManager = context.getSystemService(AudioManager::class.java)

        addGeneralInfo(context, propertyList)
        addMediaPerformanceClass(context, propertyList)
        addTvSpecificInfo(context, propertyList)
        addMediaQualityInfo(context, propertyList)
        addDisplayModesInfo(context, display, propertyList)
        addDisplayHdrCapabilities(context, display, propertyList)
        addWideColorGamutInfo(context, display, propertyList)
        addFixedVolumeInfo(context, audioManager, propertyList)
        addSpatializerInfo(context, audioManager, propertyList)
        addDirectPlaybackInfo(context, propertyList)

        propertyList
    }

private fun addGeneralInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.general_info),
            "${Build.MANUFACTURER} ${Build.MODEL}\n${Build.FINGERPRINT}",
        )
    )
}

private fun addMediaPerformanceClass(
    context: Context,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val mpc = getDevicePerformance(context).mediaPerformanceClass
    if (mpc > 0) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.media_performance_class),
                mpc.toString(),
            )
        )
    }
}

private fun addSpatializerInfo(
    context: Context,
    audioManager: AudioManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
        val spatializer = audioManager.spatializer

        val isEnabled = spatializer.isEnabled
        val isAvailable = spatializer.isAvailable

        val spatializerValue = buildString {
            append(
                "${context.getString(R.string.spatializer_available)}: ${context.getBooleanString(isAvailable)}, "
            )
            append(
                "${context.getString(R.string.spatializer_enabled)}: ${context.getBooleanString(isEnabled)}"
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                append('\n')
                append(
                    "${context.getString(R.string.spatializer_head_tracker_available)}: ${context.getBooleanString(spatializer.isHeadTrackerAvailable)}"
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                val channelMasks = spatializer.spatializedChannelMasks
                if (channelMasks.isNotEmpty()) {
                    append('\n')
                    append("${context.getString(R.string.spatializer_channel_masks)}:")
                    append('\n')
                    append(
                        channelMasks.joinToString("\n") {
                            getReadableOutputChannelMask(context, it)
                        }
                    )
                }
            }
        }

        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.spatializer_info),
                spatializerValue,
            )
        )
    }
}

@Suppress("DEPRECATION")
private fun getReadableOutputChannelMask(context: Context, channelMask: Int) =
    when (channelMask) {
        CHANNEL_OUT_13POINT0 -> "13.0"
        CHANNEL_OUT_5POINT1 -> "5.1"
        CHANNEL_OUT_5POINT1POINT2 -> "5.1.2"
        CHANNEL_OUT_5POINT1POINT4 -> "5.1.4"
        CHANNEL_OUT_6POINT1 -> "6.1"
        CHANNEL_OUT_7POINT1,
        CHANNEL_OUT_7POINT1_SURROUND -> "7.1"
        CHANNEL_OUT_7POINT1POINT2 -> "7.1.2"
        CHANNEL_OUT_7POINT1POINT4 -> "7.1.4"
        CHANNEL_OUT_9POINT1POINT4 -> "9.1.4"
        CHANNEL_OUT_9POINT1POINT6 -> "9.1.6"
        CHANNEL_OUT_BACK_CENTER -> context.getString(R.string.channel_out_back_center)
        CHANNEL_OUT_BACK_LEFT -> context.getString(R.string.channel_out_back_left)
        CHANNEL_OUT_BACK_RIGHT -> context.getString(R.string.channel_out_back_right)
        CHANNEL_OUT_BOTTOM_FRONT_CENTER ->
            context.getString(R.string.channel_out_bottom_front_center)
        CHANNEL_OUT_BOTTOM_FRONT_LEFT -> context.getString(R.string.channel_out_bottom_front_left)
        CHANNEL_OUT_BOTTOM_FRONT_RIGHT -> context.getString(R.string.channel_out_bottom_front_right)
        CHANNEL_OUT_DEFAULT -> context.getString(R.string.channel_out_default)
        CHANNEL_OUT_FRONT_CENTER -> context.getString(R.string.channel_out_front_center)
        CHANNEL_OUT_FRONT_LEFT -> context.getString(R.string.channel_out_front_left)
        CHANNEL_OUT_FRONT_LEFT_OF_CENTER ->
            context.getString(R.string.channel_out_front_left_of_center)
        CHANNEL_OUT_FRONT_RIGHT -> context.getString(R.string.channel_out_front_right)
        CHANNEL_OUT_FRONT_RIGHT_OF_CENTER ->
            context.getString(R.string.channel_out_front_right_of_center)
        CHANNEL_OUT_FRONT_WIDE_LEFT -> context.getString(R.string.channel_out_front_wide_left)
        CHANNEL_OUT_FRONT_WIDE_RIGHT -> context.getString(R.string.channel_out_front_wide_right)
        CHANNEL_OUT_LOW_FREQUENCY -> context.getString(R.string.channel_out_low_frequency)
        CHANNEL_OUT_LOW_FREQUENCY_2 -> context.getString(R.string.channel_out_low_frequency_2)
        CHANNEL_OUT_QUAD -> context.getString(R.string.channel_out_quad)
        CHANNEL_OUT_SIDE_LEFT -> context.getString(R.string.channel_out_side_left)
        CHANNEL_OUT_SIDE_RIGHT -> context.getString(R.string.channel_out_side_right)
        CHANNEL_OUT_STEREO -> context.getString(R.string.channel_out_stereo)
        CHANNEL_OUT_SURROUND -> context.getString(R.string.channel_out_surround)
        CHANNEL_OUT_TOP_BACK_CENTER -> context.getString(R.string.channel_out_top_back_center)
        CHANNEL_OUT_TOP_BACK_LEFT -> context.getString(R.string.channel_out_top_back_left)
        CHANNEL_OUT_TOP_BACK_RIGHT -> context.getString(R.string.channel_out_top_back_right)
        CHANNEL_OUT_TOP_CENTER -> context.getString(R.string.channel_out_top_center)
        CHANNEL_OUT_TOP_FRONT_CENTER -> context.getString(R.string.channel_out_top_front_center)
        CHANNEL_OUT_TOP_FRONT_LEFT -> context.getString(R.string.channel_out_top_front_left)
        CHANNEL_OUT_TOP_FRONT_RIGHT -> context.getString(R.string.channel_out_top_front_right)
        CHANNEL_OUT_TOP_SIDE_LEFT -> context.getString(R.string.channel_out_top_side_left)
        CHANNEL_OUT_TOP_SIDE_RIGHT -> context.getString(R.string.channel_out_top_side_right)
        else -> "${context.getString(R.string.unknown)} ($channelMask)"
    }

private fun addDirectPlaybackInfo(
    context: Context,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Check support for common high-end formats
        val formatsToCheck =
            mutableScatterMapOf<String, Int>().apply {
                put("AC3", ENCODING_AC3)
                put("E-AC3", ENCODING_E_AC3)
                put("DTS", ENCODING_DTS)
                put("DTS-HD", ENCODING_DTS_HD)
                put("TrueHD", ENCODING_DOLBY_TRUEHD)
            }

        val supportedFormats = mutableListOf<String>()
        formatsToCheck.forEach { name: String, encoding: Int ->
            val format =
                Builder()
                    .setEncoding(encoding)
                    .setSampleRate(48000)
                    .setChannelMask(CHANNEL_OUT_5POINT1)
                    .build()
            val attributes =
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            if (
                AudioManager.getDirectPlaybackSupport(format, attributes) !=
                    AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED
            ) {
                supportedFormats.add(name)
            }
        }

        if (supportedFormats.isNotEmpty()) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.direct_playback_info),
                    supportedFormats.joinToString(", "),
                )
            )
        }
    }
}

private fun addFixedVolumeInfo(
    context: Context,
    audioManager: AudioManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.volume_fixed),
            context.getBooleanString(audioManager.isVolumeFixed),
        )
    )
}

private fun addDisplayModesInfo(
    context: Context,
    display: Display,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val modes = display.supportedModes
    if (modes.isNotEmpty()) {
        val separator = context.decimalSeparator
        val modesString =
            modes.joinToString("\n") { mode ->
                val refreshRate =
                    "%.2f".format(Locale.ROOT, mode.refreshRate).replace(".", separator)
                "${mode.physicalWidth}x${mode.physicalHeight} @ $refreshRate Hz"
            }
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.display_modes),
                modesString,
            )
        )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            if (display.isMinimalPostProcessingSupported) {
                propertyList.add(
                    DetailsProperty(
                        propertyList.size.toLong(),
                        context.getString(R.string.minimal_post_processing),
                        context.getBooleanString(true),
                    )
                )
            }
        } catch (_: Exception) {}
    }
}

private fun addTvSpecificInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (context.isTv()) {
        @Suppress("DEPRECATION")
        val tvInfo = buildString {
            val features =
                mapOf(
                    PackageManager.FEATURE_LEANBACK to "Leanback",
                    PackageManager.FEATURE_TELEVISION to
                        context.getString(R.string.tv_feature_television),
                    PackageManager.FEATURE_LIVE_TV to
                        context.getString(R.string.tv_feature_live_tv),
                    "android.hardware.hdmi.cec" to "HDMI-CEC",
                )
            val supportedFeatures =
                features
                    .filter { (feature, _) ->
                        context.packageManager.hasSystemFeature(feature)
                    }
                    .values
            if (supportedFeatures.isNotEmpty()) {
                append(supportedFeatures.joinToString(", "))
            }
        }
        if (tvInfo.isNotEmpty()) {
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.tv_features),
                    tvInfo,
                )
            )
        }
    }
}

private fun addDisplayHdrCapabilities(
    context: Context,
    display: Display,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    display.hdrCapabilities?.let { capabilities ->
        @Suppress("DEPRECATION")
        val hdrTypes =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                display.mode.supportedHdrTypes
            } else {
                capabilities.supportedHdrTypes
            }
        if (hdrTypes.isNotEmpty()) {
            val hdrStrings = hdrTypes.map { type ->
                when (type) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                    Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                    Display.HdrCapabilities.HDR_TYPE_HLG_PLUS -> "HLG+"
                    else -> "${context.getString(R.string.unknown)} ($type)"
                }
            }
            propertyList.add(
                DetailsProperty(
                    propertyList.size.toLong(),
                    context.getString(R.string.display_hdr_capabilities),
                    hdrStrings.joinToString(", "),
                )
            )
        }
    }
}

@SuppressLint("ObsoleteSdkInt") // Shared with minSdk 24 mobile/tv flavors.
private fun addWideColorGamutInfo(
    context: Context,
    display: Display,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val isWideColorGamut = display.isWideColorGamut
        var wcgValue = context.getBooleanString(isWideColorGamut)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isWideColorGamut) {
            display.preferredWideGamutColorSpace?.let { colorSpace ->
                wcgValue +=
                    " (${context.getString(R.string.preferred_wide_color_gamut)}: ${colorSpace.name})"
            }
        }

        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.wide_color_gamut),
                wcgValue,
            )
        )
    }
}
