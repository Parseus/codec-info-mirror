package com.parseus.codecinfo.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.print.PrintManager
import java.util.UUID

// Must match the values in res/xml/shortcuts.xml (both mobile and mobileDebug).
const val ACTION_OPEN_SEARCH = "com.parseus.codecinfo.ACTION_OPEN_SEARCH"
const val ACTION_OPEN_DEVICE_INFO = "com.parseus.codecinfo.ACTION_OPEN_DEVICE_INFO"
const val ACTION_OPEN_DEVICE_ISSUES = "com.parseus.codecinfo.ACTION_OPEN_DEVICE_ISSUES"
const val ACTION_OPEN_TAB = "com.parseus.codecinfo.ACTION_OPEN_TAB"
const val EXTRA_TAB_POSITION = "extra_tab_position"

const val ACTION_OPEN_CODEC = "com.parseus.codecinfo.ACTION_OPEN_CODEC"
const val EXTRA_CODEC_ID = "extra_codec_id"
const val EXTRA_CODEC_NAME = "extra_codec_name"
const val EXTRA_CODEC_IS_AUDIO = "extra_codec_is_audio"

const val ACTION_OPEN_DRM = "com.parseus.codecinfo.ACTION_OPEN_DRM"
const val EXTRA_DRM_UUID = "extra_drm_uuid"

fun parseUuidOrNull(raw: String?): UUID? =
    raw?.takeIf { it.isNotBlank() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }

fun createOpenCodecIntent(
    context: Context,
    targetActivity: Class<out Activity>,
    codecId: String,
    codecName: String,
    isAudio: Boolean,
): Intent =
    Intent(context, targetActivity)
        .setAction(ACTION_OPEN_CODEC)
        .putExtra(EXTRA_CODEC_ID, codecId)
        .putExtra(EXTRA_CODEC_NAME, codecName)
        .putExtra(EXTRA_CODEC_IS_AUDIO, isAudio)

fun createOpenDrmIntent(
    context: Context,
    targetActivity: Class<out Activity>,
    drmUuid: UUID,
): Intent =
    Intent(context, targetActivity)
        .setAction(ACTION_OPEN_DRM)
        .putExtra(EXTRA_DRM_UUID, drmUuid.toString())

fun createOpenTabIntent(
    context: Context,
    targetActivity: Class<out Activity>,
    tabPosition: Int,
): Intent =
    Intent(context, targetActivity)
        .setAction(ACTION_OPEN_TAB)
        .putExtra(EXTRA_TAB_POSITION, tabPosition)

private val STUB_PACKAGES =
    setOf(
        "com.android.tv.frameworkpackagestubs",
        "com.google.android.tv.frameworkpackagestubs",
        "com.android.fallback",
    )

fun isStubPackage(packageName: String?): Boolean =
    packageName == null ||
        packageName in STUB_PACKAGES ||
        packageName.endsWith(".frameworkpackagestubs")

fun Context.queryRealActivityHandlers(intent: Intent): List<ResolveInfo> {
    val flags = PackageManager.MATCH_DEFAULT_ONLY
    val resolved =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(flags.toLong()),
            )
        } else {
            @Suppress("DEPRECATION") packageManager.queryIntentActivities(intent, flags)
        }
    return resolved.filter { info ->
        val activityInfo = info.activityInfo ?: return@filter false
        activityInfo.enabled && activityInfo.exported && !isStubPackage(activityInfo.packageName)
    }
}

fun Context.hasRealActivityHandler(intent: Intent): Boolean =
    queryRealActivityHandlers(intent).isNotEmpty()

fun Context.isSafCreateDocumentAvailable(): Boolean {
    val intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
        }
    return hasRealActivityHandler(intent)
}

fun Context.isShareIntentAvailable(mimeType: String = "text/plain"): Boolean {
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
        }
    return hasRealActivityHandler(intent)
}

fun Context.isPrintingSupported(): Boolean =
    packageManager.hasSystemFeature(PackageManager.FEATURE_PRINTING) &&
        getSystemService(PrintManager::class.java) != null
