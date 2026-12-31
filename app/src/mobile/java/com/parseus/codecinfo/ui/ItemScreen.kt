package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packInts
import androidx.compose.ui.util.unpackInt1
import androidx.compose.ui.util.unpackInt2
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScrollState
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
    infoType: InfoType,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    codecList: ObjectList<CodecSimpleInfo>? = null,
    drmList: ObjectList<DrmSimpleInfo>? = null,
    onFilterChanged: () -> Unit = {},
    selectedItemProvider: () -> SimpleInfo? = { null },
    isLoading: Boolean = false,
    isActivePage: Boolean = true,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {},
) {
    val safeDrawing = WindowInsets.safeDrawing
    val horizontalInsets = safeDrawing.only(WindowInsetsSides.Horizontal)

    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val listSettings by
        if (isInspectionMode) {
            remember { mutableStateOf(ItemListSettings()) }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { ItemListSettings(it.showHwIcon, it.filterType, it.showHwCodecsOnly) }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(
                    initialValue =
                        remember(context) {
                            val s = context.settingsRepository.getSettingsSync()
                            ItemListSettings(s.showHwIcon, s.filterType, s.showHwCodecsOnly)
                        }
                )
        }
    val showHwIcon = listSettings.showHwIcon
    val filterType = listSettings.filterType
    val showHwCodecsOnly = listSettings.showHwCodecsOnly
    val isTwoPane = currentPaneDirective().hasTwoPanes

    if (isLoading) {
        ItemScreenSkeleton(modifier)
    } else {
        val activeList: ObjectList<out SimpleInfo>? =
            if (infoType == InfoType.DRM) drmList else codecList
        val itemsCount = activeList?.size ?: 0
        val exportItems = remember(activeList) { activeList?.asList().orEmpty() }
        val selection = LocalExportSelection.current?.takeIf { isActivePage && !it.searching }
        if (selection != null) {
            val key =
                if (infoType == InfoType.DRM) infoType.name
                else "${infoType.name}:$filterType:$showHwCodecsOnly"
            SideEffect(selection, key, exportItems) { selection.bind(key, exportItems) }
        }
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .windowInsetsPadding(horizontalInsets)
                    .selectAllForExport(selection),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                if (infoType != InfoType.DRM) {
                    CodecFilterChipRow(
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
                            Modifier.weight(1f)
                                .fillMaxWidth()
                                .windowInsetsPadding(safeDrawing.only(WindowInsetsSides.Bottom))
                                .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(72.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = MaterialShapes.SoftBurst.toShape(),
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(infoType.tabIconResId),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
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
                    }
                } else {
                    val cacheWindow = remember {
                        LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp)
                    }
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
                    LaunchedEffect(listState, isActivePage, activeList) {
                        if (!isActivePage || activeList == null || activeList.isEmpty())
                            return@LaunchedEffect
                        snapshotFlow {
                            if (listState.isScrollInProgress) {
                                -1L
                            } else {
                                val visible = listState.layoutInfo.visibleItemsInfo
                                if (visible.isEmpty()) -1L
                                else packInts(visible.first().index, visible.last().index)
                            }
                        }
                            .distinctUntilChanged()
                            .collectLatest { packedRange ->
                                if (packedRange == -1L) return@collectLatest
                                delay(ItemsViewModel.VISIBLE_PREFETCH_DEBOUNCE)
                                val startIndex = unpackInt1(packedRange).coerceAtLeast(0)
                                val endIndex =
                                    (unpackInt2(packedRange) +
                                            ItemsViewModel.VISIBLE_PREFETCH_LOOKAHEAD)
                                        .coerceAtMost(activeList.size - 1)
                                if (startIndex <= endIndex) {
                                    val visibleItems =
                                        ArrayList<SimpleInfo>(endIndex - startIndex + 1)
                                    for (i in startIndex..endIndex) {
                                        visibleItems.add(activeList[i])
                                    }
                                    currentOnVisibleItemsChanged(visibleItems)
                                }
                            }
                    }
                    val warningPainter =
                        if (infoType != InfoType.DRM) painterResource(R.drawable.ic_warning)
                        else null
                    val hardwarePainter =
                        if (infoType != InfoType.DRM && showHwIcon)
                            painterResource(R.drawable.ic_hardware)
                        else null
                    val chevronPainter =
                        if (!isTwoPane) painterResource(R.drawable.ic_chevron_right) else null
                    val resources = LocalResources.current
                    val activity = LocalActivity.current
                    val textMeasurer = rememberTextMeasurer(cacheSize = 0)
                    val codecRowResources =
                        if (infoType != InfoType.DRM) rememberCodecRowResources(resources, activity)
                        else null
                    val drmRowResources =
                        if (infoType == InfoType.DRM) rememberDrmRowResources(resources, activity)
                        else null
                    ExportSelectionActions(selection, exportItems)
                    LazyColumn(
                        modifier =
                            Modifier.weight(1f)
                                .fillMaxWidth()
                                .verticalInteractiveScrollbar(listState)
                                .focusRestorer()
                                .testTag("ItemList"),
                        state = listState,
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (infoType == InfoType.DRM) 8.dp else 4.dp,
                                bottom = 16.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        cacheWindow = cacheWindow,
                    ) {
                        if (infoType == InfoType.DRM) {
                            drmList?.let { list ->
                                val rowRes = checkNotNull(drmRowResources)
                                items(
                                    count = list.size,
                                    key = { index -> list[index].id },
                                    contentType = { "drm" },
                                ) { index ->
                                    val item = list[index]
                                    DrmItem(
                                        modifier =
                                            Modifier.selectForExport(selection, exportItems, item),
                                        drm = item,
                                        isTwoPane = isTwoPane,
                                        index = index,
                                        count = list.size,
                                        isSelectedProvider = {
                                            val selected = selection?.items
                                            if (
                                                !selected.isNullOrEmpty() &&
                                                    selection.source === exportItems
                                            ) {
                                                item in selected
                                            } else {
                                                isTwoPane && selectedItemProvider() == item
                                            }
                                        },
                                        isActiveDetailProvider =
                                            if (isTwoPane) {
                                                { selectedItemProvider() == item }
                                            } else {
                                                null
                                            },
                                        chevronPainter = chevronPainter,
                                        textMeasurer = textMeasurer,
                                        resources = resources,
                                        activity = activity,
                                        rowResources = rowRes,
                                        onClick = { onItemClick(item) },
                                        onCopyName = { onCopyName(item) },
                                        onCopyDetails = { onCopyDetails(item) },
                                        onShare = { onShare(item) },
                                    )
                                }
                            }
                        } else {
                            codecList?.let { list ->
                                val rowRes = checkNotNull(codecRowResources)
                                items(
                                    count = list.size,
                                    key = { index -> list[index].id },
                                    contentType = { "codec" },
                                ) { index ->
                                    val item = list[index]
                                    CodecItem(
                                        modifier =
                                            Modifier.animateItem()
                                                .selectForExport(selection, exportItems, item),
                                        codec = item,
                                        showHwIcon = showHwIcon,
                                        isTwoPane = isTwoPane,
                                        index = index,
                                        count = list.size,
                                        isSelectedProvider = {
                                            val selected = selection?.items
                                            if (
                                                !selected.isNullOrEmpty() &&
                                                    selection.source === exportItems
                                            ) {
                                                item in selected
                                            } else {
                                                isTwoPane && selectedItemProvider() == item
                                            }
                                        },
                                        isActiveDetailProvider =
                                            if (isTwoPane) {
                                                { selectedItemProvider() == item }
                                            } else {
                                                null
                                            },
                                        warningPainter = warningPainter,
                                        hardwarePainter = hardwarePainter,
                                        chevronPainter = chevronPainter,
                                        textMeasurer = textMeasurer,
                                        resources = resources,
                                        activity = activity,
                                        rowResources = rowRes,
                                        onClick = { onItemClick(item) },
                                        onCopyName = { onCopyName(item) },
                                        onCopyDetails = { onCopyDetails(item) },
                                        onShare = { onShare(item) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Immutable
private data class ItemListSettings(
    val showHwIcon: Boolean = true,
    val filterType: String = "2",
    val showHwCodecsOnly: Boolean = false,
)

@Composable
private fun CodecFilterChipRow(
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
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpressiveFilterChip(
            selected = filterType == "2",
            label = stringResource(R.string.filter_all),
            onClick = { onFilterTypeSelected("2") },
        )
        ExpressiveFilterChip(
            selected = filterType == "0",
            label = stringResource(R.string.filter_decoders),
            onClick = { onFilterTypeSelected("0") },
        )
        ExpressiveFilterChip(
            selected = filterType == "1",
            label = stringResource(R.string.filter_encoders),
            onClick = { onFilterTypeSelected("1") },
        )
        ExpressiveFilterChip(
            selected = showHwCodecsOnly,
            label = stringResource(R.string.filter_hardware_only),
            onClick = onToggleHwOnly,
        )
    }
}

@Composable
internal fun ExpressiveFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shapes = FilterChipDefaults.shapes(),
        colors = FilterChipDefaults.tonalFilterChipColors(),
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
    )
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
            onShare = {},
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
            onShare = {},
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@FormFactorPreviews
@Composable
private fun ItemScreenCodecPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.Video,
            codecList =
                mutableObjectListOf(
                    element1 =
                        CodecSimpleInfo(
                            id = 0L,
                            codecId = "video/avc",
                            codecName = "c2.android.avc.decoder",
                            isAudio = false,
                            isEncoder = false,
                            isHardwareAccelereated = true,
                        ),
                    element2 =
                        CodecSimpleInfo(
                            id = 1L,
                            codecId = "video/hevc",
                            codecName = "c2.android.hevc.encoder",
                            isAudio = false,
                            isEncoder = true,
                            isHardwareAccelereated = true,
                            hasKnownProblem = true,
                        ),
                    element3 =
                        CodecSimpleInfo(
                            id = 2L,
                            codecId = "audio/mp4a-latm",
                            codecName = "OMX.google.aac.decoder",
                            isAudio = true,
                            isEncoder = false,
                            isHardwareAccelereated = false,
                        ),
                ),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemScreenDrmPreview() {
    CodecInfoTheme {
        ItemScreen(
            infoType = InfoType.DRM,
            drmList =
                mutableObjectListOf(
                    element1 =
                        DrmSimpleInfo(
                            0L,
                            "Widevine",
                            UUID.randomUUID(),
                        ),
                    element2 =
                        DrmSimpleInfo(
                            id = 1L,
                            drmName = "ClearKey",
                            drmUuid = UUID.randomUUID(),
                        ),
                ),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemScreenSkeleton(modifier: Modifier = Modifier) {
    val skeletonCount = 10
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            userScrollEnabled = false,
        ) {
            items(skeletonCount) { index ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = skeletonCount),
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier.fillMaxWidth(0.25f)
                                        .height(12.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .shimmerEffect()
                            )
                            Box(
                                modifier =
                                    Modifier.size(48.dp, 18.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .shimmerEffect()
                            )
                        }
                        Box(
                            modifier =
                                Modifier.fillMaxWidth(0.65f)
                                    .height(20.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .shimmerEffect()
                        )
                    }
                }
            }
        }
    }
}
