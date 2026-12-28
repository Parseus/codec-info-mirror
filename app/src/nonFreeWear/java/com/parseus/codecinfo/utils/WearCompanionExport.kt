package com.parseus.codecinfo.utils

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import com.parseus.codecinfo.data.ExportPayload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal fun Context.isPlayServicesAvailable(): Boolean =
    GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(this) ==
        ConnectionResult.SUCCESS

private suspend fun Context.findBestPhoneExportNode(): Node? {
    if (!isPlayServicesAvailable()) return null
    val capabilityInfo =
        Wearable.getCapabilityClient(this)
            .getCapability(CAPABILITY_EXPORT_RECEIVER, CapabilityClient.FILTER_REACHABLE)
            .await()
    return capabilityInfo.nodes.firstOrNull { it.isNearby } ?: capabilityInfo.nodes.firstOrNull()
}

suspend fun Context.isPhoneExportAvailable(): Boolean =
    withContext(Dispatchers.IO) {
        try {
            findBestPhoneExportNode() != null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

suspend fun Context.sendExportToPhone(payload: ExportPayload): Boolean =
    withContext(Dispatchers.IO) {
        val bytes = payload.content.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size.toLong() > MAX_WEAR_EXPORT_BYTES) {
            return@withContext false
        }
        try {
            val node = findBestPhoneExportNode() ?: return@withContext false
            val channelClient = Wearable.getChannelClient(this@sendExportToPhone)
            val channel =
                channelClient
                    .openChannel(
                        node.id,
                        "$WEAR_EXPORT_CHANNEL_PREFIX${payload.fileName}",
                    )
                    .await()
            try {
                val outputStream = channelClient.getOutputStream(channel).await()
                outputStream.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                }
                true
            } finally {
                withContext(NonCancellable) {
                    try {
                        channelClient.close(channel).await()
                    } catch (_: Exception) {}
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
