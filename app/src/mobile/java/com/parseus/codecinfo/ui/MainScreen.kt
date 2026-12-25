package com.parseus.codecinfo.ui

import androidx.activity.compose.ReportDrawnWhen
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScrollState
import com.parseus.codecinfo.viewmodels.AppUpdateStatus
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    isWideScreen: Boolean,
    onTabChanged: (InfoType) -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareDialogClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemsViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    showWarning: Boolean = false,
    updateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    selectedItem: SimpleInfo? = null,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState { InfoType.INFO_TYPE_COUNT }
    val audioListState = rememberLazyListState()
    val videoListState = rememberLazyListState()
    val drmListState = rememberLazyListState()
    val listStates =
        remember(audioListState, videoListState, drmListState) {
            listOf(audioListState, videoListState, drmListState)
        }
    TrackScrollState(pagerState, "MainPager")
    val coroutineScope = rememberCoroutineScope()
    val searchScrollBehavior =
        if (!isWideScreen) SearchBarDefaults.enterAlwaysSearchBarScrollBehavior() else null
    val onFilterChanged =
        remember(viewModel, searchViewModel, context) {
            {
                viewModel.refreshCodecs(context)
                searchViewModel.refreshIfInitialized(context)
            }
        }

    MainScreenContent(
        pagerState = pagerState,
        scrollBehavior = searchScrollBehavior,
        topContent = {
            if (!isWideScreen) {
                ItemSearchBar(
                    viewModel = searchViewModel,
                    modifier = modifier,
                    isWideScreen = false,
                    showWarning = showWarning,
                    selectedItem = selectedItem,
                    scrollBehavior = searchScrollBehavior,
                    onItemClick = onItemClick,
                    onCopyName = onCopyName,
                    onCopyDetails = onCopyDetails,
                    onShare = onShare,
                    onSettingsClick = onSettingsClick,
                    onDeviceInfoClick = onDeviceInfoClick,
                    onDeviceIssuesClick = onDeviceIssuesClick,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onShareDialogClick = onShareDialogClick,
                )
                UpdateDownloadProgress(updateStatus)
            }
        },
        pagerContent = { page ->
            MainPagerContent(
                page = page,
                isActivePage = pagerState.settledPage == page,
                listState = listStates[page],
                viewModel = viewModel,
                selectedItem = selectedItem,
                onFilterChanged = onFilterChanged,
                onItemClick = onItemClick,
                onCopyName = onCopyName,
                onCopyDetails = onCopyDetails,
                onShare = onShare,
            )
        },
    )

    LaunchedEffect(pagerState, viewModel) {
        try {
            snapshotFlow { pagerState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { viewModel.setScrolling("MainPager", it) }
        } finally {
            viewModel.setScrolling("MainPager", false)
        }
    }

    val currentOnTabChanged by rememberUpdatedState(onTabChanged)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .collect { currentOnTabChanged(InfoType.fromInt(it)) }
    }

    LaunchedEffect(viewModel) {
        viewModel.selectTabFlow.collect { position ->
            if (position in 0 until InfoType.INFO_TYPE_COUNT) {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(position)
                }
            }
        }
    }
}

