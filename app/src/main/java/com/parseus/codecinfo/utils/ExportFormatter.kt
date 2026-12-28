package com.parseus.codecinfo.utils

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.collection.ObjectList
import androidx.core.content.FileProvider
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportPayload
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoComplete
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val EXPORT_CACHE_DIR = "export"
private const val EXPORT_FILE_MAX_AGE_MS = 60L * 60L * 1000L
private const val INLINE_TEXT_SHARE_LIMIT_BYTES = 128 * 1024
private val UNSAFE_FILE_NAME_CHARS = Regex("[^a-zA-Z0-9._-]+")
private val MULTI_UNDERSCORE = Regex("_+")

@OptIn(ExperimentalSerializationApi::class)
private val exportJson = Json {
    prettyPrint = true
    explicitNulls = false
}

@Serializable
private data class ExportReportDto(
    val schemaVersion: Int = 1,
    val appVersion: String?,
    val exportType: String,
    val device: DeviceMetadataDto,
    val codecs: List<CodecExportDto>? = null,
    val drms: List<DrmExportDto>? = null,
    val deviceCapabilities: List<ExportPropertyDto>? = null,
)

@Serializable
private data class DeviceMetadataDto(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
)

@Serializable
private data class CodecExportDto(
    val mimeType: String,
    val name: String,
    val isAudio: Boolean? = null,
    val isEncoder: Boolean? = null,
    val isHardwareAccelerated: Boolean? = null,
    val hasKnownProblem: Boolean? = null,
    val properties: List<ExportPropertyDto>? = null,
)

@Serializable
private data class DrmExportDto(
    val name: String,
    val uuid: String,
    val properties: List<ExportPropertyDto>? = null,
)

@Serializable
private data class ExportPropertyDto(
    val name: String,
    val value: String,
)

private fun ObjectList<DetailsProperty>.toExportProperties(): List<ExportPropertyDto> {
    val result = ArrayList<ExportPropertyDto>(size)
    forEach { property ->
        result.add(ExportPropertyDto(name = property.name, value = property.value))
    }
    return result
}

private fun deviceMetadata(): DeviceMetadataDto =
    DeviceMetadataDto(
        manufacturer = Build.MANUFACTURER,
        model = Build.MODEL,
        androidVersion = Build.VERSION.RELEASE,
        sdkInt = Build.VERSION.SDK_INT,
    )

internal suspend fun ExportScope.reportCodecs(context: Context): List<CodecSimpleInfo> =
    if (this is ExportScope.Selection) items.filterIsInstance<CodecSimpleInfo>()
    else getSimpleCodecInfoList(context, true).asList() +
        getSimpleCodecInfoList(context, false).asList()

internal suspend fun ExportScope.reportDrms(context: Context): List<DrmSimpleInfo> =
    if (this is ExportScope.Selection) items.filterIsInstance<DrmSimpleInfo>()
    else getSimpleDrmInfoList(context).asList()

private fun getScopeTitle(context: Context, scope: ExportScope): String =
    when (scope) {
        is ExportScope.CurrentList ->
            context.getString(if (scope.isDrm) R.string.drm_list else R.string.codec_list)
        ExportScope.CodecAndDrmList -> context.getString(R.string.codec_drm_all_info)
        is ExportScope.Selection ->
            context.resources.getQuantityString(
                R.plurals.export_selection,
                scope.items.size,
                scope.items.size,
            )
        ExportScope.AllInfo -> context.getString(R.string.codec_drm_all_info)
        is ExportScope.CodecDetails ->
            context.getString(
                R.string.export_title_with_name_format,
                context.getString(R.string.codec_details),
                scope.codecName,
            )
        is ExportScope.DrmDetails ->
            context.getString(
                R.string.export_title_with_name_format,
                context.getString(R.string.drm_details),
                scope.drmName,
            )
        ExportScope.DeviceInfo -> context.getString(R.string.device_info)
    }

