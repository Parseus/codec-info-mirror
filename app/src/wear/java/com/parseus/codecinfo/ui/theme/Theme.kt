package com.parseus.codecinfo.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.dynamicColorScheme
import com.materialkolor.MaterialKolors
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.ktx.DynamicScheme
import com.materialkolor.ktx.rememberDynamicScheme
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
private fun rememberCodecInfoColorScheme(): ColorScheme {
    val scheme =
        rememberDynamicScheme(
            seedColor = SeedColor,
            isDark = true,
            style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
            contrastLevel = rememberContrastLevel(),
            platform = DynamicScheme.Platform.WATCH,
        )

    return remember(scheme) { scheme.toWearColorScheme() }
}

/** Color scheme for surfaces rendered outside of the app's composition, e.g. widgets. */
internal fun getCodecInfoColorScheme(context: Context, dynamicColor: Boolean): ColorScheme {
    val dynamicScheme =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && dynamicColor)
            dynamicColorScheme(context)
        else null
    return dynamicScheme
        ?: DynamicScheme(
                seedColor = SeedColor,
                isDark = true,
                style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
                platform = DynamicScheme.Platform.WATCH,
            )
            .toWearColorScheme()
}

// MaterialKolor doesn't have direct support for MaterialTheme from wear-compose-material3,
// so its color scheme has to be applied manually.
private fun DynamicScheme.toWearColorScheme(): ColorScheme {
    val colors = MaterialKolors(scheme = this, isAmoled = true)
    return ColorScheme(
        primary = colors.primary(),
        primaryDim = primaryDim?.let(::Color) ?: colors.primary(),
        primaryContainer = colors.primaryContainer(),
        onPrimary = colors.onPrimary(),
        onPrimaryContainer = colors.onPrimaryContainer(),
        secondary = colors.secondary(),
        secondaryDim = secondaryDim?.let(::Color) ?: colors.secondary(),
        secondaryContainer = colors.secondaryContainer(),
        onSecondary = colors.onSecondary(),
        onSecondaryContainer = colors.onSecondaryContainer(),
        tertiary = colors.tertiary(),
        tertiaryDim = tertiaryDim?.let(::Color) ?: colors.tertiary(),
        tertiaryContainer = colors.tertiaryContainer(),
        onTertiary = colors.onTertiary(),
        onTertiaryContainer = colors.onTertiaryContainer(),
        surfaceContainerLow = colors.surfaceContainerLow(),
        surfaceContainer = colors.surfaceContainer(),
        surfaceContainerHigh = colors.surfaceContainerHigh(),
        onSurface = colors.onSurface(),
        onSurfaceVariant = colors.onSurfaceVariant(),
        outline = colors.outline(),
        outlineVariant = colors.outlineVariant(),
        background = colors.background(),
        onBackground = colors.onBackground(),
        error = colors.error(),
        errorDim = errorDim?.let(::Color) ?: colors.error(),
        errorContainer = colors.errorContainer(),
        onError = colors.onError(),
        onErrorContainer = colors.onErrorContainer(),
    )
}

@Composable
fun CodecInfoTheme(content: @Composable () -> Unit) {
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

    val colorScheme =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && dynamicColor -> {
                val configuration = LocalConfiguration.current
                remember(context, configuration) { dynamicColorScheme(context) }
                    ?: rememberCodecInfoColorScheme()
            }

            else -> rememberCodecInfoColorScheme()
        }

    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
