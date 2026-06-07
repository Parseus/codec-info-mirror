package com.parseus.codecinfo.utils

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

fun getDeviceInfoCapabilities(context: Context): ObjectList<DetailsProperty> = trace("getDeviceInfoCapabilities") {
    val propertyList = mutableObjectListOf<DetailsProperty>()

    addGeneralInfo(context, propertyList)
    addMediaPerformanceClass(context, propertyList)
    addTvSpecificInfo(context, propertyList)
    addDisplayModesInfo(context, propertyList)
    addDisplayHdrCapabilities(context, propertyList)
    addWideColorGamutInfo(context, propertyList)
    addFixedVolumeInfo(context, propertyList)
    addSpatializerInfo(context, propertyList)
    addDirectPlaybackInfo(context, propertyList)

    propertyList
}

private fun addGeneralInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    propertyList.add(
        DetailsProperty(
            propertyList.size.toLong(),
            context.getString(R.string.general_info), "${Build.MANUFACTURER} ${Build.MODEL}\n${Build.FINGERPRINT}"
        )
    )
}

private fun addMediaPerformanceClass(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    val mpc = getDevicePerformance(context).mediaPerformanceClass
    if (mpc > 0) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.media_performance_class), mpc.toString()
            )
        )
    }
}

private fun addSpatializerInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (Build.VERSION.SDK_INT >= 32) {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val spatializer = audioManager.spatializer

        val isEnabled = spatializer.isEnabled
        val isAvailable = spatializer.isAvailable

        val spatializerValue = buildString {
            append("${context.getString(R.string.spatializer_available)}: $isAvailable, ")
            append("${context.getString(R.string.spatializer_enabled)}: $isEnabled")
            if (Build.VERSION.SDK_INT >= 33) {
                append('\n')
                append("${context.getString(R.string.spatializer_head_tracker_available)}: ${spatializer.isHeadTrackerAvailable}")
            }
            if (Build.VERSION.SDK_INT >= 36) {
                val channelMasks = spatializer.spatializedChannelMasks
                if (channelMasks.isNotEmpty()) {
                    append('\n')
                    append("${context.getString(R.string.spatializer_channel_masks)}:")
                    append('\n')
                    append(spatializer.spatializedChannelMasks.joinToString("\n") {
                        getReadableOutputChannelMask(context, it)
                    })
                }
            }
        }

        propertyList.add(DetailsProperty(propertyList.size.toLong(),
            context.getString(R.string.spatializer_info), spatializerValue))
    }
}

@Suppress("DEPRECATION")
private fun getReadableOutputChannelMask(context: Context, channelMask: Int) = when (channelMask) {
    CHANNEL_OUT_13POINT0 -> "13.0"
    CHANNEL_OUT_5POINT1 -> "5.1"
    CHANNEL_OUT_5POINT1POINT2 -> "5.1.2"
    CHANNEL_OUT_5POINT1POINT4 -> "5.1.4"
    CHANNEL_OUT_6POINT1 -> "6.1"
    CHANNEL_OUT_7POINT1, CHANNEL_OUT_7POINT1_SURROUND -> "7.1"
    CHANNEL_OUT_7POINT1POINT2 -> "7.1.2"
    CHANNEL_OUT_7POINT1POINT4 -> "7.1.4"
    CHANNEL_OUT_9POINT1POINT4 -> "9.1.4"
    CHANNEL_OUT_9POINT1POINT6 -> "9.1.6"
    CHANNEL_OUT_BACK_CENTER -> "Back center"
    CHANNEL_OUT_BACK_LEFT -> "Back left"
    CHANNEL_OUT_BACK_RIGHT -> "Back right"
    CHANNEL_OUT_BOTTOM_FRONT_CENTER -> "Bottom front center"
    CHANNEL_OUT_BOTTOM_FRONT_LEFT -> "Bottom front left"
    CHANNEL_OUT_BOTTOM_FRONT_RIGHT -> "Bottom front right"
    CHANNEL_OUT_DEFAULT -> "Default"
    CHANNEL_OUT_FRONT_CENTER -> "Front center"
    CHANNEL_OUT_FRONT_LEFT -> "Front left / Mono"
    CHANNEL_OUT_FRONT_LEFT_OF_CENTER -> "Front left of center"
    CHANNEL_OUT_FRONT_RIGHT -> "Front right"
    CHANNEL_OUT_FRONT_RIGHT_OF_CENTER -> "Front right of center"
    CHANNEL_OUT_FRONT_WIDE_LEFT -> "Front wide left"
    CHANNEL_OUT_FRONT_WIDE_RIGHT -> "Front wide right"
    CHANNEL_OUT_LOW_FREQUENCY -> "Low frequency effect"
    CHANNEL_OUT_LOW_FREQUENCY_2 -> "Second low frequency effect"
    CHANNEL_OUT_QUAD -> "Quad"
    CHANNEL_OUT_SIDE_LEFT -> "Side left"
    CHANNEL_OUT_SIDE_RIGHT -> "Side right"
    CHANNEL_OUT_STEREO -> "Stereo"
    CHANNEL_OUT_SURROUND -> "Surround"
    CHANNEL_OUT_TOP_BACK_CENTER -> "Top back center"
    CHANNEL_OUT_TOP_BACK_LEFT -> "Top back left"
    CHANNEL_OUT_TOP_BACK_RIGHT -> "Top back right"
    CHANNEL_OUT_TOP_CENTER -> "Top center"
    CHANNEL_OUT_TOP_FRONT_CENTER -> "Top front center"
    CHANNEL_OUT_TOP_FRONT_LEFT -> "Top front left"
    CHANNEL_OUT_TOP_FRONT_RIGHT -> "Top front right"
    CHANNEL_OUT_TOP_SIDE_LEFT -> "Top side left"
    CHANNEL_OUT_TOP_SIDE_RIGHT -> "Top side right"
    else -> "${context.getString(R.string.unknown)} ($channelMask)"
}

