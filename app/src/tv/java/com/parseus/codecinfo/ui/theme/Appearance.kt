package com.parseus.codecinfo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Shapes
import androidx.tv.material3.Typography

private val baseTypography = Typography()

val codecInfoTypography =
    baseTypography.copy(
        displayLarge = baseTypography.displayLarge.withCodecInfoSans(),
        displayMedium = baseTypography.displayMedium.withCodecInfoSans(),
        displaySmall = baseTypography.displaySmall.withCodecInfoSans(),
        headlineLarge = baseTypography.headlineLarge.withCodecInfoSans(),
        headlineMedium = baseTypography.headlineMedium.withCodecInfoSans(),
        headlineSmall = baseTypography.headlineSmall.withCodecInfoSans(),
        titleLarge = baseTypography.titleLarge.withCodecInfoSans(),
        titleMedium = baseTypography.titleMedium.withCodecInfoSans(),
        titleSmall = baseTypography.titleSmall.withCodecInfoSans(),
        bodyLarge = baseTypography.bodyLarge.withCodecInfoSans(),
        bodyMedium = baseTypography.bodyMedium.withCodecInfoSans(),
        bodySmall = baseTypography.bodySmall.withCodecInfoSans(),
        labelLarge = baseTypography.labelLarge.withCodecInfoSans(),
        labelMedium = baseTypography.labelMedium.withCodecInfoSans(),
        labelSmall = baseTypography.labelSmall.withCodecInfoSans(),
    )

val codecInfoShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )
