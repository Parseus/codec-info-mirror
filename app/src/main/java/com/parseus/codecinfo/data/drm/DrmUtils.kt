package com.parseus.codecinfo.data.drm

import android.content.Context
import android.media.MediaDrm
import android.media.MediaDrm.MetricsConstants
import android.os.Build
import android.os.PersistableBundle
import android.system.OsConstants
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.collection.*
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.decimalSeparator
import com.parseus.codecinfo.utils.toHexString
import com.parseus.codecinfo.utils.toParameterString
import java.text.DateFormat
import java.util.*

private var drmList: ObjectList<DrmSimpleInfo>? = null
private val detailedDrmInfo = mutableScatterMapOf<UUID, ObjectList<DetailsProperty>>()

private val drmListLock = Any()

private val METRIC_INDEX_REGEX = Regex("""\[(\d+)]""")
private const val MICROS_PER_MILLI = 1000.0

// From MediaErrors.h in AOSP. Codes start at DRM_ERROR_BASE and decrease by 1.
private const val DRM_ERROR_BASE = -2000L
private val DRM_ERROR_NAMES =
    arrayOf(
        "ERROR_DRM_UNKNOWN",
        "ERROR_DRM_NO_LICENSE",
        "ERROR_DRM_LICENSE_EXPIRED",
        "ERROR_DRM_SESSION_NOT_OPENED",
        "ERROR_DRM_DECRYPT_UNIT_NOT_INITIALIZED",
        "ERROR_DRM_DECRYPT",
        "ERROR_DRM_CANNOT_HANDLE",
        "ERROR_DRM_TAMPER_DETECTED",
        "ERROR_DRM_NOT_PROVISIONED",
        "ERROR_DRM_DEVICE_REVOKED",
        "ERROR_DRM_RESOURCE_BUSY",
        "ERROR_DRM_INSUFFICIENT_OUTPUT_PROTECTION",
        "ERROR_DRM_INSUFFICIENT_SECURITY",
        "ERROR_DRM_FRAME_TOO_LARGE",
        "ERROR_DRM_RESOURCE_CONTENTION",
        "ERROR_DRM_SESSION_LOST_STATE",
        "ERROR_DRM_INVALID_STATE",
        "ERROR_DRM_CERTIFICATE_MALFORMED",
        "ERROR_DRM_CERTIFICATE_MISSING",
        "ERROR_DRM_CRYPTO_LIBRARY",
        "ERROR_DRM_GENERIC_OEM",
        "ERROR_DRM_GENERIC_PLUGIN",
        "ERROR_DRM_INIT_DATA",
        "ERROR_DRM_KEY_NOT_LOADED",
        "ERROR_DRM_LICENSE_PARSE",
        "ERROR_DRM_LICENSE_POLICY",
        "ERROR_DRM_LICENSE_RELEASE",
        "ERROR_DRM_LICENSE_REQUEST_REJECTED",
        "ERROR_DRM_LICENSE_RESTORE",
        "ERROR_DRM_LICENSE_STATE",
        "ERROR_DRM_MEDIA_FRAMEWORK",
        "ERROR_DRM_PROVISIONING_CERTIFICATE",
        "ERROR_DRM_PROVISIONING_CONFIG",
        "ERROR_DRM_PROVISIONING_PARSE",
        "ERROR_DRM_PROVISIONING_REQUEST_REJECTED",
        "ERROR_DRM_PROVISIONING_RETRY",
        "ERROR_DRM_SECURE_STOP_RELEASE",
        "ERROR_DRM_STORAGE_READ",
        "ERROR_DRM_STORAGE_WRITE",
        "ERROR_DRM_ZERO_SUBSAMPLES",
    )

fun clearDrmCaches() {
    synchronized(drmListLock) {
        drmList = null
    }
    synchronized(detailedDrmInfo) {
        detailedDrmInfo.clear()
    }
}

