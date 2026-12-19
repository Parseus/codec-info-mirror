package com.parseus.codecinfo.utils

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.SimpleInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun copyName(context: Context, item: SimpleInfo, snackbarHostState: SnackbarHostState) {
    context.copyToClipboard(context.getString(R.string.app_name), item.displayName, snackbarHostState)
}

fun copyDetails(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: SimpleInfo,
    snackbarHostState: SnackbarHostState
) {
    lifecycleOwner.lifecycleScope.launch {
        val details = withContext(Dispatchers.IO) {
            getSelectedItemInfoString(context, item)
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
            getSelectedItemInfoString(context, item)
        }
        onShare(textToShare, getSelectedItemTitle(context, item))
    }
}
