package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.activity.compose.ReportDrawnWhen
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.tv.material3.*
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import java.util.UUID

private data class DrawerItemData(
    val iconResId: Int,
    val labelResId: Int,
    val onClick: () -> Unit,
    val selected: Boolean = false,
)

@SuppressLint("ComposeViewModelForwarding")
@Composable
fun MainTvScreen(
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onSearchClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemsViewModel = viewModel(),
    hasDeviceIssues: Boolean = false,
    onFilterChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val selectedInfoTypePosition by
        viewModel.selectTabFlow.collectAsStateWithLifecycle(
            initialValue = viewModel.currentHomePage.coerceIn(0, InfoType.INFO_TYPE_COUNT - 1)
        )

    val infoType = remember(selectedInfoTypePosition) { InfoType.fromInt(selectedInfoTypePosition) }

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

    val onSelectTabStable = remember(viewModel) { { pos: Int -> viewModel.selectTab(pos) } }
    val onScrollStateChanged =
        remember(viewModel, infoType) {
            { isScrolling: Boolean ->
                viewModel.setScrolling("TvItemList_${infoType.name}", isScrolling)
            }
        }
    val onVisibleItemsChanged =
        remember(viewModel, context) {
            { items: List<SimpleInfo> -> viewModel.prefetchVisibleItems(context, items) }
        }

    MainTvScreenContent(
        modifier = modifier,
        infoType = infoType,
        hasDeviceIssues = hasDeviceIssues,
        codecList = codecList,
        drmList = drmList,
        onItemClick = onItemClick,
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onShare = onShare,
        onSettingsClick = onSettingsClick,
        onDeviceInfoClick = onDeviceInfoClick,
        onDeviceIssuesClick = onDeviceIssuesClick,
        onSearchClick = onSearchClick,
        onShareClick = onShareClick,
        onSelectTab = onSelectTabStable,
        onScrollStateChanged = onScrollStateChanged,
        onVisibleItemsChanged = onVisibleItemsChanged,
        onFilterChanged = onFilterChanged,
    )
}

@Composable
private fun MainTvScreenContent(
    infoType: InfoType,
    hasDeviceIssues: Boolean,
    codecList: ObjectList<CodecSimpleInfo>?,
    drmList: ObjectList<DrmSimpleInfo>?,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onSearchClick: () -> Unit,
    onShareClick: () -> Unit,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {},
    onFilterChanged: () -> Unit = {},
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val contentFocusRequester = remember { FocusRequester() }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = drawerState.currentValue == DrawerValue.Open,
        onBackCompleted = {
            drawerState.setValue(DrawerValue.Closed)
            try {
                contentFocusRequester.requestFocus()
            } catch (_: IllegalStateException) {}
        },
    )

    NavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MainTvDrawerContent(
                infoType = infoType,
                hasDeviceIssues = hasDeviceIssues,
                onSearchClick = onSearchClick,
                onSelectTab = onSelectTab,
                onDeviceIssuesClick = onDeviceIssuesClick,
                onDeviceInfoClick = onDeviceInfoClick,
                onShareClick = onShareClick,
                onSettingsClick = onSettingsClick,
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        MainTvContent(
            infoType = infoType,
            codecList = codecList,
            drmList = drmList,
            onItemClick = onItemClick,
            onCopyName = onCopyName,
            onCopyDetails = onCopyDetails,
            onShare = onShare,
            modifier = Modifier.focusRequester(contentFocusRequester).focusGroup(),
            onScrollStateChanged = onScrollStateChanged,
            onVisibleItemsChanged = onVisibleItemsChanged,
            onFilterChanged = onFilterChanged,
        )
    }
}

