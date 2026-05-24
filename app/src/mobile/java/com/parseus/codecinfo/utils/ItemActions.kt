package com.parseus.codecinfo.utils

import android.content.Context
import android.view.View
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun copyName(context: Context, item: Any, anchorView: View? = null) {
    val name = when (item) {
        is CodecSimpleInfo -> item.codecName
        is DrmSimpleInfo -> item.drmName
        else -> return
    }
    context.copyToClipboard(context.getString(R.string.app_name), name, anchorView)
}

fun copyDetails(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: Any,
    anchorView: View? = null
) {
    lifecycleOwner.lifecycleScope.launch {
        val details = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
                else -> ""
            }
        }
        context.copyToClipboard(context.getString(R.string.app_name), details, anchorView)
    }
}

fun shareItem(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: Any,
    onShare: (text: String, title: String) -> Unit
) {
    lifecycleOwner.lifecycleScope.launch {
        val textToShare = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
                else -> ""
            }
        }
        val title = when (item) {
            is CodecSimpleInfo -> "${context.getString(R.string.codec_details)}: ${item.codecName}"
            is DrmSimpleInfo -> "${context.getString(R.string.drm_details)}: ${item.drmName}"
            else -> ""
        }
        onShare(textToShare, title)
    }
}
