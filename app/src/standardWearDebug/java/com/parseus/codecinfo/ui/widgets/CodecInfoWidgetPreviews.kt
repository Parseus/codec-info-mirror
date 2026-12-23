@file:RequiresApi(Build.VERSION_CODES.Q)

package com.parseus.codecinfo.ui.widgets

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.glance.wear.core.ContainerInfo
import androidx.glance.wear.core.WearWidgetParams
import androidx.glance.wear.tooling.preview.RectangularAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.RoundAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.SquircleAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.WearWidgetPreview
import com.parseus.codecinfo.data.CodecDrmCounts
import com.parseus.codecinfo.ui.theme.getCodecInfoColorScheme

private const val PREVIEW_DEVICE = "spec:width=1000dp,height=1000dp,dpi=320"

@Composable
private fun CodecInfoWidgetPreview(params: WearWidgetParams) {
    val context = LocalContext.current
    WearWidgetPreview(
        createCodecInfoWidgetDocument(
            context = context,
            counts = CodecDrmCounts(codecs = 48, drms = 2),
            colorScheme = getCodecInfoColorScheme(context, dynamicColor = false),
            isLarge = params.containerType == ContainerInfo.CONTAINER_TYPE_LARGE,
        ),
        params,
    )
}

@Preview(name = "Squircle", device = PREVIEW_DEVICE)
@Composable
private fun CodecInfoWidgetSquirclePreview(
    @PreviewParameter(SquircleAllWidgetPreviewParams::class) params: WearWidgetParams
) {
    CodecInfoWidgetPreview(params)
}

@Preview(name = "Round", device = PREVIEW_DEVICE)
@Composable
private fun CodecInfoWidgetRoundPreview(
    @PreviewParameter(RoundAllWidgetPreviewParams::class) params: WearWidgetParams
) {
    CodecInfoWidgetPreview(params)
}

// Source of res/drawable-nodpi/widget_preview_*.webp.
@Preview(name = "Picker image", device = PREVIEW_DEVICE)
@Composable
private fun CodecInfoWidgetPickerPreview(
    @PreviewParameter(RectangularAllWidgetPreviewParams::class) params: WearWidgetParams
) {
    CodecInfoWidgetPreview(params)
}