fun getScopeShortLabel(context: Context, scope: ExportScope): String =
    when (scope) {
        is ExportScope.CurrentList ->
            context.getString(if (scope.isDrm) R.string.drm_list else R.string.codec_list)
        ExportScope.CodecAndDrmList -> getCodecAndDrmListTitle(context)
        is ExportScope.Selection ->
            context.resources.getQuantityString(
                R.plurals.export_selection,
                scope.items.size,
                scope.items.size,
            )
        ExportScope.AllInfo -> context.getString(R.string.codec_drm_all_info)
        is ExportScope.CodecDetails -> scope.codecName
        is ExportScope.DrmDetails -> scope.drmName
        ExportScope.DeviceInfo -> context.getString(R.string.device_info)
    }

private fun sanitizeSegment(raw: String): String =
    raw.trim()
        .replace(UNSAFE_FILE_NAME_CHARS, "_")
        .replace(MULTI_UNDERSCORE, "_")
        .trim('_', '.')
        .ifEmpty { "export" }

fun buildExportFileName(scope: ExportScope, format: ExportFormat): String {
    val model = sanitizeSegment(Build.MODEL).lowercase(Locale.ROOT)
    val base =
        when (scope) {
            is ExportScope.CurrentList -> if (scope.isDrm) "drms_$model" else "codecs_$model"
            ExportScope.CodecAndDrmList -> "list_$model"
            is ExportScope.Selection -> "selection_$model"
            ExportScope.AllInfo -> "all_$model"
            is ExportScope.CodecDetails -> sanitizeSegment(scope.codecName)
            is ExportScope.DrmDetails -> sanitizeSegment(scope.drmName)
            ExportScope.DeviceInfo -> "device_info_$model"
        }
    return "codecinfo_${base}.${format.extension}"
}

suspend fun buildExportPayload(
    context: Context,
    scope: ExportScope,
    format: ExportFormat,
    cachedProperties: ObjectList<DetailsProperty>? = null,
): ExportPayload =
    withContext(Dispatchers.IO) {
        val title = getScopeTitle(context, scope)
        val fileName = buildExportFileName(scope, format)
        val content =
            when (format) {
                ExportFormat.TXT -> buildTxtContent(context, scope, cachedProperties)
                ExportFormat.JSON -> buildJsonContent(context, scope, cachedProperties)
                ExportFormat.MARKDOWN -> buildMarkdownContent(context, scope, cachedProperties)
            }
        ExportPayload(
            content = content,
            title = title,
            fileName = fileName,
            format = format,
        )
    }

private suspend fun resolveCodecProperties(
    context: Context,
    codecId: String,
    codecName: String,
    cachedProperties: ObjectList<DetailsProperty>?,
): ObjectList<DetailsProperty> =
    if (cachedProperties != null && isDetailedCodecInfoComplete(codecId, codecName)) {
        cachedProperties
    } else {
        getDetailedCodecInfo(context, codecId, codecName, logToLogcat = false)
    }

private fun resolveDrmProperties(
    context: Context,
    drmUuid: java.util.UUID,
    cachedProperties: ObjectList<DetailsProperty>?,
): ObjectList<DetailsProperty> =
    cachedProperties
        ?: getDetailedDrmInfo(context, drmUuid, DrmVendor.getFromUuid(drmUuid), logToLogcat = false)

private suspend fun buildTxtContent(
    context: Context,
    scope: ExportScope,
    cachedProperties: ObjectList<DetailsProperty>?,
): String =
    when (scope) {
        is ExportScope.CurrentList -> getItemListString(context, scope.isDrm)
        ExportScope.CodecAndDrmList -> getCodecAndDrmItemListString(context)
        is ExportScope.Selection ->
            scope.items.map { getSelectedItemInfoString(context, it) }.joinToString("\n\n")
        ExportScope.AllInfo -> getAllInfoString(context)
        is ExportScope.CodecDetails ->
            getSelectedCodecInfoString(context, scope.codecId, scope.codecName, cachedProperties)
        is ExportScope.DrmDetails ->
            getSelectedDrmInfoString(context, scope.drmName, scope.drmUuid, cachedProperties)
        ExportScope.DeviceInfo -> getDeviceInfoString(context)
    }

