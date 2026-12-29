package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.HorizontalPagerScaffold
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.utils.TrackScrollState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun WearHomePager(
    audioList: ObjectList<CodecSimpleInfo>?,
    videoList: ObjectList<CodecSimpleInfo>?,
    drmList: ObjectList<DrmSimpleInfo>?,
    isAmbientMode: Boolean,
    showHwIcon: Boolean,
    selectTabFlow: Flow<Int>,
    onLoadItems: (InfoType) -> Unit,
    onCurrentPageChanged: (Int) -> Unit,
    onScrollStateChanged: (String, Boolean) -> Unit,
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onMoreActionClick: (MoreAction) -> Unit,
    modifier: Modifier = Modifier,
    hasDeviceIssues: Boolean = false,
) {
    val pagerState =
        rememberPagerState(initialPage = InfoType.currentInfoType.tabPosition) {
            InfoType.INFO_TYPE_COUNT + 1
        }
    TrackScrollState(pagerState, "WearHomePager")

    val currentOnCurrentPageChanged = rememberUpdatedState(onCurrentPageChanged)
    val currentOnScrollStateChanged = rememberUpdatedState(onScrollStateChanged)

    LaunchedEffect(pagerState, selectTabFlow) {
        launch {
            try {
                snapshotFlow { pagerState.isScrollInProgress }
                    .distinctUntilChanged()
                    .collect { currentOnScrollStateChanged.value("WearHomePager", it) }
            } finally {
                currentOnScrollStateChanged.value("WearHomePager", false)
            }
        }
        launch {
            snapshotFlow { pagerState.currentPage }
                .collect { page ->
                    currentOnCurrentPageChanged.value(page)
                    if (page < InfoType.INFO_TYPE_COUNT) {
                        InfoType.currentInfoType = InfoType.fromInt(page)
                    }
                }
        }
        launch {
            selectTabFlow.collect { position ->
                if (position in 0 until InfoType.INFO_TYPE_COUNT) {
                    pagerState.scrollToPage(position)
                }
            }
        }
    }

    HorizontalPagerScaffold(
        pagerState = pagerState,
        modifier = modifier.fillMaxSize(),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().testTag("WearPager"),
            userScrollEnabled = !isAmbientMode,
        ) { page ->
            AnimatedPage(pageIndex = page, pagerState = pagerState) {
                if (page < InfoType.INFO_TYPE_COUNT) {
                    val infoType = InfoType.fromInt(page)
                    LaunchedEffect(infoType) { onLoadItems(infoType) }
                    val codecList =
                        when (infoType) {
                            InfoType.Audio -> audioList
                            InfoType.Video -> videoList
                            InfoType.DRM -> null
                        }
                    val onListScrollStateChanged =
                        remember(infoType, onScrollStateChanged) {
                            { isScrolling: Boolean ->
                                onScrollStateChanged("WearItemList_${infoType.name}", isScrolling)
                            }
                        }
                    WearItemScreenContent(
                        infoType = infoType,
                        codecList = codecList,
                        drmList = if (infoType == InfoType.DRM) drmList else null,
                        isAmbientMode = isAmbientMode,
                        onItemClick = onItemClick,
                        showHwIcon = showHwIcon,
                        isActivePage = pagerState.settledPage == page,
                        onScrollStateChanged = onListScrollStateChanged,
                        onVisibleItemsChanged = onVisibleItemsChanged,
                    )
                } else {
                    val actions =
                        remember(hasDeviceIssues) {
                            mutableObjectListOf<MoreAction>().apply {
                                add(
                                    MoreAction(
                                        ID_SEARCH,
                                        R.string.action_search,
                                        R.drawable.ic_search,
                                    )
                                )
                                add(
                                    MoreAction(ID_SHARE, R.string.action_share, R.drawable.ic_share)
                                )
                                if (hasDeviceIssues) {
                                    add(
                                        MoreAction(
                                            ID_WARNINGS,
                                            R.string.action_warning,
                                            R.drawable.ic_warning,
                                        )
                                    )
                                }
                                add(
                                    MoreAction(
                                        ID_DEVICE_INFO,
                                        R.string.device_info,
                                        R.drawable.ic_device_info,
                                    )
                                )
                                add(
                                    MoreAction(
                                        ID_SETTINGS,
                                        R.string.action_settings,
                                        R.drawable.ic_settings,
                                    )
                                )
                                add(MoreAction(ID_ABOUT, R.string.about_app, R.drawable.ic_info))
                            }
                        }
                    WearMoreScreen(
                        actions = actions,
                        onActionClick = onMoreActionClick,
                        isAmbientMode = isAmbientMode,
                    )
                }
            }
        }
    }
}

private const val ID_SEARCH = 1
private const val ID_SHARE = 2
private const val ID_WARNINGS = 3
private const val ID_SETTINGS = 4
private const val ID_ABOUT = 5
private const val ID_DEVICE_INFO = 6
