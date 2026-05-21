package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.isInTwoPaneMode
import java.util.UUID

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ItemScreen(
    modifier: Modifier = Modifier,
    infoType: InfoType,
    codecList: ObjectList<CodecSimpleInfo>? = null,
    drmList: ObjectList<DrmSimpleInfo>? = null,
    onItemClick: (Any) -> Unit,
    onCopyName: (Any) -> Unit,
    onCopyDetails: (Any) -> Unit,
    onShare: (Any) -> Unit,
    isLoading: Boolean = false
) {
    val safeDrawing = WindowInsets.safeDrawing
    val horizontalInsets = safeDrawing.only(WindowInsetsSides.Horizontal)
    val bottomPadding = safeDrawing.asPaddingValues().calculateBottomPadding()

    if (isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(horizontalInsets)
                .windowInsetsPadding(safeDrawing.only(WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.Center
        ) {
            LoadingIndicator()
        }
    } else {
        val itemsCount = if (infoType == InfoType.DRM) drmList?.size ?: 0 else codecList?.size ?: 0
        if (itemsCount == 0) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(horizontalInsets)
                    .windowInsetsPadding(safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(if (infoType == InfoType.DRM) R.string.no_drms_available else R.string.no_codecs_available),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(horizontalInsets),
                contentPadding = PaddingValues(bottom = bottomPadding + 16.dp)
            ) {
                items(
                    count = itemsCount,
                    key = { index ->
                        if (infoType == InfoType.DRM) drmList!![index].id else codecList!![index].id
                    }
                ) { index ->
                    val item = if (infoType == InfoType.DRM) drmList!![index] else codecList!![index]
                    if (item is CodecSimpleInfo) {
                        CodecItem(
                            codec = item,
                            onClick = { onItemClick(item) },
                            onCopyName = { onCopyName(item) },
                            onCopyDetails = { onCopyDetails(item) },
                            onShare = { onShare(item) }
                        )
                    } else if (item is DrmSimpleInfo) {
                        DrmItem(
                            drm = item,
                            onClick = { onItemClick(item) },
                            onCopyName = { onCopyName(item) },
                            onCopyDetails = { onCopyDetails(item) },
                            onShare = { onShare(item) }
                        )
                    }
                    if (index < itemsCount - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CodecItem(
    modifier: Modifier = Modifier,
    codec: CodecSimpleInfo,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val isTwoPane = remember { context.isInTwoPaneMode() }
    val showHwIcon = remember { context.settingsRepository.getSettingsSync().showHwIcon }
    var showMenu by remember { mutableStateOf(false) }

    Box {
        ListItem(
            modifier = modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .pointerHoverIcon(PointerIcon.Hand),
            overlineContent = {
                Text(
                    text = codec.codecId,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            headlineContent = {
                Text(
                    text = codec.codecName,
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
                                modifier = Modifier.padding(start = 4.dp).size(20.dp)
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
                onClick = { onCopyName(); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_codec_details)) },
                onClick = { onCopyDetails(); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = { onShare(); showMenu = false },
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
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val isTwoPane = remember { context.isInTwoPaneMode() }
    var showMenu by remember { mutableStateOf(false) }

    Box {
        ListItem(
            modifier = modifier
                .fillMaxWidth()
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
                Text(
                    text = drm.drmName,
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
                onClick = { onCopyName(); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.context_menu_copy_drm_details)) },
                onClick = { onCopyDetails(); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = { onShare(); showMenu = false },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_share), contentDescription = null)
                }
            )
        }
    }
}

@Preview(showBackground = true, name = "Loading State")
@Composable
private fun ItemScreenLoadingPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.Video,
            isLoading = true,
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}

@Preview(showBackground = true, name = "Empty State")
@Composable
private fun ItemScreenEmptyPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.Video,
            codecList = mutableObjectListOf(),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun ItemScreenCodecPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.Video,
            codecList = mutableObjectListOf(
                element1 = CodecSimpleInfo(
                    id = 0L,
                    codecId = "video/avc",
                    codecName = "c2.android.avc.decoder",
                    isAudio = false,
                    isEncoder = false,
                    isHardwareAccelereated = true
                ),
                element2 = CodecSimpleInfo(
                    id = 1L,
                    codecId = "video/hevc",
                    codecName = "c2.android.hevc.encoder",
                    isAudio = false,
                    isEncoder = true,
                    isHardwareAccelereated = true,
                    hasKnownProblem = true
                ),
                element3 = CodecSimpleInfo(
                    id = 2L,
                    codecId = "audio/mp4a-latm",
                    codecName = "OMX.google.aac.decoder",
                    isAudio = true,
                    isEncoder = false,
                    isHardwareAccelereated = false
                )
            ),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemScreenDrmPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.DRM,
            drmList = mutableObjectListOf(
                element1 = DrmSimpleInfo(
                    0L,
                    "Widevine",
                    UUID.randomUUID()
                ),
                element2 = DrmSimpleInfo(
                    id = 1L,
                    drmName = "ClearKey",
                    drmUuid = UUID.randomUUID()
                )
            ),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {}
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