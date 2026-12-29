package com.parseus.codecinfo.utils

import android.net.Uri
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.parseus.codecinfo.data.ReceivedWearExport
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class WearExportListenerService : WearableListenerService() {

    private data class PendingTransfer(
        val tempFile: File,
        val fileName: String,
    )

    private val pendingTransfers = ConcurrentHashMap<ChannelClient.Channel, PendingTransfer>()

    override fun onChannelOpened(channel: ChannelClient.Channel) {
        val channelClient = Wearable.getChannelClient(this)
        if (!channel.path.startsWith(WEAR_EXPORT_CHANNEL_PREFIX)) {
            channelClient.close(channel)
            return
        }

        val rawName = channel.path.removePrefix(WEAR_EXPORT_CHANNEL_PREFIX)
        val safeName = sanitizeWearExportFileName(rawName)
        if (safeName == null) {
            channelClient.close(channel)
            return
        }

        val exportDir = WearExportStore.getExportDir(this)
        val tempFile = File(exportDir, "$safeName.${System.nanoTime()}.tmp")
        pendingTransfers[channel] = PendingTransfer(tempFile = tempFile, fileName = safeName)
        WearExportStore.cleanupOrphanedTempFiles(this, activeTempFiles())

        channelClient.receiveFile(channel, Uri.fromFile(tempFile), false).addOnFailureListener {
            pendingTransfers.remove(channel)
            tempFile.delete()
            channelClient.close(channel)
        }
    }

    override fun onInputClosed(
        channel: ChannelClient.Channel,
        closeReason: Int,
        appSpecificErrorCode: Int,
    ) {
        val transfer = pendingTransfers.remove(channel)
        val channelClient = Wearable.getChannelClient(this)
        if (transfer == null) {
            channelClient.close(channel)
            return
        }

        try {
            val tempFile = transfer.tempFile
            val length = if (tempFile.exists()) tempFile.length() else 0L
            if (
                closeReason != ChannelClient.ChannelCallback.CLOSE_REASON_NORMAL ||
                    length <= 0L ||
                    length > MAX_WEAR_EXPORT_BYTES
            ) {
                tempFile.delete()
                return
            }

            val batchDir = WearExportStore.createExportBatchDir(this)
            val finalFile = File(batchDir, transfer.fileName)
            val moved =
                tempFile.renameTo(finalFile) ||
                    run {
                        try {
                            tempFile.copyTo(finalFile, overwrite = true)
                            tempFile.delete()
                            true
                        } catch (_: Exception) {
                            tempFile.delete()
                            false
                        }
                    }
            if (!moved) {
                batchDir.delete()
                return
            }

            val export =
                ReceivedWearExport(
                    filePath = finalFile.absolutePath,
                    fileName = finalFile.name,
                    mimeType = mimeTypeForExportFileName(finalFile.name),
                )
            WearExportStore.publishReceivedExport(export)
            showWearExportNotification(this, export)
        } finally {
            WearExportStore.cleanupOrphanedTempFiles(this, activeTempFiles())
            channelClient.close(channel)
        }
    }

    override fun onChannelClosed(
        channel: ChannelClient.Channel,
        closeReason: Int,
        appSpecificErrorCode: Int,
    ) {
        val transfer = pendingTransfers.remove(channel)
        transfer?.tempFile?.delete()
        WearExportStore.cleanupOrphanedTempFiles(this, activeTempFiles())
    }

    private fun activeTempFiles(): Set<File> =
        pendingTransfers.values.mapTo(HashSet()) { it.tempFile }
}