fun getSimpleDrmInfoList(context: Context): ObjectList<DrmSimpleInfo> =
    trace("getSimpleDrmInfoList") {
        synchronized(drmListLock) {
            drmList?.let {
                return it
            }
        }

        val list = mutableObjectListOf<DrmSimpleInfo>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            var unknownIndex = 0L
            val supported = MediaDrm.getSupportedCryptoSchemes()
            for (uuid in supported) {
                val vendor = DrmVendor.getFromUuid(uuid)
                if (vendor != null) {
                    list.add(vendor.getSimpleInfo(context))
                } else {
                    val drmName = getDrmDescriptionFromUuid(uuid, context)
                    list.add(
                        DrmSimpleInfo(
                            DrmVendor.entries.size.toLong() + unknownIndex++,
                            drmName,
                            uuid,
                        )
                    )
                }
            }
        } else {
            DrmVendor.entries.forEach {
                try {
                    // This can crash in native code if something goes wrong while querying it.
                    val schemeSupported = MediaDrm.isCryptoSchemeSupported(it.uuid)
                    if (schemeSupported) {
                        list.add(it.getSimpleInfo(context))
                    }
                } catch (_: Throwable) {}
            }
        }

        val sortedList =
            mutableObjectListOf<DrmSimpleInfo>().apply {
                addAll(list.asMutableList().sortedBy { it.drmName })
            }

        return synchronized(drmListLock) {
            drmList ?: sortedList.also { drmList = it }
        }
    }

fun isDetailedDrmInfoCached(uuid: UUID): Boolean {
    synchronized(detailedDrmInfo) {
        return detailedDrmInfo[uuid] != null
    }
}

fun getCachedDetailedDrmInfo(uuid: UUID): ObjectList<DetailsProperty>? {
    synchronized(detailedDrmInfo) {
        return detailedDrmInfo[uuid]
    }
}

fun getDetailedDrmInfo(
    context: Context,
    uuid: UUID,
    drmVendor: DrmVendor?,
    logToLogcat: Boolean = true,
): ObjectList<DetailsProperty> =
    trace("getDetailedDrmInfo") {
        synchronized(detailedDrmInfo) {
            detailedDrmInfo[uuid]?.let {
                if (logToLogcat) {
                    saveToLogcat(context, uuid, drmVendor, it)
                }
                return@trace it
            }
        }

        val mediaDrm =
            try {
                trace("MediaDRM init") { MediaDrm(uuid) }
            } catch (_: Exception) {
                return@trace emptyObjectList()
            }

        val drmPropertyList = mutableObjectListOf<DetailsProperty>()
        try {
            drmPropertyList.add(
                DetailsProperty(
                    0L,
                    context.getString(R.string.drm_property_uuid),
                    uuid.toString(),
                    isMonospace = true,
                )
            )

            trace("addStandardDrmProperties") {
                drmPropertyList.addStringProperties(
                    context,
                    mediaDrm,
                    DrmVendor.STANDARD_STRING_PROPERTIES,
                )
                drmPropertyList.addByteArrayProperties(
                    context,
                    mediaDrm,
                    DrmVendor.STANDARD_BYTE_ARRAY_PROPERTIES,
                )
            }

            if (drmVendor != null) {
                trace("addVendorDrmProperties") {
                    drmPropertyList.addStringProperties(
                        context,
                        mediaDrm,
                        drmVendor.getVendorStringProperties(),
                    )
                    if (drmVendor == DrmVendor.Widevine) {
                        try {
                            val decryptHashSupportString =
                                context.getString(R.string.drm_property_decrypt_hash_support)
                            val propertyValue = mediaDrm.getPropertyString("decryptHashSupport")
                            if (propertyValue.isNotEmpty()) {
                                drmPropertyList.add(
                                    DetailsProperty(
                                        drmPropertyList.size.toLong(),
                                        decryptHashSupportString,
                                        getHashFunctionDescriptionForWidevine(
                                            context,
                                            propertyValue,
                                        ),
                                    )
                                )
                            }
                        } catch (_: Throwable) {}
                    }
                    drmPropertyList.addByteArrayProperties(
                        context,
                        mediaDrm,
                        drmVendor.getVendorByteArrayProperties(),
                    )
                }
            }

            // These can crash in native code if something goes wrong while querying it.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val connectedHdcpLevel =
                    try {
                        mediaDrm.connectedHdcpLevel
                    } catch (_: Exception) {
                        MediaDrm.HDCP_LEVEL_UNKNOWN
                    }
                addReadableHdcpLevel(
                    context,
                    connectedHdcpLevel,
                    context.getString(R.string.drm_property_hdcp_level),
                    drmPropertyList,
                )

                val maxHdcpLevel =
                    try {
                        mediaDrm.maxHdcpLevel
                    } catch (_: Exception) {
                        MediaDrm.HDCP_LEVEL_UNKNOWN
                    }
                addReadableHdcpLevel(
                    context,
                    maxHdcpLevel,
                    context.getString(R.string.drm_property_max_hdcp_level),
                    drmPropertyList,
                )

                val maxSessionCount =
                    try {
                        mediaDrm.maxSessionCount
                    } catch (_: Exception) {
                        0
                    }
                if (maxSessionCount > 0) {
                    val maxSessionsEntry =
                        drmPropertyList.asMutableList().find {
                            it.name == context.getString(R.string.drm_property_max_sessions)
                        }
                    if (maxSessionsEntry != null) {
                        val index = drmPropertyList.indexOf(maxSessionsEntry)
                        drmPropertyList.removeAt(index)
                        val updatedEntry = maxSessionsEntry.copy(value = maxSessionCount.toString())
                        drmPropertyList.add(index, updatedEntry)
                    } else {
                        drmPropertyList.add(
                            DetailsProperty(
                                drmPropertyList.size.toLong(),
                                context.getString(R.string.drm_property_max_sessions),
                                maxSessionCount.toString(),
                            )
                        )
                    }
                }

                try {
                    mediaDrm.metrics?.let { drmPropertyList.addMetrics(context, it) }
                } catch (_: Throwable) {}
            }
        } finally {
            mediaDrm.closeDrmInstance()
        }

        synchronized(detailedDrmInfo) {
            detailedDrmInfo[uuid] = drmPropertyList
        }

        drmPropertyList.also {
            if (logToLogcat) {
                saveToLogcat(context, uuid, drmVendor, it)
            }
        }
    }

