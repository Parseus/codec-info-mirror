package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.shimmerEffect
import com.parseus.codecinfo.utils.TrackScrollState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.UUID

@Composable
fun ItemScreen(
    modifier: Modifier = Modifier,
    textMeasurer: TextMeasurer,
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

    val context = LocalContext.current
    val showHwIcon by remember(context) {
        context.settingsRepository.settingsStateFlow
            .map { it.showHwIcon }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    val windowSize = currentWindowAdaptiveInfoV2()
    val isTwoPane = windowSize.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    if (isLoading) {
        ItemScreenSkeleton(modifier)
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
            val listState = rememberLazyListState()
            TrackScrollState(listState, "ItemList")
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(horizontalInsets),
                state = listState,
                contentPadding = PaddingValues(bottom = bottomPadding + 16.dp)
            ) {
                if (infoType == InfoType.DRM) {
                    drmList?.let { list ->
                        items(
                            count = list.size,
                            key = { index -> list[index].id },
                            contentType = { "drm" }
                        ) { index ->
                            val item = list[index]
                            val onItemClickStable = remember(item) { { onItemClick(item) } }
                            val onCopyNameStable = remember(item) { { onCopyName(item) } }
                            val onCopyDetailsStable = remember(item) { { onCopyDetails(item) } }
                            val onShareStable = remember(item) { { onShare(item) } }
                            DrmItem(
                                drm = item,
                                isTwoPane = isTwoPane,
                                textMeasurer = textMeasurer,
                                onClick = onItemClickStable,
                                onCopyName = onCopyNameStable,
                                onCopyDetails = onCopyDetailsStable,
                                onShare = onShareStable
                            )
                            if (index < list.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                } else {
                    codecList?.let { list ->
                        items(
                            count = list.size,
                            key = { index -> list[index].id },
                            contentType = { "codec" }
                        ) { index ->
                            val item = list[index]
                            val onItemClickStable = remember(item) { { onItemClick(item) } }
                            val onCopyNameStable = remember(item) { { onCopyName(item) } }
                            val onCopyDetailsStable = remember(item) { { onCopyDetails(item) } }
                            val onShareStable = remember(item) { { onShare(item) } }
                            CodecItem(
                                codec = item,
                                showHwIcon = showHwIcon,
                                isTwoPane = isTwoPane,
                                textMeasurer = textMeasurer,
                                onClick = onItemClickStable,
                                onCopyName = onCopyNameStable,
                                onCopyDetails = onCopyDetailsStable,
                                onShare = onShareStable
                            )
                            if (index < list.size - 1) {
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
    }
}

@Preview(showBackground = true, name = "Loading State")
@Composable
private fun ItemScreenLoadingPreview() {
    CodecInfoTheme {
        ItemScreen(
            textMeasurer = rememberTextMeasurer(),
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
            textMeasurer = rememberTextMeasurer(),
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
            textMeasurer = rememberTextMeasurer(),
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
            textMeasurer = rememberTextMeasurer(),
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

@Preview(showBackground = true)
@Composable
fun ItemScreenSkeleton(modifier: Modifier = Modifier) {
    val bottomPadding = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
        userScrollEnabled = false
    ) {
        items(10) {
            Column {
                ListItem(
                    modifier = Modifier.fillMaxWidth(),
                    overlineContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.2f)
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                        )
                    },
                    headlineContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(20.dp)
                                .clip(MaterialTheme.shapes.small)
                                .shimmerEffect()
                        )
                    },
                    supportingContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.3f)
                                .height(14.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                        )
                    },
                    trailingContent = {
                        Box(
                            modifier = Modifier
                                .size(40.dp, 24.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}