private fun CodecSimpleInfo.toDto(properties: List<ExportPropertyDto>? = null): CodecExportDto =
    CodecExportDto(
        mimeType = codecId,
        name = codecName,
        isAudio = isAudio,
        isEncoder = isEncoder,
        isHardwareAccelerated = isHardwareAccelereated,
        hasKnownProblem = hasKnownProblem,
        properties = properties,
    )

private fun DrmSimpleInfo.toDto(properties: List<ExportPropertyDto>? = null): DrmExportDto =
    DrmExportDto(
        name = drmName,
        uuid = drmUuid.toString(),
        properties = properties,
    )

private suspend fun buildJsonContent(
    context: Context,
    scope: ExportScope,
    cachedProperties: ObjectList<DetailsProperty>?,
): String {
    val appVersion = context.getAppVersionString()
    val device = deviceMetadata()
    val report =
        when (scope) {
            is ExportScope.CurrentList -> {
                if (scope.isDrm) {
                    val drms = getSimpleDrmInfoList(context).asList().map { it.toDto() }
                    ExportReportDto(
                        appVersion = appVersion,
                        exportType = "drm_list",
                        device = device,
                        drms = drms,
                    )
                } else {
                    val codecs =
                        (getSimpleCodecInfoList(context, true).asList() +
                                getSimpleCodecInfoList(context, false).asList())
                            .map { it.toDto() }
                    ExportReportDto(
                        appVersion = appVersion,
                        exportType = "codec_list",
                        device = device,
                        codecs = codecs,
                    )
                }
            }
            ExportScope.CodecAndDrmList -> {
                val codecs =
                    (getSimpleCodecInfoList(context, true).asList() +
                            getSimpleCodecInfoList(context, false).asList())
                        .map { it.toDto() }
                val drms = getSimpleDrmInfoList(context).asList().map { it.toDto() }
                ExportReportDto(
                    appVersion = appVersion,
                    exportType = "codec_and_drm_list",
                    device = device,
                    codecs = codecs,
                    drms = drms,
                )
            }
            ExportScope.AllInfo, is ExportScope.Selection -> {
                val simpleCodecs = scope.reportCodecs(context)
                val codecs = simpleCodecs.map { info ->
                    val props =
                        getDetailedCodecInfo(
                            context,
                            info.codecId,
                            info.codecName,
                            logToLogcat = false,
                        )
                    info.toDto(props.toExportProperties())
                }
                val drms =
                    scope.reportDrms(context).map { info ->
                        val vendor = DrmVendor.getFromUuid(info.drmUuid)
                        val props =
                            getDetailedDrmInfo(context, info.drmUuid, vendor, logToLogcat = false)
                        info.toDto(props.toExportProperties())
                    }
                ExportReportDto(
                    appVersion = appVersion,
                    exportType = if (scope is ExportScope.Selection) "selection" else "all_info",
                    device = device,
                    codecs = codecs,
                    drms = drms,
                )
            }
            is ExportScope.CodecDetails -> {
                val props =
                    resolveCodecProperties(
                        context,
                        scope.codecId,
                        scope.codecName,
                        cachedProperties,
                    )
                ExportReportDto(
                    appVersion = appVersion,
                    exportType = "codec_details",
                    device = device,
                    codecs =
                        listOf(
                            CodecExportDto(
                                mimeType = scope.codecId,
                                name = scope.codecName,
                                properties = props.toExportProperties(),
                            )
                        ),
                )
            }
            is ExportScope.DrmDetails -> {
                val props = resolveDrmProperties(context, scope.drmUuid, cachedProperties)
                ExportReportDto(
                    appVersion = appVersion,
                    exportType = "drm_details",
                    device = device,
                    drms =
                        listOf(
                            DrmExportDto(
                                name = scope.drmName,
                                uuid = scope.drmUuid.toString(),
                                properties = props.toExportProperties(),
                            )
                        ),
                )
            }
            ExportScope.DeviceInfo -> {
                val props = getDeviceInfoCapabilities(context)
                ExportReportDto(
                    appVersion = appVersion,
                    exportType = "device_info",
                    device = device,
                    deviceCapabilities = props.toExportProperties(),
                )
            }
        }
    return exportJson.encodeToString(report)
}

