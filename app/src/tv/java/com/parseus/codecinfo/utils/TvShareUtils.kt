package com.parseus.codecinfo.utils

import android.content.Context
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList

suspend fun getCodecAndDrmItemListString(context: Context): String = buildString {
    append(context.getString(R.string.codec_list)).append(":\n\n")

    // Use + to create a new list instead of addAll to avoid mutating the cache
    val allCodecs = getSimpleCodecInfoList(context, true).asList() + getSimpleCodecInfoList(context, false).asList()
    allCodecs.joinTo(this, separator = "\n", postfix = "\n")

    append("\n\n").append(context.getString(R.string.drm_list)).append(":\n\n")
    getSimpleDrmInfoList(context).joinToString(separator = "\n", postfix = "\n")
}