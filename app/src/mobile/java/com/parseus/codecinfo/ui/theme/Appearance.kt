package com.parseus.codecinfo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val baseTypography = Typography()

internal val codecInfoTypography =
    baseTypography.copy(
        displayLarge = baseTypography.displayLarge.withCodecInfoSans(FontWeight.Normal),
        displayMedium = baseTypography.displayMedium.withCodecInfoSans(FontWeight.Normal),
        displaySmall = baseTypography.displaySmall.withCodecInfoSans(FontWeight.Normal),
        headlineLarge = baseTypography.headlineLarge.withCodecInfoSans(FontWeight.Medium),
        headlineMedium = baseTypography.headlineMedium.withCodecInfoSans(FontWeight.Medium),
        headlineSmall = baseTypography.headlineSmall.withCodecInfoSans(FontWeight.Medium),
        titleLarge = baseTypography.titleLarge.withCodecInfoSans(FontWeight.SemiBold),
        titleMedium = baseTypography.titleMedium.withCodecInfoSans(FontWeight.SemiBold),
        titleSmall = baseTypography.titleSmall.withCodecInfoSans(FontWeight.SemiBold),
        bodyLarge = baseTypography.bodyLarge.withCodecInfoSans(FontWeight.Normal),
        bodyMedium = baseTypography.bodyMedium.withCodecInfoSans(FontWeight.Normal),
        bodySmall = baseTypography.bodySmall.withCodecInfoSans(FontWeight.Normal),
        labelLarge = baseTypography.labelLarge.withCodecInfoSans(FontWeight.Medium),
        labelMedium = baseTypography.labelMedium.withCodecInfoSans(FontWeight.Medium),
        labelSmall = baseTypography.labelSmall.withCodecInfoSans(FontWeight.Medium),
        displayLargeEmphasized =
            baseTypography.displayLargeEmphasized.withCodecInfoSans(FontWeight.Medium),
        displayMediumEmphasized =
            baseTypography.displayMediumEmphasized.withCodecInfoSans(FontWeight.Medium),
        displaySmallEmphasized =
            baseTypography.displaySmallEmphasized.withCodecInfoSans(FontWeight.Medium),
        headlineLargeEmphasized =
            baseTypography.headlineLargeEmphasized.withCodecInfoSans(FontWeight.SemiBold),
        headlineMediumEmphasized =
            baseTypography.headlineMediumEmphasized.withCodecInfoSans(FontWeight.SemiBold),
        headlineSmallEmphasized =
            baseTypography.headlineSmallEmphasized.withCodecInfoSans(FontWeight.SemiBold),
        titleLargeEmphasized =
            baseTypography.titleLargeEmphasized.withCodecInfoSans(FontWeight.Bold),
        titleMediumEmphasized =
            baseTypography.titleMediumEmphasized.withCodecInfoSans(FontWeight.Bold),
        titleSmallEmphasized =
            baseTypography.titleSmallEmphasized.withCodecInfoSans(FontWeight.Bold),
        bodyLargeEmphasized =
            baseTypography.bodyLargeEmphasized.withCodecInfoSans(FontWeight.Medium),
        bodyMediumEmphasized =
            baseTypography.bodyMediumEmphasized.withCodecInfoSans(FontWeight.Medium),
        bodySmallEmphasized =
            baseTypography.bodySmallEmphasized.withCodecInfoSans(FontWeight.Medium),
        labelLargeEmphasized =
            baseTypography.labelLargeEmphasized.withCodecInfoSans(FontWeight.SemiBold),
        labelMediumEmphasized =
            baseTypography.labelMediumEmphasized.withCodecInfoSans(FontWeight.SemiBold),
        labelSmallEmphasized =
            baseTypography.labelSmallEmphasized.withCodecInfoSans(FontWeight.SemiBold),
    )

internal val codecInfoShapes =
    Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        largeIncreased = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp),
        extraLargeIncreased = RoundedCornerShape(26.dp),
        extraExtraLarge = RoundedCornerShape(36.dp),
    )
