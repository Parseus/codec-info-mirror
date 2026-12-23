package com.parseus.codecinfo.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.concurrent.futures.await
import androidx.wear.remote.interactions.RemoteActivityHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val OPEN_ON_PHONE_TIMEOUT_MS = 5_000L

suspend fun Context.openUrlOnPhone(uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
        try {
            if (!isPlayServicesAvailable()) return@withContext false
            // Without a receiver on the other side, the legacy broadcast may never complete.
            withTimeoutOrNull(OPEN_ON_PHONE_TIMEOUT_MS) {
                val helper = RemoteActivityHelper(applicationContext, Dispatchers.IO.asExecutor())
                when (helper.availabilityStatus.first()) {
                    RemoteActivityHelper.STATUS_UNAVAILABLE,
                    RemoteActivityHelper.STATUS_TEMPORARILY_UNAVAILABLE -> false
                    // STATUS_UNKNOWN is returned by older watches, so it's still worth trying.
                    else -> {
                        helper
                            .startRemoteActivity(
                                Intent(Intent.ACTION_VIEW, uri)
                                    .addCategory(Intent.CATEGORY_BROWSABLE)
                            )
                            .await()
                        true
                    }
                }
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
