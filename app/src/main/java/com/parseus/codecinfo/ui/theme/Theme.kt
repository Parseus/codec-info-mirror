package com.parseus.codecinfo.ui.theme

import android.annotation.SuppressLint
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.settings.AppTheme
import com.parseus.codecinfo.utils.getActivity
import com.parseus.codecinfo.utils.isNativeMonetAvailable

private val lightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    inversePrimary = InversePrimaryLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceTint = SurfaceTintLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    scrim = ScrimLight,
    surfaceBright = SurfaceBrightLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceDim = SurfaceDimLight,
    primaryFixed = PrimaryFixed,
    primaryFixedDim = PrimaryFixedDim,
    onPrimaryFixed = OnPrimaryFixed,
    onPrimaryFixedVariant = OnPrimaryFixedVariant,
    secondaryFixed = SecondaryFixed,
    secondaryFixedDim = SecondaryFixedDim,
    onSecondaryFixed = OnSecondaryFixed,
    onSecondaryFixedVariant = OnSecondaryFixedVariant,
    tertiaryFixed = TertiaryFixed,
    tertiaryFixedDim = TertiaryFixedDim,
    onTertiaryFixed = OnTertiaryFixed,
    onTertiaryFixedVariant = OnTertiaryFixedVariant,
)

private val darkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    inversePrimary = InversePrimaryDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceTint = SurfaceTintDark,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    scrim = ScrimDark,
    surfaceBright = SurfaceBrightDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceDim = SurfaceDimDark,
    primaryFixed = PrimaryFixed,
    primaryFixedDim = PrimaryFixedDim,
    onPrimaryFixed = OnPrimaryFixed,
    onPrimaryFixedVariant = OnPrimaryFixedVariant,
    secondaryFixed = SecondaryFixed,
    secondaryFixedDim = SecondaryFixedDim,
    onSecondaryFixed = OnSecondaryFixed,
    onSecondaryFixedVariant = OnSecondaryFixedVariant,
    tertiaryFixed = TertiaryFixed,
    tertiaryFixedDim = TertiaryFixedDim,
    onTertiaryFixed = OnTertiaryFixed,
    onTertiaryFixedVariant = OnTertiaryFixedVariant,
)

private val mediumContrastLightColorScheme = lightColorScheme(
    primary = PrimaryLightMediumContrast,
    onPrimary = OnPrimaryLightMediumContrast,
    primaryContainer = PrimaryContainerLightMediumContrast,
    onPrimaryContainer = OnPrimaryContainerLightMediumContrast,
    inversePrimary = InversePrimaryLightMediumContrast,
    secondary = SecondaryLightMediumContrast,
    onSecondary = OnSecondaryLightMediumContrast,
    secondaryContainer = SecondaryContainerLightMediumContrast,
    onSecondaryContainer = OnSecondaryContainerLightMediumContrast,
    tertiary = TertiaryLightMediumContrast,
    onTertiary = OnTertiaryLightMediumContrast,
    tertiaryContainer = TertiaryContainerLightMediumContrast,
    onTertiaryContainer = OnTertiaryContainerLightMediumContrast,
    background = BackgroundLightMediumContrast,
    onBackground = OnBackgroundLightMediumContrast,
    surface = SurfaceLightMediumContrast,
    onSurface = OnSurfaceLightMediumContrast,
    surfaceVariant = SurfaceVariantLightMediumContrast,
    onSurfaceVariant = OnSurfaceVariantLightMediumContrast,
    surfaceTint = SurfaceTintLightMediumContrast,
    inverseSurface = InverseSurfaceLightMediumContrast,
    inverseOnSurface = InverseOnSurfaceLightMediumContrast,
    error = ErrorLightMediumContrast,
    onError = OnErrorLightMediumContrast,
    errorContainer = ErrorContainerLightMediumContrast,
    onErrorContainer = OnErrorContainerLightMediumContrast,
    outline = OutlineLightMediumContrast,
    outlineVariant = OutlineVariantLightMediumContrast,
    scrim = ScrimLightMediumContrast,
    surfaceBright = SurfaceBrightLightMediumContrast,
    surfaceContainer = SurfaceContainerLightMediumContrast,
    surfaceContainerHigh = SurfaceContainerHighLightMediumContrast,
    surfaceContainerHighest = SurfaceContainerHighestLightMediumContrast,
    surfaceContainerLow = SurfaceContainerLowLightMediumContrast,
    surfaceContainerLowest = SurfaceContainerLowestLightMediumContrast,
    surfaceDim = SurfaceDimLightMediumContrast,
    primaryFixed = PrimaryFixedMediumContrast,
    primaryFixedDim = PrimaryFixedDimMediumContrast,
    onPrimaryFixed = OnPrimaryFixedMediumContrast,
    onPrimaryFixedVariant = OnPrimaryFixedVariantMediumContrast,
    secondaryFixed = SecondaryFixedMediumContrast,
    secondaryFixedDim = SecondaryFixedDimMediumContrast,
    onSecondaryFixed = OnSecondaryFixedMediumContrast,
    onSecondaryFixedVariant = OnSecondaryFixedVariantMediumContrast,
    tertiaryFixed = TertiaryFixedMediumContrast,
    tertiaryFixedDim = TertiaryFixedDimMediumContrast,
    onTertiaryFixed = OnTertiaryFixedMediumContrast,
    onTertiaryFixedVariant = OnTertiaryFixedVariantMediumContrast,
)

