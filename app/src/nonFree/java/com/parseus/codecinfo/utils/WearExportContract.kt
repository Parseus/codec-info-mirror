package com.parseus.codecinfo.utils

const val CAPABILITY_EXPORT_RECEIVER = "codecinfo_export_receiver"
const val CAPABILITY_WEAR_APP = "codecinfo_wear_app"
const val WEAR_EXPORT_CHANNEL_PREFIX = "/export/"
const val MAX_WEAR_EXPORT_BYTES = 10L * 1024L * 1024L

private val ALLOWED_EXTENSIONS = setOf("txt", "json", "md")
private val UNSAFE_WEAR_CHARS = Regex("[^a-zA-Z0-9._-]+")

fun sanitizeWearExportFileName(rawName: String): String? {
    if (
        rawName.isBlank() ||
            rawName.contains("..") ||
            rawName.contains('/') ||
            rawName.contains('\\')
    ) {
        return null
    }
    val cleaned = rawName.trim().replace(UNSAFE_WEAR_CHARS, "_").trim('_', '.')
    if (cleaned.isEmpty()) return null
    val ext = cleaned.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    if (ext !in ALLOWED_EXTENSIONS) return null
    return cleaned
}

fun mimeTypeForExportFileName(fileName: String): String =
    when (fileName.substringAfterLast('.', "").lowercase()) {
        "json" -> "application/json"
        "md" -> "text/markdown"
        else -> "text/plain"
    }
