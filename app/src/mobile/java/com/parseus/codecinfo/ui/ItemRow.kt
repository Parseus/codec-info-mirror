package com.parseus.codecinfo.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getHighlightedText
import com.parseus.codecinfo.utils.isInTwoPaneMode
import com.parseus.codecinfo.utils.toAnnotatedString
import java.util.UUID

@Composable
fun CodecItem(
    modifier: Modifier = Modifier,
    codec: CodecSimpleInfo,
    searchQuery: String = "",
    onClick: (CodecSimpleInfo) -> Unit,
    onCopyName: (CodecSimpleInfo) -> Unit,
    onCopyDetails: (CodecSimpleInfo) -> Unit,
    onShare: (CodecSimpleInfo) -> Unit
) {
    val context = LocalContext.current
    val isTwoPane = remember { context.isInTwoPaneMode() }
    val settings = context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val showHwIcon = settings.value.showHwIcon
    var showMenu by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightedId = remember(codec.codecId, searchQuery, primaryColor) {
        getHighlightedText(codec.codecId, searchQuery, primaryColor).toAnnotatedString()
    }
    val highlightedName = remember(codec.codecName, searchQuery, primaryColor) {
        getHighlightedText(codec.codecName, searchQuery, primaryColor).toAnnotatedString()
    }

    val contentDesc = stringResource(
        id = when {
            showHwIcon && codec.isHardwareAccelereated && codec.hasKnownProblem -> R.string.codec_row_hw_accelerated_with_issue_content_description
            showHwIcon && codec.isHardwareAccelereated -> R.string.codec_row_hw_accelerated_content_description
            codec.hasKnownProblem -> R.string.codec_row_with_issue_content_description
            else -> R.string.codec_row_content_description
        },
        stringResource(if (codec.isAudio) R.string.category_audio else R.string.category_video),
        stringResource(if (codec.isEncoder) R.string.encoder else R.string.decoder),
        codec.codecName,
        codec.codecId
    )

    Box {
        ListItem(
            modifier = modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = contentDesc
                    role = Role.Button
                }
                .combinedClickable(
                    onClick = { onClick(codec) },
                    onLongClick = { showMenu = true }
                )
                .pointerHoverIcon(PointerIcon.Hand),
            overlineContent = {
                Text(
                    text = highlightedId,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            headlineContent = {
                Text(
                    text = highlightedName,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            trailingContent = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(if (codec.isEncoder) R.string.encoder else R.string.decoder),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (codec.hasKnownProblem) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (showHwIcon && codec.isHardwareAccelereated) {
                            Icon(
                                painter = painterResource(R.drawable.ic_hardware),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_codec_name)) },
                onClick = { onCopyName(codec); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_codec_details)) },
                onClick = { onCopyDetails(codec); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = { onShare(codec); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_share), contentDescription = null)
                }
            )
        }
    }
}

@Composable
fun DrmItem(
    modifier: Modifier = Modifier,
    drm: DrmSimpleInfo,
    searchQuery: String = "",
    onClick: (DrmSimpleInfo) -> Unit,
    onCopyName: (DrmSimpleInfo) -> Unit,
    onCopyDetails: (DrmSimpleInfo) -> Unit,
    onShare: (DrmSimpleInfo) -> Unit
) {
    val context = LocalContext.current
    val isTwoPane = remember { context.isInTwoPaneMode() }
    var showMenu by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightedName = remember(drm.drmName, searchQuery, primaryColor) {
        getHighlightedText(drm.drmName, searchQuery, primaryColor).toAnnotatedString()
    }

    val contentDesc = stringResource(R.string.drm_row_content_description, drm.drmName)

    Box {
        ListItem(
            modifier = modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = contentDesc
                    role = Role.Button
                }
                .combinedClickable(
                    onClick = { onClick(drm) },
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
                Text(
                    text = highlightedName,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_drm_name)) },
                onClick = { onCopyName(drm); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_drm_details)) },
                onClick = { onCopyDetails(drm); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = { onShare(drm); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_share), contentDescription = null)
                }
            )
        }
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
            onClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}