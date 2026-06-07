package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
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
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getHighlightedText
import com.parseus.codecinfo.utils.toAnnotatedString

@Composable
fun TransformingLazyColumnItemScope.CodecItemRow(
    codec: CodecSimpleInfo,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    showHwIcon: Boolean = true,
    searchQuery: String = ""
) {
    val resources = LocalResources.current
    val highlightColor = MaterialTheme.colorScheme.primary.toArgb()

    val highlightedId = remember(codec.codecId, searchQuery, highlightColor) {
        getHighlightedText(codec.codecId, searchQuery, highlightColor).toAnnotatedString()
    }
    val highlightedName = remember(codec.codecName, searchQuery, highlightColor) {
        getHighlightedText(codec.codecName, searchQuery, highlightColor).toAnnotatedString()
    }

    val contentDesc = remember(codec) {
        val category = resources.getString(if (codec.isAudio) R.string.category_audio else R.string.category_video)
        val type = resources.getString(if (codec.isEncoder) R.string.encoder else R.string.decoder)

        resources.getString(
            when {
                codec.isHardwareAccelereated && codec.hasKnownProblem -> R.string.codec_row_hw_accelerated_with_issue_content_description
                codec.isHardwareAccelereated -> R.string.codec_row_hw_accelerated_content_description
                codec.hasKnownProblem -> R.string.codec_row_with_issue_content_description
                else -> R.string.codec_row_content_description
            },
            category, type, codec.codecName, codec.codecId
        )
    }

    TitleCard(
        onClick = onClick,
        title = {
            Text(
                text = highlightedId,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        subtitle = {
            Text(
                text = highlightedName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .semantics {
                contentDescription = contentDesc
            },
        transformation = SurfaceTransformation(transformationSpec)
    ) {
        if (!isAmbientMode && (showHwIcon && codec.isHardwareAccelereated || codec.hasKnownProblem)) {
            Row {
                if (codec.hasKnownProblem) {
                    Icon(
                        painter = painterResource(R.drawable.ic_warning),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                if (showHwIcon && codec.isHardwareAccelereated) {
                    Icon(
                        painter = painterResource(R.drawable.ic_hardware),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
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
    searchQuery: String = ""
) {
    val resources = LocalResources.current
    val highlightColor = MaterialTheme.colorScheme.primary.toArgb()

    val highlightedName = remember(drm.drmName, searchQuery, highlightColor) {
        getHighlightedText(drm.drmName, searchQuery, highlightColor).toAnnotatedString()
    }

    val contentDesc = remember(drm.drmName) {
        resources.getString(R.string.drm_row_content_description, drm.drmName)
    }
    TitleCard(
        onClick = onClick,
        title = {
            Text(
                text = highlightedName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .semantics {
                contentDescription = contentDesc
            },
        transformation = SurfaceTransformation(transformationSpec)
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
                    codec = CodecSimpleInfo(
                        id = 0L,
                        codecId = "video/avc",
                        codecName = "c2.android.avc.decoder",
                        isAudio = false,
                        isEncoder = false,
                        isHardwareAccelereated = true,
                        hasKnownProblem = true
                    ),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                    searchQuery = "avc"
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
                    drm = DrmSimpleInfo(
                        id = 0L,
                        drmName = "Widevine",
                        drmUuid = java.util.UUID.randomUUID()
                    ),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                    searchQuery = "vine"
                )
            }
        }
    }
}