private fun getCodecAndDrmListTitle(context: Context): String =
    context.getString(
        R.string.export_codec_and_drm_list_format,
        context.getString(R.string.codec_list),
        context.getString(R.string.drm_list),
    )

private fun markdownLabel(context: Context, label: String): String =
    "**${context.getString(R.string.export_label_format, label)}**"

private fun StringBuilder.appendMarkdownProperty(context: Context, property: DetailsProperty) {
    val lines = property.value.lines().filter { it.isNotBlank() }
    if (lines.size <= 1) {
        appendLine("- ${markdownLabel(context, property.name)} ${property.value}")
    } else {
        appendLine("- ${markdownLabel(context, property.name)}")
        for (line in lines) {
            appendLine("  - $line")
        }
    }
}

private suspend fun buildMarkdownContent(
    context: Context,
    scope: ExportScope,
    cachedProperties: ObjectList<DetailsProperty>?,
): String = buildString {
    val deviceSummary =
        context.getString(
            R.string.export_device_summary,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT.toString(),
        )
    val deviceLine =
        "${markdownLabel(context, context.getString(R.string.export_device))} $deviceSummary"
    when (scope) {
        is ExportScope.CurrentList -> {
            appendLine("# ${getScopeTitle(context, scope)}")
            appendLine()
            appendLine(deviceLine)
            appendLine()
            if (scope.isDrm) {
                getSimpleDrmInfoList(context).forEach { drm ->
                    appendLine("- **${drm.drmName}** (`${drm.drmUuid}`)")
                }
            } else {
                val codecs =
                    getSimpleCodecInfoList(context, true).asList() +
                        getSimpleCodecInfoList(context, false).asList()
                for (codec in codecs) {
                    appendLine("- `${codec.codecId}` (${codec.codecName})")
                }
            }
        }
        ExportScope.CodecAndDrmList -> {
            appendLine("# ${getCodecAndDrmListTitle(context)}")
            appendLine()
            appendLine(deviceLine)
            appendLine()
            appendLine("## ${context.getString(R.string.codec_list)}")
            appendLine()
            val codecs =
                getSimpleCodecInfoList(context, true).asList() +
                    getSimpleCodecInfoList(context, false).asList()
            for (codec in codecs) {
                appendLine("- `${codec.codecId}` (${codec.codecName})")
            }
            appendLine()
            appendLine("## ${context.getString(R.string.drm_list)}")
            appendLine()
            getSimpleDrmInfoList(context).forEach { drm ->
                appendLine("- **${drm.drmName}** (`${drm.drmUuid}`)")
            }
        }
        ExportScope.AllInfo, is ExportScope.Selection -> {
            appendLine("# ${getScopeShortLabel(context, scope)}")
            appendLine()
            appendLine(deviceLine)
            appendLine()
            appendLine("## ${context.getString(R.string.codec_list)}")
            val codecs = scope.reportCodecs(context)
            for (codec in codecs) {
                appendLine()
                appendLine("### `${codec.codecId}` (${codec.codecName})")
                appendLine()
                getDetailedCodecInfo(context, codec.codecId, codec.codecName, logToLogcat = false)
                    .forEach { appendMarkdownProperty(context, it) }
            }
            appendLine()
            appendLine("## ${context.getString(R.string.drm_list)}")
            scope.reportDrms(context).forEach { drm ->
                appendLine()
                appendLine("### ${drm.drmName} (`${drm.drmUuid}`)")
                appendLine()
                val vendor = DrmVendor.getFromUuid(drm.drmUuid)
                getDetailedDrmInfo(context, drm.drmUuid, vendor, logToLogcat = false).forEach {
                    appendMarkdownProperty(context, it)
                }
            }
        }
        is ExportScope.CodecDetails -> {
            appendLine("# ${getScopeTitle(context, scope)}")
            appendLine()
            appendLine(
                "- ${markdownLabel(context, context.getString(R.string.codec_mime_type))} `${scope.codecId}`"
            )
            appendLine("- $deviceLine")
            appendLine()
            resolveCodecProperties(context, scope.codecId, scope.codecName, cachedProperties)
                .forEach { appendMarkdownProperty(context, it) }
        }
        is ExportScope.DrmDetails -> {
            appendLine("# ${getScopeTitle(context, scope)}")
            appendLine()
            appendLine(
                "- ${markdownLabel(context, context.getString(R.string.drm_property_uuid))} `${scope.drmUuid}`"
            )
            appendLine("- $deviceLine")
            appendLine()
            resolveDrmProperties(context, scope.drmUuid, cachedProperties).forEach {
                appendMarkdownProperty(context, it)
            }
        }
        ExportScope.DeviceInfo -> {
            appendLine("# ${context.getString(R.string.device_info)}")
            appendLine()
            appendLine(deviceLine)
            appendLine()
            getDeviceInfoCapabilities(context).forEach { appendMarkdownProperty(context, it) }
        }
    }
}