/** Returns DRM properties for content leaving the app, honoring the user's identifier setting. */
fun getExportableDrmInfo(
    context: Context,
    uuid: UUID,
    cachedProperties: ObjectList<DetailsProperty>? = null,
): ObjectList<DetailsProperty> {
    val properties =
        cachedProperties
            ?: getDetailedDrmInfo(context, uuid, DrmVendor.getFromUuid(uuid), logToLogcat = false)
    return if (context.settingsRepository.getSettingsSync().exportDrmIdentifiers) {
        properties
    } else {
        properties.withoutSensitiveProperties()
    }
}

fun ObjectList<DetailsProperty>.withoutSensitiveProperties(): ObjectList<DetailsProperty> {
    val result = MutableObjectList<DetailsProperty>(size)
    forEach { property ->
        if (!property.isSensitive) {
            result.add(property)
        }
    }
    return result
}

private fun addReadableHdcpLevel(
    context: Context,
    hdcpLevel: Int,
    key: String,
    propertyList: MutableObjectList<DetailsProperty>,
) {
    val stringResId =
        when (hdcpLevel) {
            MediaDrm.HDCP_NONE -> R.string.hdcp_level_none
            MediaDrm.HDCP_V1 -> R.string.hdcp_level_v1
            MediaDrm.HDCP_V2 -> R.string.hdcp_level_v2
            MediaDrm.HDCP_V2_1 -> R.string.hdcp_level_v2_1
            MediaDrm.HDCP_V2_2 -> R.string.hdcp_level_v2_2
            MediaDrm.HDCP_V2_3 -> R.string.hdcp_level_v2_3
            MediaDrm.HDCP_NO_DIGITAL_OUTPUT -> R.string.hdcp_level_no_digital_output
            else -> R.string.hdcp_level_unknown
        }

    // Prefer the framework property value over the vendor one.
    val existingEntry = propertyList.asMutableList().find { it.name == key }
    if (existingEntry != null) {
        val index = propertyList.indexOf(existingEntry)
        propertyList.removeAt(index)
        val updatedEntry = existingEntry.copy(value = context.getString(stringResId))
        propertyList.add(index, updatedEntry)
    } else {
        propertyList.add(
            DetailsProperty(propertyList.size.toLong(), key, context.getString(stringResId))
        )
    }
}

