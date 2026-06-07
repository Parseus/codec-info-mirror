package com.parseus.codecinfo.utils

import android.content.Context
import androidx.collection.ObjectList
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import java.util.UUID

suspend fun getItemListString(context: Context): String = trace("getItemListString") {
    buildString {
        val infoType = InfoType.currentInfoType
        val isDrm = infoType == InfoType.DRM

        val titleRes = if (isDrm) R.string.drm_list else R.string.codec_list
        append(context.getString(titleRes), ":\n\n")

        if (isDrm) {
            getSimpleDrmInfoList(context).joinToString(separator = "\n", postfix = "\n")
        } else {
            // Use + to create a new list instead of addAll to avoid mutating the cache
            val allCodecs = getSimpleCodecInfoList(context, true).asList() + getSimpleCodecInfoList(context, false).asList()
            allCodecs.joinTo(this, separator = "\n", postfix = "\n")
        }
    }
}

suspend fun getAllInfoString(context: Context): String = trace("getAllInfoString") {
    buildString {
        appendLine("${context.getString(R.string.codec_list)}:")

        // Use + to create a new list instead of addAll to avoid mutating the internal cache
        val codecSimpleInfoList = getSimpleCodecInfoList(context, true).asList() + getSimpleCodecInfoList(context, false).asList()

        for (info in codecSimpleInfoList) {
            appendLine("\n$info")
            getDetailedCodecInfo(context, info.codecId, info.codecName).forEach { appendLine(it) }
        }

        appendLine("\n\n${context.getString(R.string.drm_list)}:")
        getSimpleDrmInfoList(context).forEach { infoItem ->
            appendLine("\n$infoItem")
            val drmVendor = DrmVendor.getFromUuid(infoItem.drmUuid)
            getDetailedDrmInfo(context, infoItem.drmUuid, drmVendor).forEach { appendLine(it) }
        }
    }
}

suspend fun getSelectedCodecInfoString(context: Context, codecId: String, codecName: String,
                                       propertyList: ObjectList<DetailsProperty>? = null): String = buildString {
    appendLine("${context.getString(R.string.codec_details)}: $codecName\n")
    val properties = propertyList ?: getDetailedCodecInfo(context, codecId, codecName)
    properties.forEach { appendLine(it) }
}

suspend fun getSelectedDrmInfoString(context: Context, drmName: String, drmUuid: UUID,
                                     propertyList: ObjectList<DetailsProperty>? = null): String = buildString {
    appendLine("${context.getString(R.string.drm_details)}: $drmName\n")
    val properties = propertyList ?: getDetailedDrmInfo(context, drmUuid, DrmVendor.getFromUuid(drmUuid))
    properties.forEach { appendLine(it) }
}

suspend fun getDeviceInfoString(context: Context): String = buildString {
    appendLine("${context.getString(R.string.device_info)}:\n")
    getDeviceInfoCapabilities(context).forEach { appendLine(it) }
}