private fun prepareExportCacheDir(context: Context): File {
    val exportDir = File(context.cacheDir, EXPORT_CACHE_DIR).apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - EXPORT_FILE_MAX_AGE_MS
    exportDir.listFiles()?.forEach { file ->
        if (file.lastModified() < cutoff) {
            file.delete()
        }
    }
    return exportDir
}

suspend fun writeExportToCacheFile(
    context: Context,
    fileName: String,
    content: String,
): Uri =
    withContext(Dispatchers.IO) {
        val exportDir = prepareExportCacheDir(context)
        val safeFileName = sanitizeSegment(fileName)
        val outputFile = File(exportDir, safeFileName)
        outputFile.writeText(content, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outputFile)
    }

suspend fun stageFileForShare(
    context: Context,
    sourceFile: File,
    fileName: String,
): File? =
    withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.isFile) return@withContext null
            val exportDir = prepareExportCacheDir(context)
            val safeFileName = sanitizeSegment(fileName)
            val outputFile = File(exportDir, safeFileName)
            sourceFile.copyTo(outputFile, overwrite = true)
            outputFile
        } catch (_: Exception) {
            null
        }
    }

fun createSafDocumentIntent(fileName: String, mimeType: String): Intent =
    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = mimeType
        putExtra(Intent.EXTRA_TITLE, fileName)
    }

suspend fun writeContentToUri(context: Context, uri: Uri, content: String): Boolean =
    withContext(Dispatchers.IO) {
        try {
            val stream =
                context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            stream.use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
                output.flush()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

suspend fun copyFileToUri(context: Context, sourceFile: File, targetUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.exists()) return@withContext false
            val stream =
                context.contentResolver.openOutputStream(targetUri, "wt")
                    ?: return@withContext false
            stream.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
                output.flush()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

suspend fun buildShareIntent(
    context: Context,
    payload: ExportPayload,
    shareIconClipData: ClipData? = null,
): Intent {
    val shouldAttachFile =
        payload.format != ExportFormat.TXT ||
            payload.content.toByteArray(Charsets.UTF_8).size > INLINE_TEXT_SHARE_LIMIT_BYTES

    return if (shouldAttachFile) {
        val uri = writeExportToCacheFile(context, payload.fileName, payload.content)
        Intent(Intent.ACTION_SEND).apply {
            type = payload.format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, payload.title)
            putExtra(Intent.EXTRA_SUBJECT, payload.title)
            clipData = ClipData.newUri(context.contentResolver, payload.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, payload.content)
            putExtra(Intent.EXTRA_TITLE, payload.title)
            if (shareIconClipData != null) {
                clipData = shareIconClipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}

fun buildFileShareIntent(
    context: Context,
    file: File,
    mimeType: String,
    title: String,
): Intent {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, title)
        putExtra(Intent.EXTRA_SUBJECT, title)
        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

fun Context.launchShareChooser(
    shareIntent: Intent,
    chooserTitle: CharSequence? = null,
    configureChooser: (Intent) -> Unit = {},
): Boolean {
    if (!hasRealActivityHandler(shareIntent)) {
        return false
    }
    val chooserIntent =
        Intent.createChooser(shareIntent, chooserTitle).apply {
            if ((shareIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            configureChooser(this)
        }
    return try {
        startActivity(chooserIntent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
