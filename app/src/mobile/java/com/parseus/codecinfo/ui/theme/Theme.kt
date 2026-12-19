package com.parseus.codecinfo.ui.theme

import android.annotation.SuppressLint
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.DynamicMaterialExpressiveTheme
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.isNativeMonetAvailable
import com.parseus.codecinfo.utils.shouldUseDarkTheme

@SuppressLint("NewApi")
@Composable
fun CodecInfoTheme(
    darkTheme: Boolean = shouldUseDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicColor = LocalInspectionMode.current
            || context.settingsRepository.getBoolean("dynamic_theme", false)

    if (isNativeMonetAvailable() && dynamicColor) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
            motionScheme = MotionScheme.expressive(),
            shapes = codecInfoShapes,
            typography = codecInfoTypography,
            content = content
        )
    } else {
        DynamicMaterialExpressiveTheme(
            seedColor = SeedColor,
            motionScheme = MotionScheme.expressive(),
            isDark = darkTheme,
            isAmoled = true,
            style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
            contrastLevel = rememberContrastLevel(),
            animate = true,
            shapes = codecInfoShapes,
            typography = codecInfoTypography,
            animationSpec = tween(durationMillis = 300),
            content = content
        )
    }

    val view = LocalView.current
    val activity = LocalActivity.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = activity?.window
            window?.let {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

}
