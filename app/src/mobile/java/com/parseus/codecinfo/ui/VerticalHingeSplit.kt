package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
internal data class VerticalHingeSplit(
    val startPaneWidth: Dp,
    val endPaneWidth: Dp,
    val hingeGapWidth: Dp,
)

@Composable
internal fun rememberVerticalHingeSplit(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minPaneWidth: Dp = 200.dp,
    adaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
): VerticalHingeSplit? {
    val verticalHinge =
        adaptiveInfo.windowPosture.separatingVerticalHingeBounds.firstOrNull() ?: return null
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width.toFloat()
    return remember(
        verticalHinge,
        density,
        layoutDirection,
        windowWidthPx,
        contentPadding,
        minPaneWidth,
    ) {
        val startInsetPx =
            with(density) { contentPadding.calculateStartPadding(layoutDirection).toPx() }
        val endInsetPx =
            with(density) { contentPadding.calculateEndPadding(layoutDirection).toPx() }
        val startPaneWidthPx =
            if (layoutDirection == LayoutDirection.Rtl) {
                windowWidthPx - startInsetPx - verticalHinge.right
            } else {
                verticalHinge.left - startInsetPx
            }
        val endPaneWidthPx =
            if (layoutDirection == LayoutDirection.Rtl) {
                verticalHinge.left - endInsetPx
            } else {
                windowWidthPx - endInsetPx - verticalHinge.right
            }
        val startPaneWidth = with(density) { startPaneWidthPx.coerceAtLeast(0f).toDp() }
        val endPaneWidth = with(density) { endPaneWidthPx.coerceAtLeast(0f).toDp() }
        val hingeGapWidth = with(density) { verticalHinge.width.coerceAtLeast(0f).toDp() }
        if (startPaneWidth >= minPaneWidth && endPaneWidth >= minPaneWidth) {
            VerticalHingeSplit(
                startPaneWidth = startPaneWidth,
                endPaneWidth = endPaneWidth,
                hingeGapWidth = hingeGapWidth,
            )
        } else {
            null
        }
    }
}
