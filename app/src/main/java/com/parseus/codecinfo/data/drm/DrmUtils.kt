package com.parseus.codecinfo.data.drm

import android.content.Context
import android.media.MediaDrm
import android.os.Build
import android.util.Log
import androidx.collection.*
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.toHexString
import java.util.*

private var drmList: ObjectList<DrmSimpleInfo>? = null
private val detailedDrmInfo = mutableScatterMapOf<UUID, ObjectList<DetailsProperty>>()

private val drmListLock = Any()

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
        if (Build.VERSION.SDK_INT >= 30) {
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
            if (detailedDrmInfo[uuid] != null) {
                return@trace detailedDrmInfo[uuid]!!.also {
                    if (logToLogcat) {
                        saveToLogcat(context, uuid, drmVendor, it)
                    }
                }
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
            if (Build.VERSION.SDK_INT >= 28) {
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
                    val metrics = mediaDrm.metrics
                    if (metrics != null && !metrics.isEmpty) {
                        val metricsString = StringBuilder()

                        metrics.keySet().forEach { key ->
                            @Suppress("DEPRECATION")
                            val valueString =
                                when (val value = metrics.get(key)) {
                                    is IntArray -> value.joinToString()
                                    is LongArray -> value.joinToString()
                                    is DoubleArray -> value.joinToString()
                                    is Array<*> -> value.joinToString()
                                    else -> value.toString()
                                }
                            metricsString.append("$key: $valueString\n")
                        }

                        if (metricsString.isNotEmpty()) {
                            drmPropertyList.add(
                                DetailsProperty(
                                    drmPropertyList.size.toLong(),
                                    context.getString(R.string.drm_property_metrics),
                                    metricsString.toString().trim(),
                                )
                            )
                        }
                    }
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
                add(DetailsProperty(size.toLong(), context.getString(key), propertyValue.trim()))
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
                    )
                )
            }
        } catch (_: Throwable) {}
    }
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
    if (Build.VERSION.SDK_INT >= 28) {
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
        if (drmVendor != null) {
            Log.i("DrmUtils", "DRM: ${drmVendor.getSimpleInfo(context)}")
        } else {
            Log.i("DrmUtils", "DRM UUID: $drmUUID")
        }
        Log.i("DrmUtils", detailsList.joinToString("\n"))
    }
}
