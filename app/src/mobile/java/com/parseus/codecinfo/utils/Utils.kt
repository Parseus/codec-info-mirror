package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.parseus.codecinfo.ui.settings.AppTheme

@SuppressLint("PrivateApi")
private fun getSystemProperty(property: String): String? {
    return try {
        val c = Class.forName("android.os.SystemProperties")
        val get = c.getMethod("get", String::class.java)
        get.invoke(c, property) as? String
    } catch (_: Exception) {
        null
    }
}

private val isMiUi: Boolean by lazy {
    !getSystemProperty("ro.miui.ui.version.name").isNullOrEmpty()
}

private val isLgUx: Boolean by lazy {
    !getSystemProperty("ro.lge.lguiversion").isNullOrEmpty()
}

private val isEmUi: Boolean by lazy {
    !getSystemProperty("ro.build.version.emui").isNullOrEmpty()
}

private fun isChromebookOrPc(context: Context): Boolean =
    context.packageManager.hasSystemFeature("org.chromium.arc") ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PC))

fun isBatterySaverDisallowed(context: Context): Boolean {
    return Build.VERSION.SDK_INT > Build.VERSION_CODES.P ||
        isLgUx ||
        isMiUi ||
        isEmUi ||
        isChromebookOrPc(context) ||
        context.isTv()
}

fun getDefaultThemeOption(context: Context) =
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> AppTheme.SystemDefault.value
        !isBatterySaverDisallowed(context) -> AppTheme.BatterySaver.value
        else -> AppTheme.Light.value
    }
