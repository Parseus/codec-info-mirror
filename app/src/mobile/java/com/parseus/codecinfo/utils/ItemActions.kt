package com.parseus.codecinfo.utils

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun copyName(context: Context, item: SimpleInfo, snackbarHostState: SnackbarHostState) {
    val name = when (item) {
        is CodecSimpleInfo -> item.codecName
        is DrmSimpleInfo -> item.drmName
    }
    context.copyToClipboard(context.getString(R.string.app_name), name, snackbarHostState)
}

fun copyDetails(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: SimpleInfo,
    snackbarHostState: SnackbarHostState
) {
    lifecycleOwner.lifecycleScope.launch {
        val details = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
            }
        }
        context.copyToClipboard(context.getString(R.string.app_name), details, snackbarHostState)
    }
}

fun shareItem(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: SimpleInfo,
    onShare: (text: String, title: String) -> Unit
) {
    lifecycleOwner.lifecycleScope.launch {
        val textToShare = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
            }
        }
        val title = when (item) {
            is CodecSimpleInfo -> "${context.getString(R.string.codec_details)}: ${item.codecName}"
            is DrmSimpleInfo -> "${context.getString(R.string.drm_details)}: ${item.drmName}"
        }
        onShare(textToShare, title)
    }
}
