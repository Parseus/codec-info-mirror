package com.parseus.codecinfo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.materialkolor.MaterialKolors
import com.materialkolor.PaletteStyle
import com.materialkolor.ktx.rememberDynamicScheme

@Composable
fun CodecInfoTheme(content: @Composable () -> Unit) {
    val scheme =
        rememberDynamicScheme(
            seedColor = SeedColor,
            isDark = true,
            style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
            contrastLevel = rememberContrastLevel(),
        )

    // MaterialKolor doesn't have a direct support for MaterialTheme from tv-material3,
    // so its color scheme has to be applied manually.
    val colorScheme =
        remember(scheme) {
            val colors = MaterialKolors(scheme = scheme, isAmoled = false)
            darkColorScheme(
                primary = colors.primary(),
                onPrimary = colors.onPrimary(),
                primaryContainer = colors.primaryContainer(),
                onPrimaryContainer = colors.onPrimaryContainer(),
                inversePrimary = colors.inversePrimary(),
                secondary = colors.secondary(),
                onSecondary = colors.onSecondary(),
                secondaryContainer = colors.secondaryContainer(),
                onSecondaryContainer = colors.onSecondaryContainer(),
                tertiary = colors.tertiary(),
                onTertiary = colors.onTertiary(),
                tertiaryContainer = colors.tertiaryContainer(),
                onTertiaryContainer = colors.onTertiaryContainer(),
                background = colors.background(),
                onBackground = colors.onBackground(),
                surface = colors.surface(),
                onSurface = colors.onSurface(),
                surfaceVariant = colors.surfaceVariant(),
                onSurfaceVariant = colors.onSurfaceVariant(),
                surfaceTint = colors.surfaceTint(),
                inverseSurface = colors.inverseSurface(),
                inverseOnSurface = colors.inverseOnSurface(),
                error = colors.error(),
                onError = colors.onError(),
                errorContainer = colors.errorContainer(),
                onErrorContainer = colors.onErrorContainer(),
                border = colors.outline(),
                borderVariant = colors.outlineVariant(),
                scrim = colors.scrim(),
            )
        }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = codecInfoShapes,
        typography = codecInfoTypography,
        content = content,
    )
}