private fun DrmVendor.getSimpleInfo(context: Context): DrmSimpleInfo {
    val drmName =
        if (properNameResId == -1) {
            getDrmDescriptionFromUuid(uuid, context)
        } else {
            context.getString(properNameResId)
        }
    return DrmSimpleInfo(ordinal.toLong(), drmName, uuid)
}

private fun getDrmDescriptionFromUuid(uuid: UUID, context: Context) =
    try {
        val mediaDrm = MediaDrm(uuid)
        try {
            mediaDrm.getPropertyString(MediaDrm.PROPERTY_DESCRIPTION)
        } finally {
            mediaDrm.closeDrmInstance()
        }
    } catch (_: Throwable) {
        context.getString(R.string.unknown)
    }

private fun MutableObjectList<DetailsProperty>.addStringProperties(
    context: Context,
    mediaDrm: MediaDrm,
    vendorProperties: IntObjectMap<String>?,
) {
    vendorProperties?.forEach { key, value ->
        try {
            val propertyValue = mediaDrm.getPropertyString(value)
            if (propertyValue.isNotEmpty()) {
                add(
                    DetailsProperty(
                        size.toLong(),
                        context.getString(key),
                        propertyValue.trim(),
                        isSensitive = key in DrmVendor.SENSITIVE_PROPERTIES,
                    )
                )
            }
        } catch (_: Throwable) {}
    }
}

private fun MutableObjectList<DetailsProperty>.addByteArrayProperties(
    context: Context,
    mediaDrm: MediaDrm,
    vendorProperties: IntObjectMap<String>?,
) {
    vendorProperties?.forEach { key, value ->
        try {
            val propertyValue = mediaDrm.getPropertyByteArray(value).toHexString()
            if (propertyValue.isNotEmpty()) {
                add(
                    DetailsProperty(
                        size.toLong(),
                        context.getString(key),
                        propertyValue,
                        isMonospace = true,
                        isSensitive = key in DrmVendor.SENSITIVE_PROPERTIES,
                    )
                )
            }
        } catch (_: Throwable) {}
    }
}