private val mediumContrastDarkColorScheme = darkColorScheme(
    primary = PrimaryDarkMediumContrast,
    onPrimary = OnPrimaryDarkMediumContrast,
    primaryContainer = PrimaryContainerDarkMediumContrast,
    onPrimaryContainer = OnPrimaryContainerDarkMediumContrast,
    inversePrimary = InversePrimaryDarkMediumContrast,
    secondary = SecondaryDarkMediumContrast,
    onSecondary = OnSecondaryDarkMediumContrast,
    secondaryContainer = SecondaryContainerDarkMediumContrast,
    onSecondaryContainer = OnSecondaryContainerDarkMediumContrast,
    tertiary = TertiaryDarkMediumContrast,
    onTertiary = OnTertiaryDarkMediumContrast,
    tertiaryContainer = TertiaryContainerDarkMediumContrast,
    onTertiaryContainer = OnTertiaryContainerDarkMediumContrast,
    background = BackgroundDarkMediumContrast,
    onBackground = OnBackgroundDarkMediumContrast,
    surface = SurfaceDarkMediumContrast,
    onSurface = OnSurfaceDarkMediumContrast,
    surfaceVariant = SurfaceVariantDarkMediumContrast,
    onSurfaceVariant = OnSurfaceVariantDarkMediumContrast,
    surfaceTint = SurfaceTintDarkMediumContrast,
    inverseSurface = InverseSurfaceDarkMediumContrast,
    inverseOnSurface = InverseOnSurfaceDarkMediumContrast,
    error = ErrorDarkMediumContrast,
    onError = OnErrorDarkMediumContrast,
    errorContainer = ErrorContainerDarkMediumContrast,
    onErrorContainer = OnErrorContainerDarkMediumContrast,
    outline = OutlineDarkMediumContrast,
    outlineVariant = OutlineVariantDarkMediumContrast,
    scrim = ScrimDarkMediumContrast,
    surfaceBright = SurfaceBrightDarkMediumContrast,
    surfaceContainer = SurfaceContainerDarkMediumContrast,
    surfaceContainerHigh = SurfaceContainerHighDarkMediumContrast,
    surfaceContainerHighest = SurfaceContainerHighestDarkMediumContrast,
    surfaceContainerLow = SurfaceContainerLowDarkMediumContrast,
    surfaceContainerLowest = SurfaceContainerLowestDarkMediumContrast,
    surfaceDim = SurfaceDimDarkMediumContrast,
    primaryFixed = PrimaryFixedMediumContrast,
    primaryFixedDim = PrimaryFixedDimMediumContrast,
    onPrimaryFixed = OnPrimaryFixedMediumContrast,
    onPrimaryFixedVariant = OnPrimaryFixedVariantMediumContrast,
    secondaryFixed = SecondaryFixedMediumContrast,
    secondaryFixedDim = SecondaryFixedDimMediumContrast,
    onSecondaryFixed = OnSecondaryFixedMediumContrast,
    onSecondaryFixedVariant = OnSecondaryFixedVariantMediumContrast,
    tertiaryFixed = TertiaryFixedMediumContrast,
    tertiaryFixedDim = TertiaryFixedDimMediumContrast,
    onTertiaryFixed = OnTertiaryFixedMediumContrast,
    onTertiaryFixedVariant = OnTertiaryFixedVariantMediumContrast,
)

