package com.parseus.codecinfo.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.AutoResizeText
import com.parseus.codecinfo.utils.getHighlightedText
import com.parseus.codecinfo.utils.toAnnotatedString
import java.util.UUID

@Composable
fun CodecItem(
    modifier: Modifier = Modifier,
    codec: CodecSimpleInfo,
    showHwIcon: Boolean,
    isTwoPane: Boolean,
    searchQuery: String = "",
    textMeasurer: TextMeasurer,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightedId = remember(codec.codecId, searchQuery, primaryColor) {
        if (searchQuery.isBlank()) {
            AnnotatedString(codec.codecId)
        } else {
            getHighlightedText(codec.codecId, searchQuery, primaryColor).toAnnotatedString()
        }
    }
    val highlightedName = remember(codec.codecName, searchQuery, primaryColor) {
        if (searchQuery.isBlank()) {
            AnnotatedString(codec.codecName)
        } else {
            getHighlightedText(codec.codecName, searchQuery, primaryColor).toAnnotatedString()
        }
    }

    val resources = LocalResources.current
    val configuration = LocalConfiguration.current

    val contentDesc = remember(codec, showHwIcon, configuration) {
        val category = resources.getString(if (codec.isAudio) R.string.category_audio else R.string.category_video)
        val type = resources.getString(if (codec.isEncoder) R.string.encoder else R.string.decoder)

        resources.getString(
            when {
                showHwIcon && codec.isHardwareAccelereated && codec.hasKnownProblem -> R.string.codec_row_hw_accelerated_with_issue_content_description
                showHwIcon && codec.isHardwareAccelereated -> R.string.codec_row_hw_accelerated_content_description
                codec.hasKnownProblem -> R.string.codec_row_with_issue_content_description
                else -> R.string.codec_row_content_description
            },
            category, type, codec.codecName, codec.codecId
        )
    }

    Box {
        // Custom layout is used instead of a ListItem in order to give codec name much space
        // (just like it was done before migration to Compose via ConstraintLayout).
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = contentDesc
                    role = Role.Button
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .pointerHoverIcon(PointerIcon.Hand)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoResizeText(
                    text = highlightedId,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(if (codec.isEncoder) R.string.encoder else R.string.decoder),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoResizeText(
                    text = highlightedName,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleMedium,
                    textMeasurer = textMeasurer,
                    modifier = Modifier.weight(1f)
                )

                val showWarningIcon = codec.hasKnownProblem
                val showHardwareIcon = showHwIcon && codec.isHardwareAccelereated
                if (showWarningIcon || showHardwareIcon) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        if (showWarningIcon) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (showHardwareIcon) {
                            Icon(
                                painter = painterResource(R.drawable.ic_hardware),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(start = if (showWarningIcon) 4.dp else 0.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            }

            if (!isTwoPane) {
                Text(
                    text = stringResource(R.string.more_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ItemActionMenu(
            expanded = showMenu,
            isDrm = false,
            onDismissRequest = { showMenu = false },
            onCopyName = { onCopyName(); showMenu = false },
            onCopyDetails = { onCopyDetails(); showMenu = false },
            onShare = { onShare(); showMenu = false }
        )
    }
}

@Composable
fun DrmItem(
    modifier: Modifier = Modifier,
    drm: DrmSimpleInfo,
    isTwoPane: Boolean,
    searchQuery: String = "",
    textMeasurer: TextMeasurer,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightedName = remember(drm.drmName, searchQuery, primaryColor) {
        if (searchQuery.isBlank()) {
            AnnotatedString(drm.drmName)
        } else {
            getHighlightedText(drm.drmName, searchQuery, primaryColor).toAnnotatedString()
        }
    }

    val resources = LocalResources.current
    val contentDesc = remember(drm.drmName) {
        resources.getString(R.string.drm_row_content_description, drm.drmName)
    }

    Box {
        ListItem(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = contentDesc
                    role = Role.Button
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .pointerHoverIcon(PointerIcon.Hand),
            overlineContent = {
                Text(
                    text = stringResource(R.string.category_drm),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            headlineContent = {
                AutoResizeText(
                    text = highlightedName,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,
                    textMeasurer = textMeasurer
                )
            },
            supportingContent = if (!isTwoPane) {
                {
                    Text(
                        text = stringResource(R.string.more_info),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else null,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )

        ItemActionMenu(
            expanded = showMenu,
            isDrm = true,
            onDismissRequest = { showMenu = false },
            onCopyName = { onCopyName(); showMenu = false },
            onCopyDetails = { onCopyDetails(); showMenu = false },
            onShare = { onShare(); showMenu = false }
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CodecItemPreview() {
    CodecInfoTheme {
        CodecItem(
            codec = CodecSimpleInfo(
                id = 1L,
                codecId = "video/hevc",
                codecName = "c2.android.hevc.encoder",
                isAudio = false,
                isEncoder = true,
                isHardwareAccelereated = true,
                hasKnownProblem = true
            ),
            showHwIcon = true,
            isTwoPane = false,
            textMeasurer = rememberTextMeasurer(),
            onClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DrmItemPreview() {
    CodecInfoTheme {
        DrmItem(
            drm = DrmSimpleInfo(
                id = 0L,
                drmName = "Widevine",
                drmUuid = UUID.randomUUID()
            ),
            isTwoPane = false,
            textMeasurer = rememberTextMeasurer(),
            onClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}