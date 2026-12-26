package com.parseus.codecinfo.utils

import android.content.Context
import com.parseus.codecinfo.data.ReceivedWearExport
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val WEAR_EXPORTS_DIR = "wear_exports"

object WearExportStore {
    private val _pendingExport = MutableStateFlow<ReceivedWearExport?>(null)
    val pendingExport: StateFlow<ReceivedWearExport?> = _pendingExport.asStateFlow()

    private val activeWindows = ArrayList<String>()
    private val _activeWindowId = MutableStateFlow<String?>(null)
    val activeWindowId: StateFlow<String?> = _activeWindowId.asStateFlow()

    @Synchronized
    fun markWindowActive(windowId: String) {
        activeWindows.remove(windowId)
        activeWindows.add(windowId)
        _activeWindowId.value = windowId
    }

    @Synchronized
    fun unregisterWindow(windowId: String) {
        activeWindows.remove(windowId)
        _activeWindowId.value = activeWindows.lastOrNull()
    }

    fun getExportDir(context: Context): File =
        File(context.cacheDir, WEAR_EXPORTS_DIR).apply { mkdirs() }

    fun publishReceivedExport(export: ReceivedWearExport) {
        _pendingExport.value = export
    }

    fun loadPendingFromDisk(context: Context, preferredFileName: String? = null) {
        val dir = File(context.cacheDir, WEAR_EXPORTS_DIR)
        if (!dir.exists()) return

        val candidate =
            if (
                !preferredFileName.isNullOrBlank() &&
                    !preferredFileName.contains("..") &&
                    !preferredFileName.contains('/') &&
                    !preferredFileName.contains('\\')
            ) {
                File(dir, preferredFileName).takeIf { it.isFile && !it.name.endsWith(".tmp") }
            } else {
                null
            }
                ?: dir.listFiles()
                    ?.filter { it.isFile && !it.name.endsWith(".tmp") }
                    ?.maxByOrNull { it.lastModified() }

        if (candidate != null) {
            val mimeType =
                when (candidate.extension.lowercase()) {
                    "json" -> "application/json"
                    "md" -> "text/markdown"
                    else -> "text/plain"
                }
            _pendingExport.value =
                ReceivedWearExport(
                    filePath = candidate.absolutePath,
                    fileName = candidate.name,
                    mimeType = mimeType,
                )
        }
    }

    fun clearPendingExport(context: Context) {
        val current = _pendingExport.value
        _pendingExport.value = null
        if (current != null) {
            try {
                File(current.filePath).delete()
            } catch (_: Exception) {}
        }
        val dir = File(context.cacheDir, WEAR_EXPORTS_DIR)
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                if (!file.name.endsWith(".tmp")) {
                    file.delete()
                }
            }
        }
    }
}