private fun addDirectPlaybackInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (Build.VERSION.SDK_INT >= 33) {
        // Check support for common high-end formats
        val formatsToCheck = mutableScatterMapOf<String, Int>().apply {
            put("AC3", ENCODING_AC3)
            put("E-AC3", ENCODING_E_AC3)
            put("DTS", ENCODING_DTS)
            put("DTS-HD", ENCODING_DTS_HD)
            put("TrueHD", ENCODING_DOLBY_TRUEHD)
        }

        val supportedFormats = mutableListOf<String>()
        formatsToCheck.forEach { name: String, encoding: Int ->
            val format = Builder()
                .setEncoding(encoding)
                .setSampleRate(48000)
                .setChannelMask(CHANNEL_OUT_5POINT1)
                .build()
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build()
            if (AudioManager.getDirectPlaybackSupport(format, attributes) != AudioManager.DIRECT_PLAYBACK_NOT_SUPPORTED) {
                supportedFormats.add(name)
            }
        }

        if (supportedFormats.isNotEmpty()) {
            propertyList.add(DetailsProperty(propertyList.size.toLong(),
                context.getString(R.string.direct_playback_info),
                supportedFormats.joinToString(", ")))
        }
    }
}

private fun addFixedVolumeInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    val audioManager = context.getSystemService(AudioManager::class.java)
    propertyList.add(DetailsProperty(propertyList.size.toLong(),
        context.getString(R.string.volume_fixed), audioManager.isVolumeFixed.toString()))
}

private fun addDisplayModesInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    val display = ContextCompat.getDisplayOrDefault(context)
    val modes = display.supportedModes
    if (modes.isNotEmpty()) {
        val modesString = modes.joinToString("\n") { mode ->
            "${mode.physicalWidth}x${mode.physicalHeight} @ ${"%.2f".format(mode.refreshRate)} Hz"
        }
        propertyList.add(DetailsProperty(propertyList.size.toLong(),
            context.getString(R.string.display_modes), modesString))
    }

    if (Build.VERSION.SDK_INT >= 30) {
        try {
            if (display.isMinimalPostProcessingSupported) {
                propertyList.add(DetailsProperty(propertyList.size.toLong(),
                    context.getString(R.string.minimal_post_processing), true.toString()))
            }
        } catch (_: Exception) {}
    }
}

private fun addTvSpecificInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (context.isTv()) {
        @Suppress("DEPRECATION")
        val tvInfo = buildString {
            val features = mapOf(
                PackageManager.FEATURE_LEANBACK to "Leanback",
                PackageManager.FEATURE_TELEVISION to "Television",
                PackageManager.FEATURE_LIVE_TV to "Live TV",
                "android.hardware.hdmi.cec" to "HDMI-CEC"
            )
            val supportedFeatures = features.filter { (feature, _) ->
                context.packageManager.hasSystemFeature(feature)
            }.values
            if (supportedFeatures.isNotEmpty()) {
                append(supportedFeatures.joinToString(", "))
            }
        }
        if (tvInfo.isNotEmpty()) {
            propertyList.add(DetailsProperty(propertyList.size.toLong(),
                context.getString(R.string.tv_features), tvInfo))
        }
    }
}

private fun addDisplayHdrCapabilities(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (Build.VERSION.SDK_INT >= 24) {
        val display = ContextCompat.getDisplayOrDefault(context)
        display.hdrCapabilities?.let { capabilities ->
            @Suppress("DEPRECATION")
            val hdrTypes = if (Build.VERSION.SDK_INT >= 34) {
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
                propertyList.add(DetailsProperty(propertyList.size.toLong(),
                    context.getString(R.string.display_hdr_capabilities),
                    hdrStrings.joinToString(", ")))
            }
        }
    }
}

private fun addWideColorGamutInfo(context: Context, propertyList: MutableObjectList<DetailsProperty>) {
    if (Build.VERSION.SDK_INT >= 26) {
        val display = ContextCompat.getDisplayOrDefault(context)
        val isWideColorGamut = display.isWideColorGamut
        var wcgValue = isWideColorGamut.toString()

        if (Build.VERSION.SDK_INT >= 29 && isWideColorGamut) {
            display.preferredWideGamutColorSpace?.let { colorSpace ->
                wcgValue += " (${context.getString(R.string.preferred_wide_color_gamut)}: ${colorSpace.name})"
            }
        }

        propertyList.add(DetailsProperty(propertyList.size.toLong(),
            context.getString(R.string.wide_color_gamut), wcgValue))
    }
}