private val highContrastLightColorScheme = lightColorScheme(
    primary = PrimaryLightHighContrast,
    onPrimary = OnPrimaryLightHighContrast,
    primaryContainer = PrimaryContainerLightHighContrast,
    onPrimaryContainer = OnPrimaryContainerLightHighContrast,
    inversePrimary = InversePrimaryLightHighContrast,
    secondary = SecondaryLightHighContrast,
    onSecondary = OnSecondaryLightHighContrast,
    secondaryContainer = SecondaryContainerLightHighContrast,
    onSecondaryContainer = OnSecondaryContainerLightHighContrast,
    tertiary = TertiaryLightHighContrast,
    onTertiary = OnTertiaryLightHighContrast,
    tertiaryContainer = TertiaryContainerLightHighContrast,
    onTertiaryContainer = OnTertiaryContainerLightHighContrast,
    background = BackgroundLightHighContrast,
    onBackground = OnBackgroundLightHighContrast,
    surface = SurfaceLightHighContrast,
    onSurface = OnSurfaceLightHighContrast,
    surfaceVariant = SurfaceVariantLightHighContrast,
    onSurfaceVariant = OnSurfaceVariantLightHighContrast,
    surfaceTint = SurfaceTintLightHighContrast,
    inverseSurface = InverseSurfaceLightHighContrast,
    inverseOnSurface = InverseOnSurfaceLightHighContrast,
    error = ErrorLightHighContrast,
    onError = OnErrorLightHighContrast,
    errorContainer = ErrorContainerLightHighContrast,
    onErrorContainer = OnErrorContainerLightHighContrast,
    outline = OutlineLightHighContrast,
    outlineVariant = OutlineVariantLightHighContrast,
    scrim = ScrimLightHighContrast,
    surfaceBright = SurfaceBrightLightHighContrast,
    surfaceContainer = SurfaceContainerLightHighContrast,
    surfaceContainerHigh = SurfaceContainerHighLightHighContrast,
    surfaceContainerHighest = SurfaceContainerHighestLightHighContrast,
    surfaceContainerLow = SurfaceContainerLowLightHighContrast,
    surfaceContainerLowest = SurfaceContainerLowestLightHighContrast,
    surfaceDim = SurfaceDimLightHighContrast,
    primaryFixed = PrimaryFixedHighContrast,
    primaryFixedDim = PrimaryFixedDimHighContrast,
    onPrimaryFixed = OnPrimaryFixedHighContrast,
    onPrimaryFixedVariant = OnPrimaryFixedVariantHighContrast,
    secondaryFixed = SecondaryFixedHighContrast,
    secondaryFixedDim = SecondaryFixedDimHighContrast,
    onSecondaryFixed = OnSecondaryFixedHighContrast,
    onSecondaryFixedVariant = OnSecondaryFixedVariantHighContrast,
    tertiaryFixed = TertiaryFixedHighContrast,
    tertiaryFixedDim = TertiaryFixedDimHighContrast,
    onTertiaryFixed = OnTertiaryFixedHighContrast,
    onTertiaryFixedVariant = OnTertiaryFixedVariantHighContrast,
)

