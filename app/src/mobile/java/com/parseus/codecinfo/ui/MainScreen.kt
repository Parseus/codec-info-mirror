package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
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
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// Forwards Activity-scoped ViewModels received from CodecInfoApp across Navigation 3 entries.
@SuppressLint("ComposeViewModelForwarding")
@Composable
fun MainScreen(
    showTopBar: Boolean,
    showBottomBar: Boolean,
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
    pagerState: PagerState = rememberPagerState { InfoType.INFO_TYPE_COUNT },
    viewModel: ItemsViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    searchListState: SearchListState = rememberSearchListState(),
    searchBarContent: (@Composable (SearchBarScrollBehavior?, Modifier) -> Unit)? = null,
    showWarning: Boolean = false,
    updateStatusFlow: StateFlow<AppUpdateStatus>? = null,
    selectedItemProvider: () -> SimpleInfo? = { null },
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val audioListState = rememberLazyListState()
    val videoListState = rememberLazyListState()
    val drmListState = rememberLazyListState()
    val listStates =
        remember(audioListState, videoListState, drmListState) {
            listOf(audioListState, videoListState, drmListState)
        }
    TrackScrollState(pagerState, "MainPager")
    val searchScrollBehavior =
        if (showTopBar) SearchBarDefaults.enterAlwaysSearchBarScrollBehavior() else null
    val onFilterChanged =
        remember(viewModel, searchViewModel, context) {
            {
                viewModel.refreshCodecs(context)
                searchViewModel.refreshIfInitialized(context)
            }
        }

    MainScreenContent(
        pagerState = pagerState,
        showTopBar = showTopBar,
        showBottomBar = showBottomBar,
        scrollBehavior = searchScrollBehavior,
        topContent = {
            if (showTopBar) {
                if (searchBarContent != null) {
                    searchBarContent(searchScrollBehavior, modifier)
                } else {
                    ItemSearchBar(
                        viewModel = searchViewModel,
                        searchListState = searchListState,
                        modifier = modifier,
                        isWideScreen = !showBottomBar,
                        showWarning = showWarning,
                        selectedItemProvider = selectedItemProvider,
                        scrollBehavior = searchScrollBehavior,
                        showFullscreenAction = showFullscreenAction,
                        isFullscreenMode = isFullscreenMode,
                        onItemClick = onItemClick,
                        onCopyName = onCopyName,
                        onCopyDetails = onCopyDetails,
                        onShare = onShare,
                        onSettingsClick = onSettingsClick,
                        onDeviceInfoClick = onDeviceInfoClick,
                        onDeviceIssuesClick = onDeviceIssuesClick,
                        onVoiceSearchClick = onVoiceSearchClick,
                        onShareDialogClick = onShareDialogClick,
                        onToggleFullscreen = onToggleFullscreen,
                    )
                }
                updateStatusFlow?.let { UpdateDownloadProgress(it) }
            }
        },
        pagerContent = { page ->
            MainPagerContent(
                page = page,
                isActivePage = pagerState.settledPage == page,
                listState = listStates[page],
                viewModel = viewModel,
                selectedItemProvider = selectedItemProvider,
                onFilterChanged = onFilterChanged,
                onItemClick = onItemClick,
                onCopyName = onCopyName,
                onCopyDetails = onCopyDetails,
                onShare = onShare,
            )
        },
    )

    val currentOnTabChanged by rememberUpdatedState(onTabChanged)
    LaunchedEffect(pagerState, viewModel) {
        launch {
            try {
                snapshotFlow { pagerState.isScrollInProgress }
                    .distinctUntilChanged()
                    .collect { viewModel.setScrolling("MainPager", it) }
            } finally {
                viewModel.setScrolling("MainPager", false)
            }
        }
        launch {
            snapshotFlow { pagerState.settledPage }
                .collect { currentOnTabChanged(InfoType.fromInt(it)) }
        }
        launch {
            viewModel.selectTabFlow.collectLatest { position ->
                if (position in 0 until InfoType.INFO_TYPE_COUNT) {
                    pagerState.animateScrollToPage(position)
                }
            }
        }
    }
}

@Composable
internal fun CodecInfoNavigationRail(
    pagerState: PagerState,
    railState: WideNavigationRailState,
    isCompactHeight: Boolean,
    modifier: Modifier = Modifier,
    onTabClick: (() -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val railExpanded = railState.targetValue == WideNavigationRailValue.Expanded

    WideNavigationRail(
        modifier = modifier,
        state = railState,
        contentPadding = PaddingValues(top = if (isCompactHeight) 8.dp else 12.dp),
        header =
            if (!isCompactHeight) {
                {
                    TooltipIconButton(
                        painter =
                            painterResource(
                                if (railExpanded) R.drawable.ic_menu_open else R.drawable.ic_menu
                            ),
                        contentDescription =
                            stringResource(
                                if (railExpanded) R.string.action_collapse_nav_rail
                                else R.string.action_expand_nav_rail
                            ),
                        modifier = Modifier.padding(start = 24.dp),
                        onClick = {
                            coroutineScope.launch {
                                if (railExpanded) railState.collapse() else railState.expand()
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
                    onTabClick?.invoke()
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
}

@Composable
private fun MainScreenContent(
    pagerState: PagerState,
    showTopBar: Boolean,
    showBottomBar: Boolean,
    scrollBehavior: SearchBarScrollBehavior? = null,
    topContent: @Composable () -> Unit = {},
    pagerContent: @Composable (Int) -> Unit,
) {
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

    if (!showTopBar && !showBottomBar) {
        pager(Modifier.fillMaxSize(), false)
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
            if (showTopBar) {
                topContent()
            }
            pager(Modifier.weight(1f).testTag("MainPager"), showBottomBar)
            if (showBottomBar) {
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
}

@SuppressLint("ComposeViewModelForwarding")
@Composable
private fun MainPagerContent(
    page: Int,
    isActivePage: Boolean,
    listState: LazyListState,
    viewModel: ItemsViewModel,
    selectedItemProvider: () -> SimpleInfo?,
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
        selectedItemProvider = selectedItemProvider,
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
@FormFactorPreviews
@Composable
private fun MainScreenPhonePreview() {
    CodecInfoTheme {
        Surface {
            MainScreenContent(
                pagerState = rememberPagerState { 3 },
                showTopBar = true,
                showBottomBar = true,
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
            val pagerState = rememberPagerState { 3 }
            val railState = rememberWideNavigationRailState(WideNavigationRailValue.Expanded)
            Row(modifier = Modifier.fillMaxSize()) {
                CodecInfoNavigationRail(
                    pagerState = pagerState,
                    railState = railState,
                    isCompactHeight = false,
                )
                MainScreenContent(
                    pagerState = pagerState,
                    showTopBar = false,
                    showBottomBar = false,
                    pagerContent = { page -> MainPagerContentPreviewItem(page) },
                )
            }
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
