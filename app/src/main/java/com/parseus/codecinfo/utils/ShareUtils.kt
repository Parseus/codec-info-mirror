package com.parseus.codecinfo.utils

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.collection.ObjectList
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoComplete
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import java.util.UUID

suspend fun getItemListString(context: Context): String =
    getItemListString(context, isDrm = InfoType.currentInfoType == InfoType.DRM)

suspend fun getItemListString(context: Context, isDrm: Boolean): String =
    trace("getItemListString") {
        buildString {
            val titleRes = if (isDrm) R.string.drm_list else R.string.codec_list
            append(context.labelString(titleRes), "\n\n")

            if (isDrm) {
                getSimpleDrmInfoList(context)
                    .asList()
                    .joinTo(this, separator = "\n", postfix = "\n")
            } else {
                // Use + to create a new list instead of addAll to avoid mutating the cache
                val allCodecs =
                    getSimpleCodecInfoList(context, true).asList() +
                        getSimpleCodecInfoList(context, false).asList()
                allCodecs.joinTo(this, separator = "\n", postfix = "\n")
            }
        }
    }

suspend fun getCodecAndDrmItemListString(context: Context): String = buildString {
    append(context.labelString(R.string.codec_list)).append("\n\n")

    // Use + to create a new list instead of addAll to avoid mutating the cache
    val allCodecs =
        getSimpleCodecInfoList(context, true).asList() +
            getSimpleCodecInfoList(context, false).asList()
    allCodecs.joinTo(this, separator = "\n", postfix = "\n")

    append("\n\n").append(context.labelString(R.string.drm_list)).append("\n\n")
    getSimpleDrmInfoList(context).asList().joinTo(this, separator = "\n", postfix = "\n")
}

suspend fun getAllInfoString(context: Context): String =
    trace("getAllInfoString") {
        buildString {
            appendLine(context.labelString(R.string.codec_list))

            // Use + to create a new list instead of addAll to avoid mutating the internal cache
            val codecSimpleInfoList =
                getSimpleCodecInfoList(context, true).asList() +
                    getSimpleCodecInfoList(context, false).asList()

            for (info in codecSimpleInfoList) {
                appendLine("\n$info")
                getDetailedCodecInfo(context, info.codecId, info.codecName, logToLogcat = false)
                    .forEach { appendLine(it) }
            }

            appendLine("\n\n${context.labelString(R.string.drm_list)}")
            getSimpleDrmInfoList(context).forEach { infoItem ->
                appendLine("\n$infoItem")
                val drmVendor = DrmVendor.getFromUuid(infoItem.drmUuid)
                getDetailedDrmInfo(context, infoItem.drmUuid, drmVendor, logToLogcat = false)
                    .forEach { appendLine(it) }
            }
        }
    }

suspend fun getSelectedItemInfoString(
    context: Context,
    item: SimpleInfo,
    propertyList: ObjectList<DetailsProperty>? = null,
): String =
    when (item) {
        is CodecSimpleInfo ->
            getSelectedCodecInfoString(context, item.codecId, item.codecName, propertyList)
        is DrmSimpleInfo ->
            getSelectedDrmInfoString(context, item.drmName, item.drmUuid, propertyList)
    }

fun getSelectedItemTitle(context: Context, item: SimpleInfo): String =
    when (item) {
        is CodecSimpleInfo -> context.titleWithName(R.string.codec_details, item.codecName)
        is DrmSimpleInfo -> context.titleWithName(R.string.drm_details, item.drmName)
    }

suspend fun getSelectedCodecInfoString(
    context: Context,
    codecId: String,
    codecName: String,
    propertyList: ObjectList<DetailsProperty>? = null,
): String = buildString {
    appendLine("${context.titleWithName(R.string.codec_details, codecName)}\n")
    val properties =
        if (propertyList != null && isDetailedCodecInfoComplete(codecId, codecName)) {
            propertyList
        } else {
            getDetailedCodecInfo(context, codecId, codecName, logToLogcat = false)
        }
    properties.forEach { appendLine(it) }
}

suspend fun getSelectedDrmInfoString(
    context: Context,
    drmName: String,
    drmUuid: UUID,
    propertyList: ObjectList<DetailsProperty>? = null,
): String = buildString {
    appendLine("${context.titleWithName(R.string.drm_details, drmName)}\n")
    val properties =
        propertyList
            ?: getDetailedDrmInfo(
                context,
                drmUuid,
                DrmVendor.getFromUuid(drmUuid),
                logToLogcat = false,
            )
    properties.forEach { appendLine(it) }
}

suspend fun getDeviceInfoString(context: Context): String = buildString {
    appendLine("${context.labelString(R.string.device_info)}\n")
    getDeviceInfoCapabilities(context).forEach { appendLine(it) }
}

private fun Context.labelString(@StringRes labelRes: Int): String =
    getString(R.string.export_label_format, getString(labelRes))

private fun Context.titleWithName(@StringRes titleRes: Int, name: String): String =
    getString(R.string.export_title_with_name_format, getString(titleRes), name)

fun Context.sharePlainText(textToShare: String, title: String, chooserTitle: CharSequence? = null) {
    if (textToShare.isEmpty()) return
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textToShare)
            putExtra(Intent.EXTRA_TITLE, title)
        }
    startActivity(Intent.createChooser(shareIntent, chooserTitle))
}
