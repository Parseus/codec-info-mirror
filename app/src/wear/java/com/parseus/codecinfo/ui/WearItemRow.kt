package com.parseus.codecinfo.ui

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearCardBorder
import com.parseus.codecinfo.ui.theme.wearCardColors
import com.parseus.codecinfo.utils.getHighlightedText

@Composable
fun TransformingLazyColumnItemScope.CodecItemRow(
    codec: CodecSimpleInfo,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    showHwIcon: Boolean = true,
    searchQuery: String = "",
    warningPainter: Painter? = null,
    hardwarePainter: Painter? = null,
    resources: Resources = LocalResources.current,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val hasSearchQuery = searchQuery.isNotBlank()

    val highlightedId =
        remember(codec.codecId, searchQuery, highlightColor) {
            if (hasSearchQuery) getHighlightedText(codec.codecId, searchQuery, highlightColor)
            else null
        }
    val highlightedName =
        remember(codec.codecName, searchQuery, highlightColor) {
            if (hasSearchQuery) getHighlightedText(codec.codecName, searchQuery, highlightColor)
            else null
        }

    TitleCard(
        onClick = onClick,
        enabled = !isAmbientMode,
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            if (highlightedId != null) {
                Text(
                    text = highlightedId,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = codec.codecId,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        time = {
            Text(
                text = stringResource(if (codec.isEncoder) R.string.encoder else R.string.decoder),
                color =
                    if (!isAmbientMode && codec.isEncoder) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
            )
        },
        subtitle = {
            if (highlightedName != null) {
                Text(
                    text = highlightedName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = codec.codecName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                .semantics {
                    contentDescription =
                        buildCodecRowContentDescription(resources, codec, showHwIcon)
                },
        transformation = SurfaceTransformation(transformationSpec),
    ) {
        if (
            !isAmbientMode && (showHwIcon && codec.isHardwareAccelereated || codec.hasKnownProblem)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (codec.hasKnownProblem) {
                    Icon(
                        painter = warningPainter ?: painterResource(R.drawable.ic_warning),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                if (showHwIcon && codec.isHardwareAccelereated) {
                    Icon(
                        painter = hardwarePainter ?: painterResource(R.drawable.ic_hardware),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.DrmItemRow(
    drm: DrmSimpleInfo,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    searchQuery: String = "",
    resources: Resources = LocalResources.current,
) {
    val highlightColor = MaterialTheme.colorScheme.primary

    val highlightedName =
        remember(drm.drmName, searchQuery, highlightColor) {
            if (searchQuery.isNotBlank())
                getHighlightedText(drm.drmName, searchQuery, highlightColor)
            else null
        }

    TitleCard(
        onClick = onClick,
        enabled = !isAmbientMode,
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            if (highlightedName != null) {
                Text(
                    text = highlightedName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = drm.drmName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                .semantics {
                    contentDescription =
                        resources.getString(R.string.drm_row_content_description, drm.drmName)
                },
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun CodecItemRowHighlightedPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                CodecItemRow(
                    codec =
                        CodecSimpleInfo(
                            id = 0L,
                            codecId = "video/avc",
                            codecName = "c2.android.avc.decoder",
                            isAudio = false,
                            isEncoder = false,
                            isHardwareAccelereated = true,
                            hasKnownProblem = true,
                        ),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                    searchQuery = "avc",
                )
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun DrmItemRowHighlightedPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                DrmItemRow(
                    drm =
                        DrmSimpleInfo(
                            id = 0L,
                            drmName = "Widevine",
                            drmUuid = java.util.UUID.randomUUID(),
                        ),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                    searchQuery = "vine",
                )
            }
        }
    }
}
