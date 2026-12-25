package com.parseus.codecinfo.ui.widgets

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.glance.GlanceComposable
import androidx.glance.GlanceTheme
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.dynamicColorScheme
import com.parseus.codecinfo.ui.theme.SeedColor
import com.parseus.codecinfo.ui.theme.TertiarySeedColor
import com.parseus.codecinfo.utils.isNativeMonetAvailable

internal fun readSystemContrastLevel(context: Context): Double =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        context.getSystemService(UiModeManager::class.java)?.contrast?.coerceIn(0f, 1f)?.toDouble()
            ?: 0.0
    } else {
        0.0
    }

private fun createCodecInfoWidgetColors(contrastLevel: Double): ColorProviders {
    val paletteStyle = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor)
    val light =
        dynamicColorScheme(
            seedColor = SeedColor,
            isDark = false,
            isAmoled = false,
            style = paletteStyle,
            contrastLevel = contrastLevel,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    val dark =
        dynamicColorScheme(
            seedColor = SeedColor,
            isDark = true,
            isAmoled = true,
            style = paletteStyle,
            contrastLevel = contrastLevel,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    return ColorProviders(light = light, dark = dark)
}

@Composable
internal fun CodecInfoWidgetTheme(
    dynamicColor: Boolean,
    contrastLevel: Double,
    content: @GlanceComposable @Composable () -> Unit,
) {
    if (isNativeMonetAvailable() && dynamicColor) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(
            colors = createCodecInfoWidgetColors(contrastLevel),
            content = content,
        )
    }
}
