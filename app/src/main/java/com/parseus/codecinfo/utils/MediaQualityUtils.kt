@file:Suppress("TooManyFunctions")

package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.content.Context
import android.media.quality.MediaQualityContract
import android.media.quality.MediaQualityContract.PictureQuality
import android.media.quality.MediaQualityContract.SoundQuality
import android.media.quality.MediaQualityManager
import android.media.quality.ParameterCapability
import android.media.quality.PictureProfile
import android.media.quality.SoundProfile
import android.os.BaseBundle
import android.os.Build
import android.os.PersistableBundle
import androidx.annotation.RequiresApi
import androidx.collection.MutableObjectList
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty

internal fun addMediaQualityInfo(
    context: Context,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA || !context.isTv()) {
        return
    }

    // Null if the device doesn't ship the Media Quality service.
    val manager = context.getSystemService(MediaQualityManager::class.java) ?: return
    val sizeBefore = propertyList.size

    addPictureProfiles(context, manager, propertyList)
    addSoundProfiles(context, manager, propertyList)
    addParameterCapabilities(context, manager, propertyList)

    // The state getters can't tell "disabled" from "not supported", so only trust them
    // if the service has reported any actual data.
    if (propertyList.size > sizeBefore) {
        addProcessingState(context, manager, propertyList)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
        addPanelTechnology(context, manager, propertyList)
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun addPictureProfiles(
    context: Context,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val profiles = queryOrNull {
        manager.getAvailablePictureProfiles(profileQueryParams())
    }
        .orEmpty()
    if (profiles.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.picture_profiles),
                profiles.joinToString("\n\n") {
                    formatProfile(
                        context,
                        it.name,
                        it.profileType == PictureProfile.TYPE_SYSTEM,
                        it.inputId,
                        it.parameters,
                    )
                },
            )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun addSoundProfiles(
    context: Context,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val profiles = queryOrNull { manager.getAvailableSoundProfiles(profileQueryParams()) }.orEmpty()
    if (profiles.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.sound_profiles),
                profiles.joinToString("\n\n") {
                    formatProfile(
                        context,
                        it.name,
                        it.profileType == SoundProfile.TYPE_SYSTEM,
                        it.inputId,
                        it.parameters,
                    )
                },
            )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun addParameterCapabilities(
    context: Context,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    var pictureParameters = pictureParametersApi36
    var soundParameters = soundParametersApi36
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
        pictureParameters = pictureParameters + pictureParametersApi37
        soundParameters = soundParameters + soundParametersApi37
    }

    addParameterCapabilities(
        context.decimalSeparator,
        context.getString(R.string.picture_parameters),
        pictureParameters,
        manager,
        propertyList,
    )
    addParameterCapabilities(
        context.decimalSeparator,
        context.getString(R.string.sound_parameters),
        soundParameters,
        manager,
        propertyList,
    )
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun addParameterCapabilities(
    separator: String,
    title: String,
    parameters: List<String>,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val capabilities = queryOrNull {
        manager.getParameterCapabilities(parameters)
    }
        .orEmpty()
        .filter { it.isSupported }
    if (capabilities.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                title,
                capabilities.joinToString("\n") { formatCapability(it, separator) },
            )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun addProcessingState(
    context: Context,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val states =
        listOf(
                R.string.auto_picture_quality to
                    queryOrNull { manager.isAutoPictureQualityEnabled },
                R.string.auto_sound_quality to queryOrNull { manager.isAutoSoundQualityEnabled },
                R.string.super_resolution to queryOrNull { manager.isSuperResolutionEnabled },
                R.string.ambient_backlight to queryOrNull { manager.isAmbientBacklightEnabled },
            )
            .mapNotNull { (name, isEnabled) ->
                isEnabled?.let { "${context.getString(name)}: ${context.getBooleanString(it)}" }
            }
    if (states.isNotEmpty()) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.media_quality_processing),
                states.joinToString("\n"),
            )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
private fun addPanelTechnology(
    context: Context,
    manager: MediaQualityManager,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val isOled = queryOrNull {
        manager.usesDisplayTechnology(MediaQualityContract.PANEL_TECHNOLOGY_OLED)
    }
    if (isOled == true) {
        propertyList.add(
            DetailsProperty(
                propertyList.size.toLong(),
                context.getString(R.string.display_panel_technology),
                "OLED",
            )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun profileQueryParams() =
    MediaQualityManager.ProfileQueryParams.Builder().setParametersIncluded(true).build()

// Vendor implementations might be incomplete, so a failed query shouldn't affect other properties.
private inline fun <T> queryOrNull(query: () -> T): T? =
    try {
        query()
    } catch (_: Exception) {
        null
    }

private fun formatProfile(
    context: Context,
    name: String,
    isSystemProfile: Boolean,
    inputId: String?,
    parameters: PersistableBundle,
): String = buildString {
    val type =
        context.getString(
            if (isSystemProfile) R.string.media_quality_profile_system
            else R.string.media_quality_profile_application
        )
    append("${getReadableProfileName(context, name)} ($type)")
    if (!inputId.isNullOrEmpty()) {
        append("\n${context.getString(R.string.media_quality_profile_input)}: $inputId")
    }
    parameters.keySet().sorted().forEach { key ->
        append("\n$key: ${formatValue(context, parameters.getValue(key))}")
    }
}

// Name constants were added in API 37, but their values are already in use on API 36.
@SuppressLint("InlinedApi")
private fun getReadableProfileName(context: Context, name: String) =
    when (name) {
        PictureProfile.NAME_DEFAULT -> context.getString(R.string.media_quality_profile_default)
        PictureProfile.NAME_STANDARD -> context.getString(R.string.media_quality_profile_standard)
        PictureProfile.NAME_VIVID -> context.getString(R.string.media_quality_profile_vivid)
        PictureProfile.NAME_SPORTS -> context.getString(R.string.media_quality_profile_sports)
        PictureProfile.NAME_GAME -> context.getString(R.string.media_quality_profile_game)
        PictureProfile.NAME_MOVIE -> context.getString(R.string.media_quality_profile_movie)
        PictureProfile.NAME_ENERGY_SAVING ->
            context.getString(R.string.media_quality_profile_energy_saving)
        PictureProfile.NAME_USER -> context.getString(R.string.media_quality_profile_user)
        SoundProfile.NAME_MUSIC -> context.getString(R.string.media_quality_profile_music)
        SoundProfile.NAME_NEWS -> context.getString(R.string.media_quality_profile_news)
        else -> name
    }

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun formatCapability(capability: ParameterCapability, separator: String): String {
    val bounds = capability.capabilities
    val min = bounds.getValue(ParameterCapability.CAPABILITY_MIN)
    val max = bounds.getValue(ParameterCapability.CAPABILITY_MAX)
    return if (min != null && max != null) {
        "${capability.parameterName}: ${min.toParameterString(separator)} – ${max.toParameterString(separator)}"
    } else {
        capability.parameterName
    }
}

// Value types depend on the parameter and the vendor, so there's no typed getter to use here.
@Suppress("DEPRECATION") private fun BaseBundle.getValue(key: String): Any? = get(key)

private fun formatValue(context: Context, value: Any?): String =
    when (value) {
        is IntArray -> value.joinToString()
        is LongArray -> value.joinToString()
        is Boolean -> context.getBooleanString(value)
        is BooleanArray -> value.joinToString { context.getBooleanString(it) }
        is Array<*> -> value.joinToString { it.toParameterString(context.decimalSeparator) }
        is Double,
        is Float,
        is DoubleArray,
        is FloatArray -> value.toParameterString(context.decimalSeparator)
        else -> value.toString()
    }

private val pictureParametersApi36
    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    get() =
        listOf(
            PictureQuality.PARAMETER_AUTO_PICTURE_QUALITY_ENABLED,
            PictureQuality.PARAMETER_AUTO_SUPER_RESOLUTION_ENABLED,
            PictureQuality.PARAMETER_BLUE_STRETCH,
            PictureQuality.PARAMETER_BRIGHTNESS,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE,
            PictureQuality.PARAMETER_COLOR_TUNE,
            PictureQuality.PARAMETER_COLOR_TUNER_BLUE_GAIN,
            PictureQuality.PARAMETER_COLOR_TUNER_BLUE_OFFSET,
            PictureQuality.PARAMETER_COLOR_TUNER_BRIGHTNESS,
            PictureQuality.PARAMETER_COLOR_TUNER_GREEN_GAIN,
            PictureQuality.PARAMETER_COLOR_TUNER_GREEN_OFFSET,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE,
            PictureQuality.PARAMETER_COLOR_TUNER_RED_GAIN,
            PictureQuality.PARAMETER_COLOR_TUNER_RED_OFFSET,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION,
            PictureQuality.PARAMETER_CONTRAST,
            PictureQuality.PARAMETER_DECONTOUR,
            PictureQuality.PARAMETER_DYNAMIC_LUMA_CONTROL,
            PictureQuality.PARAMETER_FILM_MODE,
            PictureQuality.PARAMETER_FLESH_TONE,
            PictureQuality.PARAMETER_GLOBAL_DIMMING,
            PictureQuality.PARAMETER_HUE,
            PictureQuality.PARAMETER_MPEG_NOISE_REDUCTION,
            PictureQuality.PARAMETER_NOISE_REDUCTION,
            PictureQuality.PARAMETER_SATURATION,
            PictureQuality.PARAMETER_SHARPNESS,
        )

private val pictureParametersApi37
    @RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
    get() =
        listOf(
            PictureQuality.PARAMETER_3D_MODE,
            PictureQuality.PARAMETER_3D_TO_2D,
            PictureQuality.PARAMETER_BLACK_STRETCH,
            PictureQuality.PARAMETER_COLOR_SPACE,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_BLUE_GAIN,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_BLUE_OFFSET,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_GREEN_GAIN,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_GREEN_OFFSET,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_RED_GAIN,
            PictureQuality.PARAMETER_COLOR_TEMPERATURE_RED_OFFSET,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_BLUE,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_CYAN,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_FLESH,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_GREEN,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_MAGENTA,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_RED,
            PictureQuality.PARAMETER_COLOR_TUNER_HUE_YELLOW,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_BLUE,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_CYAN,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_FLESH,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_GREEN,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_MAGENTA,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_RED,
            PictureQuality.PARAMETER_COLOR_TUNER_LUMINANCE_YELLOW,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_BLUE,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_CYAN,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_FLESH,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_GREEN,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_MAGENTA,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_RED,
            PictureQuality.PARAMETER_COLOR_TUNER_SATURATION_YELLOW,
            PictureQuality.PARAMETER_COLOR_TUNER_SWITCH,
            PictureQuality.PARAMETER_CVRR,
            PictureQuality.PARAMETER_ELEVEN_POINT_BLUE,
            PictureQuality.PARAMETER_ELEVEN_POINT_GREEN,
            PictureQuality.PARAMETER_ELEVEN_POINT_RED,
            PictureQuality.PARAMETER_GAMMA,
            PictureQuality.PARAMETER_GAMUT_MAPPING,
            PictureQuality.PARAMETER_HDMI_RGB_RANGE,
            PictureQuality.PARAMETER_LD_MODE,
            PictureQuality.PARAMETER_LEVEL_RANGE,
            PictureQuality.PARAMETER_LOW_BLUE_LIGHT,
            PictureQuality.PARAMETER_LOW_LATENCY,
            PictureQuality.PARAMETER_MEMC_DEBLUR,
            PictureQuality.PARAMETER_MEMC_DEJUDDER,
            PictureQuality.PARAMETER_MEMC_EFFECT,
            PictureQuality.PARAMETER_ORIGINAL_FRAMERATE,
            PictureQuality.PARAMETER_OSD_BLUE_GAIN,
            PictureQuality.PARAMETER_OSD_BLUE_OFFSET,
            PictureQuality.PARAMETER_OSD_CONTRAST,
            PictureQuality.PARAMETER_OSD_GREEN_GAIN,
            PictureQuality.PARAMETER_OSD_GREEN_OFFSET,
            PictureQuality.PARAMETER_OSD_HUE,
            PictureQuality.PARAMETER_OSD_RED_GAIN,
            PictureQuality.PARAMETER_OSD_RED_OFFSET,
            PictureQuality.PARAMETER_OSD_SATURATION,
            PictureQuality.PARAMETER_PANEL_INIT_MAX_LUMINCE_NITS,
            PictureQuality.PARAMETER_PANEL_INIT_MAX_LUMINCE_VALID,
            PictureQuality.PARAMETER_PC_MODE,
            PictureQuality.PARAMETER_VRR,
        )

private val soundParametersApi36
    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    get() =
        listOf(
            SoundQuality.PARAMETER_AUTO_VOLUME_CONTROL,
            SoundQuality.PARAMETER_BALANCE,
            SoundQuality.PARAMETER_BASS,
            SoundQuality.PARAMETER_DIALOGUE_ENHANCER,
            SoundQuality.PARAMETER_DIGITAL_OUTPUT_DELAY_MILLIS,
            SoundQuality.PARAMETER_DIGITAL_OUTPUT_MODE,
            SoundQuality.PARAMETER_DOLBY_AUDIO_PROCESSING_DOLBY_ATMOS,
            SoundQuality.PARAMETER_DOLBY_AUDIO_PROCESSING_SOUND_MODE,
            SoundQuality.PARAMETER_DOLBY_AUDIO_PROCESSING_SURROUND_VIRTUALIZER,
            SoundQuality.PARAMETER_DOLBY_AUDIO_PROCESSING_VOLUME_LEVELER,
            SoundQuality.PARAMETER_DOWN_MIX_MODE,
            SoundQuality.PARAMETER_DTS_DRC,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_DEFINITION,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_DIALOG_CLARITY,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_HEIGHT,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_LIMITER,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_TBHDX,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_TRU_SURROUND_X,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X_TRU_VOLUME_HD,
            SoundQuality.PARAMETER_EARC,
            SoundQuality.PARAMETER_SPEAKERS,
            SoundQuality.PARAMETER_SPEAKERS_DELAY_MILLIS,
            SoundQuality.PARAMETER_SURROUND_SOUND,
            SoundQuality.PARAMETER_TREBLE,
        )

private val soundParametersApi37
    @RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
    get() =
        listOf(
            SoundQuality.PARAMETER_AD_HEADPHONE_ENABLE,
            SoundQuality.PARAMETER_AD_SPEAKER_ENABLE,
            SoundQuality.PARAMETER_AD_VOLUME,
            SoundQuality.PARAMETER_BALANCE_BLUETOOTH,
            SoundQuality.PARAMETER_BALANCE_HEADPHONES,
            SoundQuality.PARAMETER_BALANCE_SPEAKER,
            SoundQuality.PARAMETER_BT_LATENCY_US,
            SoundQuality.PARAMETER_DOLBY_AUDIO_PROCESSING,
            SoundQuality.PARAMETER_DTS_VIRTUAL_X,
            SoundQuality.PARAMETER_EQUALIZER_SETTINGS,
            SoundQuality.PARAMETER_HI_RES_AUDIO,
            SoundQuality.PARAMETER_PAN_FADE_ENABLE,
            SoundQuality.PARAMETER_SOUND_STYLE,
        )
