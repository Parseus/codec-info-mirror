package com.parseus.codecinfo.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.withCodecInfoMono
import java.util.UUID

@Composable
fun TvCodecItem(
    codec: CodecSimpleInfo,
    showHwIcon: Boolean,
    onClick: (CodecSimpleInfo) -> Unit,
    onCopyName: (CodecSimpleInfo) -> Unit,
    onCopyDetails: (CodecSimpleInfo) -> Unit,
    onShare: (CodecSimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    highlightedId: AnnotatedString? = null,
    highlightedName: AnnotatedString? = null,
    warningPainter: Painter? = null,
    hardwarePainter: Painter? = null,
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val headlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface
        else MaterialTheme.colorScheme.secondary
    val overlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.primary
    val supportingColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.onSurfaceVariant

    val resources = LocalResources.current
    val copyNameLabel = stringResource(R.string.context_menu_copy_codec_name)
    val copyDetailsLabel = stringResource(R.string.context_menu_copy_codec_details)
    val shareLabel = stringResource(R.string.action_share)

    Box(
        modifier =
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = buildCodecRowContentDescription(resources, codec, showHwIcon)
                role = Role.Button
                customActions =
                    listOf(
                        CustomAccessibilityAction(copyNameLabel) {
                            onCopyName(codec)
                            true
                        },
                        CustomAccessibilityAction(copyDetailsLabel) {
                            onCopyDetails(codec)
                            true
                        },
                        CustomAccessibilityAction(shareLabel) {
                            onShare(codec)
                            true
                        },
                    )
            }
    ) {
        ListItem(
            modifier = modifier.fillMaxWidth(),
            selected = false,
            onClick = { onClick(codec) },
            onLongClick = { showMenu = true },
            scale = ListItemScale.None,
            headlineContent = {
                if (highlightedName != null) {
                    Text(
                        text = highlightedName,
                        color = headlineColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = codec.codecName,
                        color = headlineColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            },
            overlineContent = {
                if (highlightedId != null) {
                    Text(
                        text = highlightedId,
                        style = MaterialTheme.typography.labelSmall.withCodecInfoMono(),
                        color = overlineColor,
                    )
                } else {
                    Text(
                        text = codec.codecId,
                        style = MaterialTheme.typography.labelSmall.withCodecInfoMono(),
                        color = overlineColor,
                    )
                }
            },
            supportingContent = {
                Text(
                    text = stringResource(R.string.more_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                )
            },
            trailingContent = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (codec.isEncoder) R.string.encoder else R.string.decoder
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = supportingColor,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (codec.hasKnownProblem) {
                            Icon(
                                painter = warningPainter ?: painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                tint =
                                    if (isFocused) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (showHwIcon && codec.isHardwareAccelereated) {
                            Icon(
                                painter =
                                    hardwarePainter ?: painterResource(R.drawable.ic_hardware),
                                contentDescription = null,
                                tint = supportingColor,
                                modifier = Modifier.padding(start = 4.dp).size(20.dp),
                            )
                        }
                    }
                }
            },
            interactionSource = interactionSource,
        )

        if (showMenu) {
            val actions =
                remember(codec, onCopyName, onCopyDetails, onShare) {
                    listOf(
                        MenuAction(
                            label = R.string.context_menu_copy_codec_name,
                            icon = R.drawable.ic_copy,
                        ) {
                            onCopyName(codec)
                        },
                        MenuAction(
                            label = R.string.context_menu_copy_codec_details,
                            icon = R.drawable.ic_copy_all,
                        ) {
                            onCopyDetails(codec)
                        },
                        MenuAction(label = R.string.action_share, icon = R.drawable.ic_share) {
                            onShare(codec)
                        },
                    )
                }
            ItemActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                actions = actions,
            )
        }
    }
}

@Composable
fun TvDrmItem(
    drm: DrmSimpleInfo,
    onClick: (DrmSimpleInfo) -> Unit,
    onCopyName: (DrmSimpleInfo) -> Unit,
    onCopyDetails: (DrmSimpleInfo) -> Unit,
    onShare: (DrmSimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    highlightedName: AnnotatedString? = null,
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val headlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface
        else MaterialTheme.colorScheme.secondary
    val overlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.primary
    val supportingColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.onSurfaceVariant

    val resources = LocalResources.current
    val copyNameLabel = stringResource(R.string.context_menu_copy_drm_name)
    val copyDetailsLabel = stringResource(R.string.context_menu_copy_drm_details)
    val shareLabel = stringResource(R.string.action_share)

    Box(
        modifier =
            Modifier.semantics(mergeDescendants = true) {
                contentDescription =
                    resources.getString(R.string.drm_row_content_description, drm.drmName)
                role = Role.Button
                customActions =
                    listOf(
                        CustomAccessibilityAction(copyNameLabel) {
                            onCopyName(drm)
                            true
                        },
                        CustomAccessibilityAction(copyDetailsLabel) {
                            onCopyDetails(drm)
                            true
                        },
                        CustomAccessibilityAction(shareLabel) {
                            onShare(drm)
                            true
                        },
                    )
            }
    ) {
        ListItem(
            modifier = modifier.fillMaxWidth(),
            selected = false,
            onClick = { onClick(drm) },
            onLongClick = { showMenu = true },
            scale = ListItemScale.None,
            overlineContent = {
                Text(
                    text = stringResource(R.string.category_drm),
                    style = MaterialTheme.typography.labelSmall.withCodecInfoMono(),
                    color = overlineColor,
                )
            },
            headlineContent = {
                if (highlightedName != null) {
                    Text(
                        text = highlightedName,
                        color = headlineColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = drm.drmName,
                        color = headlineColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            },
            supportingContent = {
                Text(
                    text = stringResource(R.string.more_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                )
            },
            interactionSource = interactionSource,
        )

        if (showMenu) {
            val actions =
                remember(drm, onCopyName, onCopyDetails, onShare) {
                    listOf(
                        MenuAction(
                            label = R.string.context_menu_copy_drm_name,
                            icon = R.drawable.ic_copy,
                        ) {
                            onCopyName(drm)
                        },
                        MenuAction(
                            label = R.string.context_menu_copy_drm_details,
                            icon = R.drawable.ic_copy_all,
                        ) {
                            onCopyDetails(drm)
                        },
                        MenuAction(label = R.string.action_share, icon = R.drawable.ic_share) {
                            onShare(drm)
                        },
                    )
                }
            ItemActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                actions = actions,
            )
        }
    }
}

@Preview
@Composable
private fun TvCodecItemPreview() {
    CodecInfoTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Standard Decoder
            TvCodecItem(
                codec =
                    CodecSimpleInfo(
                        id = 1L,
                        codecId = "omx.google.h264.decoder",
                        codecName = "H.264 Decoder",
                        isAudio = false,
                        isEncoder = false,
                        isHardwareAccelereated = false,
                        hasKnownProblem = false,
                    ),
                showHwIcon = true,
                onClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
            )
            // Hardware Accelerated Encoder
            TvCodecItem(
                codec =
                    CodecSimpleInfo(
                        id = 2L,
                        codecId = "c2.android.avc.encoder",
                        codecName = "AVC Encoder",
                        isAudio = false,
                        isEncoder = true,
                        isHardwareAccelereated = true,
                        hasKnownProblem = false,
                    ),
                showHwIcon = true,
                onClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
            )
            // Item with Known Problem
            TvCodecItem(
                codec =
                    CodecSimpleInfo(
                        id = 3L,
                        codecId = "omx.google.aac.decoder",
                        codecName = "AAC Decoder",
                        isAudio = true,
                        isEncoder = false,
                        isHardwareAccelereated = false,
                        hasKnownProblem = true,
                    ),
                showHwIcon = true,
                onClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
            )
        }
    }
}

@Preview
@Composable
private fun TvDrmItemPreview() {
    CodecInfoTheme {
        TvDrmItem(
            drm =
                DrmSimpleInfo(
                    id = 1L,
                    drmName = "Widevine CDM",
                    drmUuid = UUID.randomUUID(),
                ),
            onClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}
