package com.parseus.codecinfo.ui.theme

import android.app.UiModeManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.dynamicColorScheme
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.isContrastAvailable

private val darkColorScheme = ColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = Color.Black,
    onBackground = OnBackgroundDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerLow = SurfaceContainerLowDark
)

private val mediumContrastDarkColorScheme = ColorScheme(
    primary = PrimaryDarkMediumContrast,
    onPrimary = OnPrimaryDarkMediumContrast,
    primaryContainer = PrimaryContainerDarkMediumContrast,
    onPrimaryContainer = OnPrimaryContainerDarkMediumContrast,
    secondary = SecondaryDarkMediumContrast,
    onSecondary = OnSecondaryDarkMediumContrast,
    secondaryContainer = SecondaryContainerDarkMediumContrast,
    onSecondaryContainer = OnSecondaryContainerDarkMediumContrast,
    tertiary = TertiaryDarkMediumContrast,
    onTertiary = OnTertiaryDarkMediumContrast,
    tertiaryContainer = TertiaryContainerDarkMediumContrast,
    onTertiaryContainer = OnTertiaryContainerDarkMediumContrast,
    background = Color.Black,
    onBackground = OnBackgroundDarkMediumContrast,
    onSurface = OnSurfaceDarkMediumContrast,
    onSurfaceVariant = OnSurfaceVariantDarkMediumContrast,
    error = ErrorDarkMediumContrast,
    onError = OnErrorDarkMediumContrast,
    errorContainer = ErrorContainerDarkMediumContrast,
    onErrorContainer = OnErrorContainerDarkMediumContrast,
    outline = OutlineDarkMediumContrast,
    outlineVariant = OutlineVariantDarkMediumContrast,
    surfaceContainer = SurfaceContainerDarkMediumContrast,
    surfaceContainerHigh = SurfaceContainerHighDarkMediumContrast,
    surfaceContainerLow = SurfaceContainerLowDarkMediumContrast
)

private val highContrastDarkColorScheme = ColorScheme(
    primary = PrimaryDarkHighContrast,
    onPrimary = OnPrimaryDarkHighContrast,
    primaryContainer = PrimaryContainerDarkHighContrast,
    onPrimaryContainer = OnPrimaryContainerDarkHighContrast,
    secondary = SecondaryDarkHighContrast,
    onSecondary = OnSecondaryDarkHighContrast,
    secondaryContainer = SecondaryContainerDarkHighContrast,
    onSecondaryContainer = OnSecondaryContainerDarkHighContrast,
    tertiary = TertiaryDarkHighContrast,
    onTertiary = OnTertiaryDarkHighContrast,
    tertiaryContainer = TertiaryContainerDarkHighContrast,
    onTertiaryContainer = OnTertiaryContainerDarkHighContrast,
    background = Color.Black,
    onBackground = OnBackgroundDarkHighContrast,
    onSurface = OnSurfaceDarkHighContrast,
    onSurfaceVariant = OnSurfaceVariantDarkHighContrast,
    error = ErrorDarkHighContrast,
    onError = OnErrorDarkHighContrast,
    errorContainer = ErrorContainerDarkHighContrast,
    onErrorContainer = OnErrorContainerDarkHighContrast,
    outline = OutlineDarkHighContrast,
    outlineVariant = OutlineVariantDarkHighContrast,
    surfaceContainer = SurfaceContainerDarkHighContrast,
    surfaceContainerHigh = SurfaceContainerHighDarkHighContrast,
    surfaceContainerLow = SurfaceContainerLowDarkHighContrast,
)

@Composable
fun selectSchemeForContrast(): ColorScheme {
    val context = LocalContext.current
    var colorScheme = darkColorScheme
    val isPreview = LocalInspectionMode.current
    // TODO: UIModeManager is not yet supported in preview
    if (!isPreview && isContrastAvailable()) {
        val uiModeManager = context.getSystemService(UiModeManager::class.java)
        val contrastLevel = uiModeManager.contrast

        colorScheme = when (contrastLevel) {
            in 0.0f..0.33f -> darkColorScheme

            in 0.34f..0.66f -> mediumContrastDarkColorScheme

            in 0.67f..1.0f -> highContrastDarkColorScheme

            else -> darkColorScheme
        }
        return colorScheme
    } else return colorScheme
}

@Composable
fun CodecInfoTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val dynamicColor = if (LocalInspectionMode.current) {
        true
    } else {
        settings.dynamicTheme
    }

    val colorScheme = when {
        Build.VERSION.SDK_INT >= 35 && dynamicColor -> {
            dynamicColorScheme(context) ?: selectSchemeForContrast()
        }

        else -> selectSchemeForContrast()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
