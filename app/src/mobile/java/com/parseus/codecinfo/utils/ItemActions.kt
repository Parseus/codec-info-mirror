package com.parseus.codecinfo.utils

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.SimpleInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun copyName(context: Context, item: SimpleInfo, snackbarHostState: SnackbarHostState) {
    context.copyToClipboard(
        context.getString(R.string.app_name),
        item.displayName,
        snackbarHostState,
    )
}

suspend fun copyPropertyValue(
    context: Context,
    property: DetailsProperty,
    snackbarHostState: SnackbarHostState,
) {
    context.copyToClipboard(property.name, property.value, snackbarHostState)
}

suspend fun copyPropertyFull(
    context: Context,
    property: DetailsProperty,
    snackbarHostState: SnackbarHostState,
) {
    context.copyToClipboard(property.name, property.toString(), snackbarHostState)
}

fun copyDetails(
    context: Context,
    scope: CoroutineScope,
    item: SimpleInfo,
    snackbarHostState: SnackbarHostState,
) {
    scope.launch {
        val details =
            withContext(Dispatchers.IO) {
                getSelectedItemInfoString(context, item)
            }
        context.copyToClipboard(context.getString(R.string.app_name), details, snackbarHostState)
    }
}

fun shareItem(
    context: Context,
    scope: CoroutineScope,
    item: SimpleInfo,
    onShare: (text: String, title: String) -> Unit,
) {
    scope.launch {
        val textToShare =
            withContext(Dispatchers.IO) {
                getSelectedItemInfoString(context, item)
            }
        onShare(textToShare, getSelectedItemTitle(context, item))
    }
}
