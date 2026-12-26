package com.parseus.codecinfo.ui.theme

import android.annotation.SuppressLint
import android.os.Build
import android.view.WindowInsetsController
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.DynamicMaterialExpressiveTheme
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.isNativeMonetAvailable
import com.parseus.codecinfo.utils.shouldUseDarkTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@SuppressLint("ComposeCompositionLocalUsage")
val LocalIsPrecisePointer = compositionLocalOf { false }

@SuppressLint("NewApi")
@Composable
fun CodecInfoTheme(
    darkTheme: Boolean = shouldUseDarkTheme(),
    isPrecisePointer: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val dynamicThemeSetting by
        if (isInspectionMode) {
            remember { mutableStateOf(true) }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { it.dynamicTheme }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(
                    initialValue =
                        remember(context) {
                            context.settingsRepository.getSettingsSync().dynamicTheme
                        }
                )
        }
    val dynamicColor = isInspectionMode || dynamicThemeSetting

    CompositionLocalProvider(
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration,
        LocalIsPrecisePointer provides isPrecisePointer,
    ) {
        if (isNativeMonetAvailable() && dynamicColor) {
            val configuration = LocalConfiguration.current
            val colorScheme =
                remember(context, darkTheme, configuration) {
                    if (darkTheme) dynamicDarkColorScheme(context)
                    else dynamicLightColorScheme(context)
                }
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                motionScheme = MotionScheme.expressive(),
                shapes = codecInfoShapes,
                typography = codecInfoTypography,
                content = content,
            )
        } else {
            DynamicMaterialExpressiveTheme(
                seedColor = SeedColor,
                motionScheme = MotionScheme.expressive(),
                isDark = darkTheme,
                isAmoled = true,
                style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
                contrastLevel = rememberContrastLevel(),
                shapes = codecInfoShapes,
                typography = codecInfoTypography,
                content = content,
            )
        }
    }

    val view = LocalView.current
    val activity = LocalActivity.current
    if (!view.isInEditMode) {
        DisposableEffect(darkTheme, view, activity) {
            val window = activity?.window
            window?.let {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    val captionMask =
                        WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND or
                            WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS
                    val captionAppearance =
                        WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND or
                            if (!darkTheme) WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS
                            else 0
                    window.insetsController?.setSystemBarsAppearance(
                        captionAppearance,
                        captionMask,
                    )
                }
            }
            onDispose {}
        }
    }
}