private val highContrastDarkColorScheme = darkColorScheme(
    primary = PrimaryDarkHighContrast,
    onPrimary = OnPrimaryDarkHighContrast,
    primaryContainer = PrimaryContainerDarkHighContrast,
    onPrimaryContainer = OnPrimaryContainerDarkHighContrast,
    inversePrimary = InversePrimaryDarkHighContrast,
    secondary = SecondaryDarkHighContrast,
    onSecondary = OnSecondaryDarkHighContrast,
    secondaryContainer = SecondaryContainerDarkHighContrast,
    onSecondaryContainer = OnSecondaryContainerDarkHighContrast,
    tertiary = TertiaryDarkHighContrast,
    onTertiary = OnTertiaryDarkHighContrast,
    tertiaryContainer = TertiaryContainerDarkHighContrast,
    onTertiaryContainer = OnTertiaryContainerDarkHighContrast,
    background = BackgroundDarkHighContrast,
    onBackground = OnBackgroundDarkHighContrast,
    surface = SurfaceDarkHighContrast,
    onSurface = OnSurfaceDarkHighContrast,
    surfaceVariant = SurfaceVariantDarkHighContrast,
    onSurfaceVariant = OnSurfaceVariantDarkHighContrast,
    surfaceTint = SurfaceTintDarkHighContrast,
    inverseSurface = InverseSurfaceDarkHighContrast,
    inverseOnSurface = InverseOnSurfaceDarkHighContrast,
    error = ErrorDarkHighContrast,
    onError = OnErrorDarkHighContrast,
    errorContainer = ErrorContainerDarkHighContrast,
    onErrorContainer = OnErrorContainerDarkHighContrast,
    outline = OutlineDarkHighContrast,
    outlineVariant = OutlineVariantDarkHighContrast,
    scrim = ScrimDarkHighContrast,
    surfaceBright = SurfaceBrightDarkHighContrast,
    surfaceContainer = SurfaceContainerDarkHighContrast,
    surfaceContainerHigh = SurfaceContainerHighDarkHighContrast,
    surfaceContainerHighest = SurfaceContainerHighestDarkHighContrast,
    surfaceContainerLow = SurfaceContainerLowDarkHighContrast,
    surfaceContainerLowest = SurfaceContainerLowestDarkHighContrast,
    surfaceDim = SurfaceDimDarkHighContrast,
    primaryFixed = PrimaryFixedHighContrast,
    primaryFixedDim = PrimaryFixedDimHighContrast,
    onPrimaryFixed = OnPrimaryFixedHighContrast,
    onPrimaryFixedVariant = OnPrimaryFixedVariantHighContrast,
    secondaryFixed = SecondaryFixedHighContrast,
    secondaryFixedDim = SecondaryFixedDimHighContrast,
    onSecondaryFixed = OnSecondaryFixedHighContrast,
    onSecondaryFixedVariant = OnSecondaryFixedVariantHighContrast,
    tertiaryFixed = TertiaryFixedHighContrast,
    tertiaryFixedDim = TertiaryFixedDimHighContrast,
    onTertiaryFixed = OnTertiaryFixedHighContrast,
    onTertiaryFixedVariant = OnTertiaryFixedVariantHighContrast,
)

fun isContrastAvailable() = Build.VERSION.SDK_INT >= 34

@Composable
fun selectSchemeForContrast(isDark: Boolean): ColorScheme {
    val context = LocalContext.current
    var colorScheme = if (isDark) darkColorScheme else lightColorScheme
    val isPreview = LocalInspectionMode.current
    // TODO: UIModeManager is not yet supported in preview
    if (!isPreview && isContrastAvailable()) {
        val uiModeManager = context.getSystemService(UiModeManager::class.java)
        val contrastLevel = uiModeManager.contrast

        colorScheme = when (contrastLevel) {
            in 0.0f..0.33f -> if (isDark)
                darkColorScheme else lightColorScheme

            in 0.34f..0.66f -> if (isDark)
                mediumContrastDarkColorScheme else mediumContrastLightColorScheme

            in 0.67f..1.0f -> if (isDark)
                highContrastDarkColorScheme else highContrastLightColorScheme

            else -> if (isDark) darkColorScheme else lightColorScheme
        }
        return colorScheme
    } else return colorScheme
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
private fun shouldUseDarkTheme(): Boolean {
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

@SuppressLint("NewApi")
@Composable
fun CodecInfoTheme(
    darkTheme: Boolean = shouldUseDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicColor = if (LocalInspectionMode.current) {
        true
    } else {
        context.settingsRepository.getBoolean("dynamic_theme", false)
    }

    val colorScheme = when {
        isNativeMonetAvailable() && dynamicColor -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> selectSchemeForContrast(darkTheme)
    }

    if (Build.VERSION.SDK_INT <= 34) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context.getActivity())?.window
                window?.let {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = colorScheme.primary.toArgb()
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = colorScheme.surface.toArgb()
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkTheme
                    WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = darkTheme
                }
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
