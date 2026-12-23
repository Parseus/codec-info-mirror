package com.parseus.codecinfo.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.print.PrintManager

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
        if (Build.VERSION.SDK_INT >= 33) {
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