// In display order.
@RequiresApi(Build.VERSION_CODES.P)
private fun getFrameworkMetricLabels() =
    listOf(
        MetricsConstants.OPEN_SESSION_OK_COUNT to R.string.drm_metric_open_session_ok,
        MetricsConstants.OPEN_SESSION_ERROR_COUNT to R.string.drm_metric_open_session_error,
        MetricsConstants.OPEN_SESSION_ERROR_LIST to R.string.drm_metric_open_session_error_list,
        MetricsConstants.CLOSE_SESSION_OK_COUNT to R.string.drm_metric_close_session_ok,
        MetricsConstants.CLOSE_SESSION_ERROR_COUNT to R.string.drm_metric_close_session_error,
        MetricsConstants.CLOSE_SESSION_ERROR_LIST to R.string.drm_metric_close_session_error_list,
        MetricsConstants.SESSION_START_TIMES_MS to R.string.drm_metric_session_start_times,
        MetricsConstants.SESSION_END_TIMES_MS to R.string.drm_metric_session_end_times,
        MetricsConstants.GET_KEY_REQUEST_OK_COUNT to R.string.drm_metric_get_key_request_ok,
        MetricsConstants.GET_KEY_REQUEST_ERROR_COUNT to R.string.drm_metric_get_key_request_error,
        MetricsConstants.GET_KEY_REQUEST_ERROR_LIST to
            R.string.drm_metric_get_key_request_error_list,
        MetricsConstants.GET_KEY_REQUEST_OK_TIME_MICROS to R.string.drm_metric_get_key_request_time,
        MetricsConstants.PROVIDE_KEY_RESPONSE_OK_COUNT to
            R.string.drm_metric_provide_key_response_ok,
        MetricsConstants.PROVIDE_KEY_RESPONSE_ERROR_COUNT to
            R.string.drm_metric_provide_key_response_error,
        MetricsConstants.PROVIDE_KEY_RESPONSE_ERROR_LIST to
            R.string.drm_metric_provide_key_response_error_list,
        MetricsConstants.PROVIDE_KEY_RESPONSE_OK_TIME_MICROS to
            R.string.drm_metric_provide_key_response_time,
        MetricsConstants.GET_PROVISION_REQUEST_OK_COUNT to
            R.string.drm_metric_get_provision_request_ok,
        MetricsConstants.GET_PROVISION_REQUEST_ERROR_COUNT to
            R.string.drm_metric_get_provision_request_error,
        MetricsConstants.GET_PROVISION_REQUEST_ERROR_LIST to
            R.string.drm_metric_get_provision_request_error_list,
        MetricsConstants.PROVIDE_PROVISION_RESPONSE_OK_COUNT to
            R.string.drm_metric_provide_provision_response_ok,
        MetricsConstants.PROVIDE_PROVISION_RESPONSE_ERROR_COUNT to
            R.string.drm_metric_provide_provision_response_error,
        MetricsConstants.PROVIDE_PROVISION_RESPONSE_ERROR_LIST to
            R.string.drm_metric_provide_provision_response_error_list,
        MetricsConstants.GET_DEVICE_UNIQUE_ID_OK_COUNT to
            R.string.drm_metric_get_device_unique_id_ok,
        MetricsConstants.GET_DEVICE_UNIQUE_ID_ERROR_COUNT to
            R.string.drm_metric_get_device_unique_id_error,
        MetricsConstants.GET_DEVICE_UNIQUE_ID_ERROR_LIST to
            R.string.drm_metric_get_device_unique_id_error_list,
        MetricsConstants.KEY_STATUS_EXPIRED_COUNT to R.string.drm_metric_key_status_expired,
        MetricsConstants.KEY_STATUS_INTERNAL_ERROR_COUNT to
            R.string.drm_metric_key_status_internal_error,
        MetricsConstants.KEY_STATUS_OUTPUT_NOT_ALLOWED_COUNT to
            R.string.drm_metric_key_status_output_not_allowed,
        MetricsConstants.KEY_STATUS_PENDING_COUNT to R.string.drm_metric_key_status_pending,
        MetricsConstants.KEY_STATUS_USABLE_COUNT to R.string.drm_metric_key_status_usable,
        MetricsConstants.EVENT_PROVISION_REQUIRED_COUNT to
            R.string.drm_metric_event_provision_required,
        MetricsConstants.EVENT_KEY_NEEDED_COUNT to R.string.drm_metric_event_key_needed,
        MetricsConstants.EVENT_KEY_EXPIRED_COUNT to R.string.drm_metric_event_key_expired,
        MetricsConstants.EVENT_VENDOR_DEFINED_COUNT to R.string.drm_metric_event_vendor_defined,
        MetricsConstants.EVENT_SESSION_RECLAIMED_COUNT to
            R.string.drm_metric_event_session_reclaimed,
    )