@Composable
private fun MainScreenContent(
    pagerState: PagerState,
    scrollBehavior: SearchBarScrollBehavior? = null,
    topContent: @Composable () -> Unit = {},
    pagerContent: @Composable (Int) -> Unit,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val showNavigationRail =
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isCompactHeight =
        !windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
    val shouldExpandRail =
        !isCompactHeight &&
            windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)

    val coroutineScope = rememberCoroutineScope()
    val currentPagerContent by rememberUpdatedState(pagerContent)
    val pager =
        remember(pagerState) {
            movableContentOf { pagerModifier: Modifier, userScrollEnabled: Boolean ->
                HorizontalPager(
                    state = pagerState,
                    modifier = pagerModifier,
                    userScrollEnabled = userScrollEnabled,
                ) { page ->
                    currentPagerContent(page)
                }
            }
        }

    if (showNavigationRail) {
        val railState =
            rememberWideNavigationRailState(
                initialValue =
                    if (shouldExpandRail) WideNavigationRailValue.Expanded
                    else WideNavigationRailValue.Collapsed
            )
        LaunchedEffect(shouldExpandRail) {
            if (shouldExpandRail) {
                railState.expand()
            } else {
                railState.collapse()
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            val railExpanded = railState.targetValue == WideNavigationRailValue.Expanded
            WideNavigationRail(
                state = railState,
                contentPadding = PaddingValues(top = 8.dp),
                header =
                    if (!isCompactHeight) {
                        {
                            TooltipIconButton(
                                painter =
                                    painterResource(
                                        if (railExpanded) R.drawable.ic_menu_open
                                        else R.drawable.ic_menu
                                    ),
                                contentDescription =
                                    stringResource(
                                        if (railExpanded) R.string.action_collapse_nav_rail
                                        else R.string.action_expand_nav_rail
                                    ),
                                modifier = Modifier.padding(start = 24.dp),
                                onClick = {
                                    coroutineScope.launch {
                                        if (railExpanded) railState.collapse()
                                        else railState.expand()
                                    }
                                },
                            )
                        }
                    } else {
                        null
                    },
            ) {
                InfoType.entries.forEach { infoType ->
                    val isSelected = pagerState.currentPage == infoType.tabPosition
                    WideNavigationRailItem(
                        selected = isSelected,
                        onClick = {
                            coroutineScope.launch { pagerState.scrollToPage(infoType.tabPosition) }
                        },
                        icon = {
                            Icon(
                                painter =
                                    painterResource(
                                        if (isSelected) infoType.tabIconResId
                                        else infoType.unselectedTabIconResId
                                    ),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(infoType.tabTextResId)) },
                        railExpanded = railExpanded,
                        modifier = Modifier.testTag("Tab_${infoType.name}"),
                    )
                }
            }

            pager(Modifier.weight(1f), false)
        }
    } else {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .then(
                        if (scrollBehavior != null) {
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            Modifier
                        }
                    )
        ) {
            topContent()
            pager(Modifier.weight(1f).testTag("MainPager"), true)
            ShortNavigationBar {
                InfoType.entries.forEach { infoType ->
                    val isSelected = pagerState.currentPage == infoType.tabPosition
                    ShortNavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(infoType.tabPosition)
                            }
                        },
                        icon = {
                            Icon(
                                painter =
                                    painterResource(
                                        if (isSelected) infoType.tabIconResId
                                        else infoType.unselectedTabIconResId
                                    ),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(infoType.tabTextResId)) },
                        modifier = Modifier.testTag("Tab_${infoType.name}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun MainPagerContent(
    page: Int,
    isActivePage: Boolean,
    listState: LazyListState,
    viewModel: ItemsViewModel,
    selectedItem: SimpleInfo?,
    onFilterChanged: () -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
) {
    val infoType = remember(page) { InfoType.fromInt(page) }
    val context = LocalContext.current

    LaunchedEffect(infoType) {
        when (infoType) {
            InfoType.Audio -> viewModel.updateAudioList(context)
            InfoType.Video -> viewModel.updateVideoList(context)
            InfoType.DRM -> viewModel.updateDrmList(context)
        }
    }

    val codecList by
        when (infoType) {
            InfoType.Audio -> viewModel.allAudioState.collectAsStateWithLifecycle()
            InfoType.Video -> viewModel.allVideoState.collectAsStateWithLifecycle()
            else -> remember { mutableStateOf(null) }
        }
    val drmList by
        if (infoType == InfoType.DRM) {
            viewModel.allDrmsState.collectAsStateWithLifecycle()
        } else {
            remember { mutableStateOf(null) }
        }

    val isLoading = if (infoType == InfoType.DRM) drmList == null else codecList == null
    ReportDrawnWhen { !isLoading }

    val onScrollStateChanged =
        remember(viewModel, infoType) {
            { isScrolling: Boolean ->
                viewModel.setScrolling("ItemList_${infoType.name}", isScrolling)
            }
        }
    val onVisibleItemsChanged =
        remember(viewModel, context) {
            { items: List<SimpleInfo> -> viewModel.prefetchVisibleItems(context, items) }
        }

    ItemScreen(
        infoType = infoType,
        listState = listState,
        codecList = codecList,
        drmList = drmList,
        selectedItem = selectedItem,
        isLoading =
            when (infoType) {
                InfoType.Audio,
                InfoType.Video -> codecList == null
                InfoType.DRM -> drmList == null
            },
        isActivePage = isActivePage,
        onScrollStateChanged = onScrollStateChanged,
        onVisibleItemsChanged = onVisibleItemsChanged,
        onFilterChanged = onFilterChanged,
        onItemClick = onItemClick,
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onShare = onShare,
    )
}

private val InfoType.unselectedTabIconResId: Int
    get() =
        when (this) {
            InfoType.Audio -> R.drawable.ic_audio_outlined
            InfoType.Video -> R.drawable.ic_video_outlined
            InfoType.DRM -> R.drawable.ic_lock_outlined
        }

@Preview(showBackground = true)
@Composable
private fun MainScreenPhonePreview() {
    CodecInfoTheme {
        Surface {
            MainScreenContent(
                pagerState = rememberPagerState { 3 },
                pagerContent = { page -> MainPagerContentPreviewItem(page) },
            )
        }
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1280dp,height=800dp,dpi=240",
    name = "Wide Tablet",
)
@Composable
private fun MainScreenWideTabletPreview() {
    CodecInfoTheme {
        Surface {
            MainScreenContent(
                pagerState = rememberPagerState { 3 },
                pagerContent = { page -> MainPagerContentPreviewItem(page) },
            )
        }
    }
}

@Composable
private fun MainPagerContentPreviewItem(page: Int) {
    val infoType = InfoType.fromInt(page)
    ItemScreen(
        infoType = infoType,
        codecList =
            if (infoType != InfoType.DRM)
                mutableObjectListOf(
                    CodecSimpleInfo(
                        0L,
                        "video/avc",
                        "c2.android.avc.decoder",
                        isAudio = false,
                        isEncoder = false,
                        isHardwareAccelereated = true,
                    )
                )
            else null,
        drmList =
            if (infoType == InfoType.DRM)
                mutableObjectListOf(
                    DrmSimpleInfo(
                        id = 0L,
                        drmName = "Widevine",
                        drmUuid = UUID.randomUUID(),
                    )
                )
            else null,
        isLoading = false,
        onItemClick = {},
        onCopyName = {},
        onCopyDetails = {},
        onShare = {},
    )
}
