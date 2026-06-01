package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.os.Build
import java.util.Locale

fun isNativeMonetAvailable(): Boolean {
    if (Build.VERSION.SDK_INT < 31) return false
    if (Build.VERSION.SDK_INT >= 33) return true

    val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
    val brand = Build.BRAND.lowercase(Locale.ROOT)

    val supportedManufacturers = setOf(
        "fcnt", "google", "hmd global", "infinix", "itel", "kyocera", "lenovo",
        "lge", "meizu", "motorola", "nothing", "oneplus", "oppo", "realme",
        "robolectric", "sharp", "shift", "sony", "tcl", "tecno", "vivo",
        "wingtech", "xiaomi"
    )

    if (supportedManufacturers.contains(manufacturer)) return true

    if (manufacturer == "samsung") {
        return getSamsungOneUiVersion() >= 40100L
    }

    return setOf("asus", "jio").contains(brand)
}

@SuppressLint("PrivateApi")
private fun getSamsungOneUiVersion(): Long {
    return try {
        val method = Build::class.java.getDeclaredMethod("getLong", String::class.java)
        method.isAccessible = true
        method.invoke(null, "ro.build.version.oneui") as Long
    } catch (_: Exception) { -1L }
}
