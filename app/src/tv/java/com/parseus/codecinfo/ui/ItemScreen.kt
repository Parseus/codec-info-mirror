package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScrollState
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.utils.shimmerEffect
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
    onFilterChanged: () -> Unit = {},
    isLoading: Boolean = false,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {},
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val showHwIcon by
        if (isInspectionMode) {
            remember { mutableStateOf(true) }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { it.showHwIcon }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(initialValue = true)
        }
    val filterType by
        if (isInspectionMode) {
            remember { mutableStateOf("2") }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { it.filterType }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(
                    initialValue =
                        remember(context) {
                            context.settingsRepository.getSettingsSync().filterType
                        }
                )
        }
    val showHwCodecsOnly by
        if (isInspectionMode) {
            remember { mutableStateOf(false) }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { it.showHwCodecsOnly }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(
                    initialValue =
                        remember(context) {
                            context.settingsRepository.getSettingsSync().showHwCodecsOnly
                        }
                )
        }

    if (isLoading) {
        ItemScreenSkeleton(modifier = modifier)
    } else {
        val itemsCount = if (infoType == InfoType.DRM) drmList?.size ?: 0 else codecList?.size ?: 0
        Column(modifier = modifier.fillMaxSize()) {
            if (infoType != InfoType.DRM) {
                TvFilterChipRow(
                    filterType = filterType,
                    showHwCodecsOnly = showHwCodecsOnly,
                    onFilterTypeSelected = { newValue ->
                        if (newValue != filterType) {
                            coroutineScope.launch {
                                context.settingsRepository.setFilterType(newValue)
                                onFilterChanged()
                            }
                        }
                    },
                    onToggleHwOnly = {
                        coroutineScope.launch {
                            context.settingsRepository.setShowHwCodecsOnly(!showHwCodecsOnly)
                            onFilterChanged()
                        }
                    },
                )
            }

            if (itemsCount == 0) {
                Box(
                    modifier =
                        Modifier.weight(1f).fillMaxWidth().overscanSafePadding().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (infoType == InfoType.DRM) R.string.no_drms_available
                                else R.string.no_codecs_available
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                val listState = rememberLazyListState()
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
                val activeList: ObjectList<out SimpleInfo>? =
                    if (infoType == InfoType.DRM) drmList else codecList
                LaunchedEffect(listState, activeList) {
                    if (activeList == null || activeList.isEmpty()) return@LaunchedEffect
                    snapshotFlow {
                        if (listState.isScrollInProgress) {
                            null
                        } else {
                            val visible = listState.layoutInfo.visibleItemsInfo
                            if (visible.isEmpty()) null
                            else visible.first().index to visible.last().index
                        }
                    }
                        .distinctUntilChanged()
                        .collectLatest { range ->
                            if (range == null) return@collectLatest
                            delay(ItemsViewModel.VISIBLE_PREFETCH_DEBOUNCE)
                            val startIndex = range.first.coerceAtLeast(0)
                            val endIndex =
                                (range.second + ItemsViewModel.VISIBLE_PREFETCH_LOOKAHEAD)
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
                val warningPainter =
                    if (infoType != InfoType.DRM) painterResource(R.drawable.ic_warning) else null
                val hardwarePainter =
                    if (infoType != InfoType.DRM && showHwIcon)
                        painterResource(R.drawable.ic_hardware)
                    else null
                val cacheWindow = remember {
                    LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("ItemList"),
                    cacheWindow = cacheWindow,
                    state = listState,
                    contentPadding =
                        PaddingValues(
                            start = 58.dp,
                            end = 58.dp,
                            top = if (infoType == InfoType.DRM) 28.dp else 8.dp,
                            bottom = 28.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (infoType == InfoType.DRM) {
                        drmList?.let { list ->
                            items(
                                count = list.size,
                                key = { index -> list[index].id },
                                contentType = { "drm" },
                            ) { index ->
                                TvDrmItem(
                                    drm = list[index],
                                    onClick = onItemClick,
                                    onCopyName = onCopyName,
                                    onCopyDetails = onCopyDetails,
                                    onShare = onShare,
                                )
                            }
                        }
                    } else {
                        codecList?.let { list ->
                            items(
                                count = list.size,
                                key = { index -> list[index].id },
                                contentType = { "codec" },
                            ) { index ->
                                TvCodecItem(
                                    modifier = Modifier.animateItem(),
                                    codec = list[index],
                                    showHwIcon = showHwIcon,
                                    warningPainter = warningPainter,
                                    hardwarePainter = hardwarePainter,
                                    onClick = onItemClick,
                                    onCopyName = onCopyName,
                                    onCopyDetails = onCopyDetails,
                                    onShare = onShare,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvFilterChipRow(
    filterType: String,
    showHwCodecsOnly: Boolean,
    onFilterTypeSelected: (String) -> Unit,
    onToggleHwOnly: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 58.dp, end = 58.dp, top = 28.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TvFilterChip(
            selected = filterType == "2",
            label = stringResource(R.string.filter_all),
            onClick = { onFilterTypeSelected("2") },
        )
        TvFilterChip(
            selected = filterType == "0",
            label = stringResource(R.string.filter_decoders),
            onClick = { onFilterTypeSelected("0") },
        )
        TvFilterChip(
            selected = filterType == "1",
            label = stringResource(R.string.filter_encoders),
            onClick = { onFilterTypeSelected("1") },
        )
        TvFilterChip(
            selected = showHwCodecsOnly,
            label = stringResource(R.string.filter_hardware_only),
            onClick = onToggleHwOnly,
        )
    }
}

@Composable
internal fun TvFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon =
            if (selected) {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            } else {
                null
            },
        modifier = modifier,
    ) {
        Text(label)
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ItemScreenCodecPreview() {
    CodecInfoTheme {
        val codecList =
            mutableObjectListOf(
                CodecSimpleInfo(
                    id = 1,
                    codecId = "omx.google.h264.decoder",
                    codecName = "AVC",
                    isAudio = false,
                    isEncoder = false,
                    isHardwareAccelereated = false,
                )
            )
        ItemScreen(
            infoType = InfoType.Video,
            codecList = codecList,
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ItemScreenDrmPreview() {
    CodecInfoTheme {
        val drmList =
            mutableObjectListOf(
                DrmSimpleInfo(
                    id = 1,
                    drmName = "Widevine",
                    drmUuid = UUID.randomUUID(),
                )
            )
        ItemScreen(
            infoType = InfoType.DRM,
            drmList = drmList,
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ItemScreenEmptyPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.Video,
            codecList = mutableObjectListOf(),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ItemScreenSkeleton(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 58.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false,
    ) {
        items(6) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ClickableSurfaceDefaults.shape(MaterialTheme.shapes.medium),
                colors =
                    ClickableSurfaceDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                onClick = {},
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier =
                                Modifier.fillMaxWidth(0.2f)
                                    .height(12.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .shimmerEffect()
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier =
                                Modifier.fillMaxWidth(0.6f)
                                    .height(20.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .shimmerEffect()
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier =
                                Modifier.fillMaxWidth(0.3f)
                                    .height(14.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .shimmerEffect()
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            modifier =
                                Modifier.size(40.dp, 16.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .shimmerEffect()
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier =
                                Modifier.size(24.dp)
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .shimmerEffect()
                        )
                    }
                }
            }
        }
    }
}