@RequiresApi(Build.VERSION_CODES.P)
private fun MutableObjectList<DetailsProperty>.addMetrics(
    context: Context,
    metrics: PersistableBundle,
) {
    val separator = context.decimalSeparator
    val frameworkMetricLabels = getFrameworkMetricLabels()
    val frameworkLines = mutableListOf<String>()
    frameworkMetricLabels.forEach { [key, labelResId] ->
        if (metrics.containsKey(key)) {
            val value = getFrameworkMetricValue(context, key, metrics.getMetric(key))
            if (value.isNotEmpty()) {
                frameworkLines.add("${context.getString(labelResId)}: $value")
            }
        }
    }

    val knownKeys = frameworkMetricLabels.mapTo(mutableSetOf()) { it.first }
    val [vendorKeys, unknownKeys] =
        metrics
            .keySet()
            .filterNot { it in knownKeys }
            .sorted()
            .partition { metrics.getMetric(it) is PersistableBundle }
    unknownKeys.mapTo(frameworkLines) {
        "$it: ${metrics.getMetric(it).toMetricString(separator)}"
    }

    if (frameworkLines.isNotEmpty()) {
        add(
            DetailsProperty(
                size.toLong(),
                context.getString(R.string.drm_property_metrics),
                frameworkLines.joinToString("\n"),
                isSensitive = true,
            )
        )
    }

    vendorKeys.forEach { vendor ->
        val vendorLines = mutableListOf<String>()
        (metrics.getMetric(vendor) as PersistableBundle).appendVendorMetrics(
            "",
            vendorLines,
            separator,
        )
        if (vendorLines.isNotEmpty()) {
            add(
                DetailsProperty(
                    size.toLong(),
                    context.getString(R.string.drm_property_metrics_vendor, vendor),
                    vendorLines.joinToString("\n"),
                    isSensitive = true,
                )
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun getFrameworkMetricValue(context: Context, key: String, value: Any?): String =
    when (key) {
        MetricsConstants.GET_KEY_REQUEST_OK_TIME_MICROS,
        MetricsConstants.PROVIDE_KEY_RESPONSE_OK_TIME_MICROS ->
            if (value is Long) {
                context.getString(R.string.drm_metric_time_ms, value / MICROS_PER_MILLI)
            } else {
                value.toMetricString(context.decimalSeparator)
            }
        MetricsConstants.SESSION_START_TIMES_MS,
        MetricsConstants.SESSION_END_TIMES_MS ->
            if (value is PersistableBundle) {
                val dateFormat = DateFormat.getDateTimeInstance()
                value.keySet().sorted().joinToString { sessionId ->
                    val time = value.getMetric(sessionId)
                    val timeString =
                        if (time is Long) dateFormat.format(Date(time))
                        else time.toMetricString(context.decimalSeparator)
                    "$sessionId = $timeString"
                }
            } else {
                value.toMetricString(context.decimalSeparator)
            }
        MetricsConstants.OPEN_SESSION_ERROR_LIST,
        MetricsConstants.CLOSE_SESSION_ERROR_LIST,
        MetricsConstants.GET_KEY_REQUEST_ERROR_LIST,
        MetricsConstants.PROVIDE_KEY_RESPONSE_ERROR_LIST,
        MetricsConstants.GET_PROVISION_REQUEST_ERROR_LIST,
        MetricsConstants.PROVIDE_PROVISION_RESPONSE_ERROR_LIST,
        MetricsConstants.GET_DEVICE_UNIQUE_ID_ERROR_LIST ->
            if (value is LongArray) {
                value.joinToString { code -> getErrorName(code)?.let { "$code ($it)" } ?: "$code" }
            } else {
                value.toMetricString(context.decimalSeparator)
            }
        else -> value.toMetricString(context.decimalSeparator)
    }

private fun getErrorName(code: Long): String? =
    when (code) {
        // status_t values from Errors.h in AOSP.
        Int.MIN_VALUE.toLong() -> "UNKNOWN_ERROR"
        Int.MIN_VALUE + 1L -> "BAD_TYPE"
        Int.MIN_VALUE + 2L -> "FAILED_TRANSACTION"
        Int.MIN_VALUE + 7L -> "FDS_NOT_ALLOWED"
        Int.MIN_VALUE + 8L -> "UNEXPECTED_NULL"
        -OsConstants.ENOMEM.toLong() -> "NO_MEMORY"
        -OsConstants.ENOSYS.toLong() -> "INVALID_OPERATION"
        -OsConstants.EINVAL.toLong() -> "BAD_VALUE"
        -OsConstants.ENOENT.toLong() -> "NAME_NOT_FOUND"
        -OsConstants.EPERM.toLong() -> "PERMISSION_DENIED"
        -OsConstants.ENODEV.toLong() -> "NO_INIT"
        -OsConstants.EEXIST.toLong() -> "ALREADY_EXISTS"
        -OsConstants.EPIPE.toLong() -> "DEAD_OBJECT"
        -OsConstants.EOVERFLOW.toLong() -> "BAD_INDEX"
        -OsConstants.ENODATA.toLong() -> "NOT_ENOUGH_DATA"
        -OsConstants.EAGAIN.toLong() -> "WOULD_BLOCK"
        -OsConstants.ETIMEDOUT.toLong() -> "TIMED_OUT"
        -OsConstants.EBADMSG.toLong() -> "UNKNOWN_TRANSACTION"
        in DRM_ERROR_BASE - DRM_ERROR_NAMES.lastIndex..DRM_ERROR_BASE ->
            DRM_ERROR_NAMES[(DRM_ERROR_BASE - code).toInt()]
        else -> null
    }

/**
 * Flattens vendor metrics, which are usually nested as group index -> metric name -> entry index ->
 * values and "attributes", to one line per entry. The layout is vendor-specific, so nothing besides
 * that is assumed about it.
 */
private fun PersistableBundle.appendVendorMetrics(
    path: String,
    lines: MutableList<String>,
    separator: String,
) {
    val [nestedKeys, valueKeys] =
        keySet().sortedWith(compareBy({ it.toMetricIndex() ?: -1 }, { it })).partition {
            getMetric(it) is PersistableBundle
        }
    val attributes =
        (getMetric("attributes") as? PersistableBundle)?.takeIf { bundle ->
            bundle.keySet().none { bundle.getMetric(it) is PersistableBundle }
        }

    val attributesString =
        attributes?.joinMetrics(attributes.keySet().sorted(), separator).orEmpty()
    val valuesString =
        if (valueKeys.singleOrNull() == "value") {
            getMetric("value").toMetricString(separator)
        } else {
            joinMetrics(valueKeys, separator)
        }
    if (attributesString.isNotEmpty() || valuesString.isNotEmpty()) {
        val label =
            listOf(path, if (attributesString.isEmpty()) "" else "($attributesString)")
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        lines.add(listOf(label, valuesString).filter { it.isNotEmpty() }.joinToString(": "))
    }

    nestedKeys.forEach { key ->
        if (key == "attributes" && attributes != null) return@forEach
        val nestedPath =
            when {
                key.toMetricIndex() != null -> path
                path.isEmpty() -> key
                else -> "$path / $key"
            }
        (getMetric(key) as PersistableBundle).appendVendorMetrics(nestedPath, lines, separator)
    }
}

private fun PersistableBundle.joinMetrics(keys: List<String>, separator: String): String =
    keys.joinToString {
        "$it = ${getMetric(it).toMetricString(separator)}"
    }

private fun String.toMetricIndex(): Int? =
    METRIC_INDEX_REGEX.matchEntire(this)?.groupValues?.get(1)?.toIntOrNull()

@Suppress("DEPRECATION") private fun PersistableBundle.getMetric(key: String): Any? = get(key)

private fun Any?.toMetricString(separator: String): String =
    when (this) {
        is IntArray -> joinToString()
        is LongArray -> joinToString()
        is BooleanArray -> joinToString()
        is Array<*> -> joinToString { it.toParameterString(separator) }
        is PersistableBundle -> joinMetrics(keySet().sorted(), separator)
        else -> toParameterString(separator)
    }

private fun getHashFunctionDescriptionForWidevine(context: Context, value: String): String {
    return when (value.toInt()) {
        0 -> context.getString(R.string.decrypt_hash_support_not_supported)
        1 -> context.getString(R.string.decrypt_hash_support_crc)
        2 -> context.getString(R.string.decrypt_hash_support_partner)
        else -> "${context.getString(R.string.unknown)} ($value)"
    }
}

private fun MediaDrm.closeDrmInstance() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        close()
    } else {
        @Suppress("DEPRECATION") release()
    }
}

private fun saveToLogcat(
    context: Context,
    drmUUID: UUID,
    drmVendor: DrmVendor?,
    detailsList: ObjectList<DetailsProperty>,
) {
    val settings = context.settingsRepository.getSettingsSync()
    val saveDetailsToLogcat = settings.saveDetailsToLogcat
    if (saveDetailsToLogcat) {
        val loggableDetails =
            if (settings.exportDrmIdentifiers) {
                detailsList
            } else {
                detailsList.withoutSensitiveProperties()
            }
        if (drmVendor != null) {
            Log.i("DrmUtils", "DRM: ${drmVendor.getSimpleInfo(context)}")
        } else {
            Log.i("DrmUtils", "DRM UUID: $drmUUID")
        }
        Log.i("DrmUtils", loggableDetails.joinToString("\n"))
    }
}
