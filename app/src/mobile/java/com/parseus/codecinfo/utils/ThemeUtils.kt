package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.settings.AppTheme
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val MIN_SAMSUNG_ONE_UI_VERSION = 40100L
private const val UNKNOWN_ONE_UI_VERSION = -1L
private const val SAMSUNG_ONE_UI_PROPERTY = "ro.build.version.oneui"

private val supportedManufacturers =
    setOf(
        "fcnt",
        "google",
        "hmd global",
        "infinix",
        "infinix mobility limited",
        "itel",
        "kyocera",
        "lenovo",
        "lge",
        "meizu",
        "motorola",
        "nothing",
        "oneplus",
        "oppo",
        "realme",
        "robolectric",
        "sharp",
        "shift",
        "sony",
        "tcl",
        "tecno",
        "tecno mobile limited",
        "vivo",
        "wingtech",
        "xiaomi",
    )

private val supportedBrands = setOf("asus", "jio")

private val nativeMonetAvailable: Boolean by lazy {
    evaluateNativeMonetAvailability(
        sdkInt = Build.VERSION.SDK_INT,
        manufacturer = Build.MANUFACTURER,
        brand = Build.BRAND,
        readSamsungOneUiVersion = ::getSamsungOneUiVersion,
    )
}

fun isNativeMonetAvailable(): Boolean = nativeMonetAvailable

internal fun evaluateNativeMonetAvailability(
    sdkInt: Int,
    manufacturer: String,
    brand: String,
    readSamsungOneUiVersion: () -> Long,
): Boolean =
    when {
        sdkInt < Build.VERSION_CODES.S -> false
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> true
        else ->
            when (manufacturer.lowercase(Locale.ROOT)) {
                in supportedManufacturers -> true
                "samsung" -> readSamsungOneUiVersion() >= MIN_SAMSUNG_ONE_UI_VERSION
                else -> brand.lowercase(Locale.ROOT) in supportedBrands
            }
    }

@SuppressLint("PrivateApi", "DiscouragedPrivateApi")
@Suppress("TooGenericExceptionCaught", "SwallowedException")
private fun getSamsungOneUiVersion(): Long =
    try {
        val method = Build::class.java.getDeclaredMethod("getLong", String::class.java)
        method.isAccessible = true
        method.invoke(null, SAMSUNG_ONE_UI_PROPERTY) as? Long ?: UNKNOWN_ONE_UI_VERSION
    } catch (_: Exception) {
        UNKNOWN_ONE_UI_VERSION
    }

@Composable
fun shouldUseDarkTheme(): Boolean {
    if (LocalInspectionMode.current) return isSystemInDarkTheme()

    val context = LocalContext.current
    val darkTheme by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.darkTheme }
                    .distinctUntilChanged()
            }
            .collectAsStateWithLifecycle(
                initialValue =
                    remember(context) { context.settingsRepository.getSettingsSync().darkTheme }
            )

    val batterySaverActive =
        darkTheme == AppTheme.BatterySaver.value && rememberBatterySaverActive()

    return when (darkTheme) {
        AppTheme.Light.value -> false
        AppTheme.Dark.value -> true
        AppTheme.BatterySaver.value -> batterySaverActive
        else -> isSystemInDarkTheme()
    }
}
