package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.shimmerEffect
import com.parseus.codecinfo.utils.TrackScrollState
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.UUID

@Composable
fun ItemScreen(
    modifier: Modifier = Modifier,
    infoType: InfoType,
    codecList: ObjectList<CodecSimpleInfo>? = null,
    drmList: ObjectList<DrmSimpleInfo>? = null,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    selectedItem: SimpleInfo? = null,
    isLoading: Boolean = false,
    isActivePage: Boolean = true,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {}
) {
    val safeDrawing = WindowInsets.safeDrawing
    val horizontalInsets = safeDrawing.only(WindowInsetsSides.Horizontal)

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
            val cacheWindow = remember { LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp) }
            TrackScrollState(listState, "ItemList")
            val currentOnScrollStateChanged by rememberUpdatedState(onScrollStateChanged)
            val currentOnVisibleItemsChanged by rememberUpdatedState(onVisibleItemsChanged)
            LaunchedEffect(listState) {
                try {
                    snapshotFlow { listState.isScrollInProgress }
                        .distinctUntilChanged()
                        .collect { currentOnScrollStateChanged(it) }
                } finally {
                    currentOnScrollStateChanged(false)
                }
            }
            val activeList: ObjectList<out SimpleInfo>? = if (infoType == InfoType.DRM) drmList else codecList
            LaunchedEffect(listState, isActivePage, activeList) {
                if (!isActivePage || activeList == null || activeList.isEmpty()) return@LaunchedEffect
                snapshotFlow {
                    if (listState.isScrollInProgress) {
                        null
                    } else {
                        val visible = listState.layoutInfo.visibleItemsInfo
                        if (visible.isEmpty()) null else visible.first().index to visible.last().index
                    }
                }
                    .distinctUntilChanged()
                    .collectLatest { range ->
                        if (range == null) return@collectLatest
                        delay(ItemsViewModel.VISIBLE_PREFETCH_DEBOUNCE)
                        val startIndex = range.first.coerceAtLeast(0)
                        val endIndex = (range.second + ItemsViewModel.VISIBLE_PREFETCH_LOOKAHEAD)
                            .coerceAtMost(activeList.size - 1)
                        if (startIndex <= endIndex) {
                            val visibleItems = ArrayList<SimpleInfo>(endIndex - startIndex + 1)
                            for (i in startIndex..endIndex) {
                                visibleItems.add(activeList[i])
                            }
                            currentOnVisibleItemsChanged(visibleItems)
                        }
                    }
            }
            val warningPainter = if (infoType != InfoType.DRM) painterResource(R.drawable.ic_warning) else null
            val hardwarePainter = if (infoType != InfoType.DRM && showHwIcon) painterResource(R.drawable.ic_hardware) else null
            val chevronPainter = if (!isTwoPane) painterResource(R.drawable.ic_chevron_right) else null
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(horizontalInsets)
                    .focusRestorer()
                    .testTag("ItemList"),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                cacheWindow = cacheWindow
            ) {
                if (infoType == InfoType.DRM) {
                    drmList?.let { list ->
                        items(
                            count = list.size,
                            key = { index -> list[index].id },
                            contentType = { "drm" }
                        ) { index ->
                            val item = list[index]
                            DrmItem(
                                drm = item,
                                isTwoPane = isTwoPane,
                                index = index,
                                count = list.size,
                                isSelected = isTwoPane && selectedItem == item,
                                chevronPainter = chevronPainter,
                                onClick = { onItemClick(item) },
                                onCopyName = { onCopyName(item) },
                                onCopyDetails = { onCopyDetails(item) },
                                onShare = { onShare(item) }
                            )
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
                            CodecItem(
                                codec = item,
                                showHwIcon = showHwIcon,
                                isTwoPane = isTwoPane,
                                index = index,
                                count = list.size,
                                isSelected = isTwoPane && selectedItem == item,
                                warningPainter = warningPainter,
                                hardwarePainter = hardwarePainter,
                                chevronPainter = chevronPainter,
                                onClick = { onItemClick(item) },
                                onCopyName = { onCopyName(item) },
                                onCopyDetails = { onCopyDetails(item) },
                                onShare = { onShare(item) }
                            )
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

@Preview(showBackground = true)
@Composable
fun ItemScreenSkeleton(modifier: Modifier = Modifier) {
    val skeletonCount = 10
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        userScrollEnabled = false
    ) {
        items(skeletonCount) { index ->
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = index, count = skeletonCount),
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.25f)
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp, 18.dp)
                                .clip(MaterialTheme.shapes.small)
                                .shimmerEffect()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(20.dp)
                            .clip(MaterialTheme.shapes.small)
                            .shimmerEffect()
                    )
                }
            }
        }
    }
}