package com.parseus.codecinfo.utils

import android.content.Context
import com.parseus.codecinfo.data.ReceivedWearExport
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val WEAR_EXPORTS_DIR = "wear_exports"
private const val ORPHAN_TEMP_MAX_AGE_MS = 30L * 60L * 1000L

object WearExportStore {
    private val batchSequence = AtomicLong(0L)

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

    fun createExportBatchDir(context: Context): File {
        val dirName =
            String.format(
                Locale.ROOT,
                "%016d_%06d",
                System.currentTimeMillis(),
                batchSequence.incrementAndGet(),
            )
        return File(getExportDir(context), dirName).apply { mkdirs() }
    }

    @Synchronized
    fun publishReceivedExport(export: ReceivedWearExport) {
        _pendingExport.value = export
    }

    fun cleanupOrphanedTempFiles(
        context: Context,
        activeTempFiles: Set<File> = emptySet(),
    ) {
        val dir = File(context.cacheDir, WEAR_EXPORTS_DIR)
        if (!dir.exists()) return

        val cutoff = System.currentTimeMillis() - ORPHAN_TEMP_MAX_AGE_MS
        dir.listFiles()?.forEach { entry ->
            when {
                entry.isFile && entry.name.endsWith(".tmp") -> {
                    if (entry !in activeTempFiles && entry.lastModified() < cutoff) {
                        entry.delete()
                    }
                }
                entry.isDirectory -> {
                    if (entry.listFiles().isNullOrEmpty() && entry.lastModified() < cutoff) {
                        entry.delete()
                    }
                }
            }
        }
    }

    @Synchronized
    fun loadPendingFromDisk(context: Context, preferredFileName: String? = null) {
        cleanupOrphanedTempFiles(context)
        _pendingExport.value = findPendingOnDisk(context, preferredFileName)
    }

    @Synchronized
    fun clearPendingExport(context: Context, filePath: String? = null) {
        val targetPath = filePath ?: _pendingExport.value?.filePath
        if (targetPath != null) {
            deleteExportFile(context, File(targetPath))
        }

        val current = _pendingExport.value
        if (targetPath == null || current == null || current.filePath == targetPath) {
            _pendingExport.value = findPendingOnDisk(context, preferredFileName = null)
        }
    }

    private fun deleteExportFile(context: Context, file: File) {
        try {
            file.delete()
            val exportDir = File(context.cacheDir, WEAR_EXPORTS_DIR)
            val parent = file.parentFile
            if (parent != null && parent != exportDir && parent.parentFile == exportDir) {
                parent.delete()
            }
        } catch (_: Exception) {}
    }

    private fun findPendingOnDisk(
        context: Context,
        preferredFileName: String?,
    ): ReceivedWearExport? {
        val dir = File(context.cacheDir, WEAR_EXPORTS_DIR)
        if (!dir.exists()) return null

        val exportFiles = collectExportFiles(dir)
        if (exportFiles.isEmpty()) return null

        val candidate =
            if (isSafePreferredFileName(preferredFileName)) {
                exportFiles.filter { it.name == preferredFileName }.maxWithOrNull(exportOrder)
            } else {
                null
            } ?: exportFiles.maxWithOrNull(exportOrder)

        return candidate?.let { file ->
            val mimeType =
                when (file.extension.lowercase()) {
                    "json" -> "application/json"
                    "md" -> "text/markdown"
                    else -> "text/plain"
                }
            ReceivedWearExport(
                filePath = file.absolutePath,
                fileName = file.name,
                mimeType = mimeType,
            )
        }
    }

    private fun collectExportFiles(dir: File): List<File> {
        val result = ArrayList<File>()
        dir.listFiles()?.forEach { entry ->
            when {
                entry.isFile && !entry.name.endsWith(".tmp") -> result.add(entry)
                entry.isDirectory -> {
                    entry.listFiles()?.forEach { nested ->
                        if (nested.isFile && !nested.name.endsWith(".tmp")) {
                            result.add(nested)
                        }
                    }
                }
            }
        }
        return result
    }

    private fun isSafePreferredFileName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        return !name.contains("..") && !name.contains('/') && !name.contains('\\')
    }

    private val exportOrder =
        compareBy<File>({ it.lastModified() }, { it.parentFile?.name.orEmpty() }, { it.name })
}