@Composable
private fun NavigationDrawerScope.MainTvDrawerContent(
    infoType: InfoType,
    hasDeviceIssues: Boolean,
    onSearchClick: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onShareClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxHeight().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val items =
            remember(
                hasDeviceIssues,
                infoType,
                onSearchClick,
                onSelectTab,
                onDeviceIssuesClick,
                onDeviceInfoClick,
                onShareClick,
                onSettingsClick,
            ) {
                buildList {
                    add(DrawerItemData(R.drawable.ic_search, R.string.action_search, onSearchClick))
                    InfoType.entries.forEach { type ->
                        add(
                            DrawerItemData(
                                type.tabIconResId,
                                type.tabTextResId,
                                { onSelectTab(type.tabPosition) },
                                infoType == type,
                            )
                        )
                    }
                    if (hasDeviceIssues) {
                        add(
                            DrawerItemData(
                                R.drawable.ic_warning,
                                R.string.known_issue_warning,
                                onDeviceIssuesClick,
                            )
                        )
                    }
                    add(
                        DrawerItemData(
                            R.drawable.ic_device_info,
                            R.string.device_info,
                            onDeviceInfoClick,
                        )
                    )
                    add(DrawerItemData(R.drawable.ic_share, R.string.action_share, onShareClick))
                    add(
                        DrawerItemData(
                            R.drawable.ic_settings,
                            R.string.action_settings,
                            onSettingsClick,
                        )
                    )
                }
            }

        val dividerIndex = 1 + InfoType.INFO_TYPE_COUNT
        items.forEachIndexed { index, item ->
            if (index == dividerIndex) {
                Spacer(modifier = Modifier.weight(1f))
            }

            val label = stringResource(item.labelResId)
            NavigationDrawerItem(
                selected = item.selected,
                onClick = item.onClick,
                leadingContent = {
                    Icon(
                        painterResource(item.iconResId),
                        contentDescription = if (hasFocus) null else label,
                    )
                },
                modifier = Modifier.testTag("TvDrawerItem_$label"),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun MainTvContent(
    infoType: InfoType,
    codecList: ObjectList<CodecSimpleInfo>?,
    drmList: ObjectList<DrmSimpleInfo>?,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {},
    onFilterChanged: () -> Unit = {},
) {
    val isLoading = if (infoType == InfoType.DRM) drmList == null else codecList == null
    ReportDrawnWhen { !isLoading }

    val audioListState = rememberLazyListState()
    val videoListState = rememberLazyListState()
    val drmListState = rememberLazyListState()
    val activeListState =
        when (infoType) {
            InfoType.Audio -> audioListState
            InfoType.Video -> videoListState
            InfoType.DRM -> drmListState
        }

    Box(modifier = modifier.fillMaxSize()) {
        ItemScreen(
            infoType = infoType,
            codecList = codecList,
            drmList = drmList,
            isLoading = isLoading,
            listState = activeListState,
            onItemClick = onItemClick,
            onCopyName = onCopyName,
            onCopyDetails = onCopyDetails,
            onShare = onShare,
            onScrollStateChanged = onScrollStateChanged,
            onVisibleItemsChanged = onVisibleItemsChanged,
            onFilterChanged = onFilterChanged,
        )
    }
}

@Preview(device = "id:tv_1080p", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainTvScreenPreview() {
    CodecInfoTheme {
        MainTvScreenContent(
            infoType = InfoType.Audio,
            hasDeviceIssues = true,
            codecList =
                mutableObjectListOf(
                    CodecSimpleInfo(
                        id = 0L,
                        codecId = "video/avc",
                        codecName = "c2.android.avc.decoder",
                        isAudio = false,
                        isEncoder = false,
                        isHardwareAccelereated = true,
                    )
                ),
            drmList = null,
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
            onSettingsClick = {},
            onDeviceInfoClick = {},
            onDeviceIssuesClick = {},
            onSearchClick = {},
            onShareClick = {},
            onSelectTab = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun MainTvDrawerPreview() {
    CodecInfoTheme {
        NavigationDrawer(
            drawerContent = {
                MainTvDrawerContent(
                    infoType = InfoType.Audio,
                    hasDeviceIssues = true,
                    onSearchClick = {},
                    onSelectTab = {},
                    onDeviceIssuesClick = {},
                    onDeviceInfoClick = {},
                    onShareClick = {},
                    onSettingsClick = {},
                )
            }
        ) {
            Box(Modifier.fillMaxSize())
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun MainTvContentPreview() {
    CodecInfoTheme {
        MainTvContent(
            infoType = InfoType.DRM,
            codecList = null,
            drmList =
                mutableObjectListOf(
                    DrmSimpleInfo(
                        id = 0L,
                        drmName = "Widevine",
                        drmUuid = UUID.randomUUID(),
                    )
                ),
            onItemClick = {},
            onCopyName = {},
            onCopyDetails = {},
            onShare = {},
        )
    }
}
