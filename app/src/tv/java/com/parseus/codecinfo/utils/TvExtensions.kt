package com.parseus.codecinfo.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import com.parseus.codecinfo.R

suspend fun Context.copyToClipboard(label: String, text: String, snackbarHostState: SnackbarHostState) {
    val clipboard = getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)

    if (Build.VERSION.SDK_INT < 33) {
        snackbarHostState.showSnackbar(
            message = getString(R.string.copied_to_clipboard)
        )
    }
}

private var isFireTvResult: Boolean? = null

fun Context.isFireTv(): Boolean {
    isFireTvResult?.let { return it }

    val isFireTv = packageManager.hasSystemFeature(AMAZON_FEATURE_FIRE_TV)
    isFireTvResult = isFireTv
    return isFireTv
}