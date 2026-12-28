package com.parseus.codecinfo.ui.widgets

import androidx.compose.runtime.Composable
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview

private const val SINGLE_COLUMN_STRIP_WIDTH_DP = 110
private const val SINGLE_COLUMN_STRIP_HEIGHT_DP = 56
private const val NARROW_STRIP_WIDTH_DP = 150
private const val WIDE_STRIP_WIDTH_DP = 260
private const val STRIP_HEIGHT_DP = 64
private const val SQUARE_WIDTH_DP = 160
private const val SQUARE_HEIGHT_DP = 160
private const val STANDARD_WIDTH_DP = 270
private const val STANDARD_HEIGHT_DP = 140
private const val EXPANDED_WIDTH_DP = 290
private const val EXPANDED_HEIGHT_DP = 240

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = SINGLE_COLUMN_STRIP_WIDTH_DP, heightDp = SINGLE_COLUMN_STRIP_HEIGHT_DP)
@Composable
private fun SingleColumnStripWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = NARROW_STRIP_WIDTH_DP, heightDp = STRIP_HEIGHT_DP)
@Composable
private fun NarrowStripWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = WIDE_STRIP_WIDTH_DP, heightDp = STRIP_HEIGHT_DP)
@Composable
private fun WideStripWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = SQUARE_WIDTH_DP, heightDp = SQUARE_HEIGHT_DP)
@Composable
private fun CompactSquareWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = STANDARD_WIDTH_DP, heightDp = STANDARD_HEIGHT_DP)
@Composable
private fun StandardWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary())
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = EXPANDED_WIDTH_DP, heightDp = EXPANDED_HEIGHT_DP)
@Composable
private fun ExpandedWidgetPreview() {
    CodecInfoWidgetTheme(dynamicColor = false, contrastLevel = 0.0) {
        CodecInfoWidgetContent(summary = previewWidgetSummary().copy(hasDeviceWarnings = true))
    }
}
