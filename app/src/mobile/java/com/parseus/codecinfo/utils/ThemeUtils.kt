package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.settings.AppTheme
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

@Composable
fun rememberBatterySaverActive(): Boolean {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    var isBatterySaverOn by remember { mutableStateOf(powerManager.isPowerSaveMode) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                isBatterySaverOn = powerManager.isPowerSaveMode
            }
        }

        context.registerReceiver(
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        )

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    return isBatterySaverOn
}

@Composable
fun shouldUseDarkTheme(): Boolean {
    if (LocalInspectionMode.current) return isSystemInDarkTheme()

    val context = LocalContext.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()

    val batterySaverActive = if (settings.darkTheme == AppTheme.BatterySaver.value) {
        rememberBatterySaverActive()
    } else false

    return when (settings.darkTheme) {
        AppTheme.Light.value -> false
        AppTheme.Dark.value -> true
        AppTheme.BatterySaver.value -> batterySaverActive
        else -> isSystemInDarkTheme()
    }
}
