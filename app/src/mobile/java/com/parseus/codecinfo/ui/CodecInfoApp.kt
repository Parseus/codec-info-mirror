package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.ReportDrawnAfter
import androidx.collection.emptyObjectList
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FadeThroughNavigationTransitions
import androidx.compose.material3.HorizontalSharedAxisNavigationTransitions
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AdaptStrategy
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneExpansionAnchor
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.separatingHorizontalHingeBounds
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.settings.AboutScreen
import com.parseus.codecinfo.ui.settings.SettingsScreen
import com.parseus.codecinfo.ui.theme.LocalIsPrecisePointer
import com.parseus.codecinfo.utils.TrackScreenState
import com.parseus.codecinfo.utils.copyDetails
import com.parseus.codecinfo.utils.copyName
import com.parseus.codecinfo.utils.copyPropertyFull
import com.parseus.codecinfo.utils.copyPropertyValue
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.isPrintingSupported
import com.parseus.codecinfo.utils.isSafCreateDocumentAvailable
import com.parseus.codecinfo.utils.launchStoreIntent
import com.parseus.codecinfo.utils.openNewWindow
import com.parseus.codecinfo.utils.sendFeedbackEmail
import com.parseus.codecinfo.viewmodels.AppUpdateStatus
import com.parseus.codecinfo.viewmodels.DetailsKey
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.InAppUpdateViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AppNavKey.isDialogDestination: Boolean
    get() =
        this is AppNavKey.DeviceInfo || this is AppNavKey.DeviceIssues || this is AppNavKey.Share

internal val PaneScaffoldDirective.hasTwoPanes: Boolean
    get() = maxHorizontalPartitions >= 2 || maxVerticalPartitions >= 2

@Composable
internal fun currentPaneDirective(
    info: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
): PaneScaffoldDirective {
    val size = LocalWindowInfo.current.containerDpSize
    val density = LocalDensity.current
    // Use the effective text size so nonlinear font scaling is respected.
    val textScale = with(density) { (16.sp.toDp() / 16.dp).coerceAtLeast(1f) }
    return remember(info, size, density, textScale) {
        val directive = calculatePaneScaffoldDirective(info)
        val availableWidth = size.width / textScale
        val book = directive.excludedBounds.firstOrNull()
        val tabletop = info.windowPosture.separatingHorizontalHingeBounds.firstOrNull()
        with(density) {
            when {
                tabletop != null &&
                    minOf(tabletop.top.toDp(), size.height - tabletop.bottom.toDp()) >=
                        320.dp * textScale ->
                    directive.copy(
                        maxHorizontalPartitions = 1,
                        maxVerticalPartitions = 2,
                        verticalPartitionSpacerSize = tabletop.height.toDp() + 24.dp,
                    )
                book != null &&
                    minOf(book.left.toDp(), size.width - book.right.toDp()) >= 320.dp * textScale ->
                    directive.copy(maxHorizontalPartitions = 2, maxVerticalPartitions = 1)
                else -> {
                    val panes =
                        when {
                            book != null -> 1
                            availableWidth < WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND.dp -> 1
                            availableWidth < WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND.dp -> 2
                            else -> 3
                        }
                    directive.copy(
                        maxHorizontalPartitions = minOf(panes, directive.maxHorizontalPartitions),
                        maxVerticalPartitions = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun tabletopInsets(hinge: Rect): WindowInsets {
    val insets = ScaffoldDefaults.contentWindowInsets
    val density = LocalDensity.current
    val height = LocalWindowInfo.current.containerSize.height
    val above = hinge.top.roundToInt()
    val below = height - hinge.bottom.roundToInt()
    // Reflow divides the available height in half. Center that area on the actual fold.
    val extent = minOf(above - insets.getTop(density), below - insets.getBottom(density))
    return WindowInsets(top = above - extent, bottom = below - extent)
        .union(insets.only(WindowInsetsSides.Horizontal))
}

// Activity-scoped ViewModels are forwarded into Navigation 3 entries because each entry has its own
// ViewModelStore.
@SuppressLint("ComposeViewModelForwarding")
@Composable
fun CodecInfoApp(
    onSettingsClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onExportRequest: (ExportRequest) -> Unit,
    onDetailItemChanged: (SimpleInfo?) -> Unit,
    onCopyCurrentItem: () -> Unit,
    onPasteIntoSearch: () -> Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    mainViewModel: MainViewModel = viewModel(),
    itemsViewModel: ItemsViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    inAppUpdateViewModel: InAppUpdateViewModel = viewModel(),
    externalLinksViewModel: ExternalLinksViewModel = viewModel(),
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val coroutineScope = rememberCoroutineScope()

    val snackbarHostState = mainViewModel.snackbarHostState
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isPrecisePointer = LocalIsPrecisePointer.current
    val paneDirective = currentPaneDirective(adaptiveInfo)
    val isTwoPane = paneDirective.hasTwoPanes
    val tabletop = paneDirective.maxVerticalPartitions == 2
    val splitAtHinge = tabletop || (isTwoPane && paneDirective.excludedBounds.isNotEmpty())
    val isThreePane = paneDirective.maxHorizontalPartitions >= 3
    val isMediumOrLargerWidth =
        adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
        )
    val isExpandedWidth =
        adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
        )
    val isCompactHeight =
        !adaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(
            WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND
        )
    val shouldExpandRail =
        !isCompactHeight && (isThreePane || (isPrecisePointer && isExpandedWidth))

    val zoomState = rememberZoomState()
    val focusManager = LocalFocusManager.current
    val hasChildFocus = remember { BooleanArray(1) }

    val selection =
        rememberExportSelection(searchViewModel.isSearchExpanded) { items ->
            mainViewModel.pushBackstack(AppNavKey.Share(ExportScope.Selection(items)))
        }
    val searchListState = rememberSearchListState()
    LaunchedEffect(searchViewModel, searchListState) {
        snapshotFlow { searchViewModel.queryState.text.toString() }
            .drop(1)
            .collect {
                if (selection.searching) selection.clear()
                searchListState.listState.requestScrollToItem(0)
            }
    }

    // PagerState retains hasLookaheadOccurred after leaving ListDetailPaneScaffold's
    // LookaheadScope,
    // which causes SinglePaneScene's non-lookahead measure passes to be ignored. Recreate per mode.
    val pagerState =
        key(isTwoPane) {
            val initialPage =
                remember(mainViewModel) {
                    Snapshot.withoutReadObservation { mainViewModel.currentInfoType.tabPosition }
                }
            rememberPagerState(initialPage = initialPage) {
                InfoType.INFO_TYPE_COUNT
            }
        }
    val railState =
        rememberWideNavigationRailState(
            initialValue =
                if (shouldExpandRail) WideNavigationRailValue.Expanded
                else WideNavigationRailValue.Collapsed
        )
    var lastAutoExpandRail by rememberSaveable { mutableStateOf(shouldExpandRail) }
    LaunchedEffect(shouldExpandRail) {
        if (shouldExpandRail != lastAutoExpandRail) {
            lastAutoExpandRail = shouldExpandRail
            if (shouldExpandRail) {
                railState.expand()
            } else {
                railState.collapse()
            }
        }
    }

    val backstack = mainViewModel.backstack
    val dialogStrategy = remember { DialogSceneStrategy<AppNavKey>() }
    val paneExpansionAnchors = remember {
        listOf(
            PaneExpansionAnchor.Proportion(0.35f),
            PaneExpansionAnchor.Proportion(0.45f),
            PaneExpansionAnchor.Proportion(0.55f),
        )
    }
    val paneExpansionState = rememberPaneExpansionState(anchors = paneExpansionAnchors)
    val listDetailStrategy =
        rememberListDetailSceneStrategy<AppNavKey>(
            directive = paneDirective,
            adaptStrategies =
                ListDetailPaneScaffoldDefaults.adaptStrategies(
                    listPaneAdaptStrategy =
                        if (tabletop) AdaptStrategy.Reflow(ListDetailPaneScaffoldRole.Detail)
                        else AdaptStrategy.Hide
                ),
            paneExpansionState = paneExpansionState,
            paneExpansionDragHandle =
                if (splitAtHinge) null
                else
                    { state ->
                        val interactionSource = remember { MutableInteractionSource() }
                        VerticalDragHandle(
                            modifier =
                                Modifier.paneExpansionDraggable(
                                        state = state,
                                        minTouchTargetSize =
                                            LocalMinimumInteractiveComponentSize.current,
                                        interactionSource = interactionSource,
                                    )
                                    .pointerHoverIcon(
                                        PointerIcon(
                                            android.view.PointerIcon.TYPE_HORIZONTAL_DOUBLE_ARROW
                                        )
                                    )
                                    .testTag("PaneDragHandle"),
                            interactionSource = interactionSource,
                        )
                    },
        )

    var needsRefresh by rememberSaveable { mutableStateOf(false) }

    // Another window might have changed settings that affect the lists.
    LaunchedEffect(itemsViewModel, searchViewModel) {
        ItemsViewModel.dataVersion.collect {
            if (itemsViewModel.syncWithOtherWindows(context)) {
                searchViewModel.refreshIfInitialized(context)
            }
        }
    }

    val capabilities by
        produceState(initialValue = AppCapabilities(), context) {
            value =
                withContext(Dispatchers.IO) {
                    loadDatabases(context)
                    AppCapabilities(
                        showWarning = DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) },
                        isSafAvailable = context.isSafCreateDocumentAvailable(),
                        isPrintAvailable = context.isPrintingSupported(),
                    )
                }
        }
    val showWarning = capabilities.showWarning
    val isSafAvailable = capabilities.isSafAvailable
    val isPrintAvailable = capabilities.isPrintAvailable
    val selectedExportFormatPref by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.exportFormat }
                    .distinctUntilChanged()
            }
            .collectAsStateWithLifecycle(
                initialValue =
                    remember(context) { context.settingsRepository.getSettingsSync().exportFormat }
            )
    val selectedExportFormat = ExportFormat.fromPrefValue(selectedExportFormatPref)

    val onDeviceInfoClick = {
        mainViewModel.pushBackstack(AppNavKey.DeviceInfo, isTwoPane, isThreePane)
    }
    val onDeviceIssuesClick = {
        mainViewModel.pushBackstack(AppNavKey.DeviceIssues, isTwoPane, isThreePane)
    }
    val onShareDetailed = {
        if (selection.items.isEmpty()) mainViewModel.pushBackstack(AppNavKey.Share(scope = null))
        else selection.export()
    }
    val onItemClick = { item: SimpleInfo ->
        selection.clear()
        mainViewModel.pushBackstack(AppNavKey.Details(item), isTwoPane, isThreePane)
    }

    val onCopyName = { item: SimpleInfo ->
        coroutineScope.launch { copyName(context, item, snackbarHostState) }
        Unit
    }
    val onCopyDetails = { item: SimpleInfo ->
        copyDetails(context, coroutineScope, item, snackbarHostState)
    }
    val onCopyPropertyValue = { property: DetailsProperty ->
        coroutineScope.launch { copyPropertyValue(context, property, snackbarHostState) }
        Unit
    }
    val onCopyPropertyFull = { property: DetailsProperty ->
        coroutineScope.launch { copyPropertyFull(context, property, snackbarHostState) }
        Unit
    }
    val onExternalLinkClicked = { url: String ->
        externalLinksViewModel.setLaunchedExternalLink(url.toUri())
    }
    val onShare = { item: SimpleInfo ->
        mainViewModel.pushBackstack(AppNavKey.Share(ExportScope.fromItem(item)))
    }

    val currentDestination = backstack.lastOrNull()
    val underlyingScreen = backstack.lastOrNull { !it.isDialogDestination }
    val selectedItemState =
        remember(isTwoPane) {
            computedStateOf {
                if (isTwoPane) {
                    (backstack.lastOrNull { it is AppNavKey.Details } as? AppNavKey.Details)?.item
                } else {
                    null
                }
            }
        }
    val selectedItemProvider = remember(selectedItemState) { { selectedItemState.value } }
    TrackScreenState(currentDestination.toString())

    val currentDetail = (underlyingScreen as? AppNavKey.Details)?.item
    SideEffect(currentDetail) {
        onDetailItemChanged(currentDetail)
    }

    val dialogProperties = remember {
        DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        )
    }

    val isListOrDetails =
        underlyingScreen == AppNavKey.List || underlyingScreen is AppNavKey.Details
    val showOuterTopBar = isTwoPane && !splitAtHinge && isListOrDetails
    val showOuterNavRail =
        (isTwoPane || isMediumOrLargerWidth || isCompactHeight) && !splitAtHinge && isListOrDetails
    val isWideSearchBar = !splitAtHinge && (isTwoPane || isMediumOrLargerWidth)
    val showFoldLayout = splitAtHinge && isListOrDetails
    val isCompactListScreen =
        !showOuterTopBar && !showOuterNavRail && underlyingScreen == AppNavKey.List
    val showExtraAsSidePane = isThreePane && isListOrDetails
    val hasZoomableContent =
        underlyingScreen is AppNavKey.Details ||
            currentDestination is AppNavKey.DeviceInfo ||
            currentDestination is AppNavKey.DeviceIssues

    val searchBarContent: @Composable (SearchBarScrollBehavior?, Modifier) -> Unit =
        { scrollBehavior, searchModifier ->
            CompositionLocalProvider(LocalExportSelection provides selection) {
                ItemSearchBar(
                    viewModel = searchViewModel,
                    searchListState = searchListState,
                    modifier = searchModifier,
                    isWideScreen = isWideSearchBar,
                    showWarning = showWarning,
                    selectedItemProvider = selectedItemProvider,
                    scrollBehavior = scrollBehavior,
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
                    onShareDialogClick = onShareDetailed,
                    onToggleFullscreen = onToggleFullscreen,
                )
            }
        }

    val navigateBack: () -> Unit = {
        val poppedScreen = mainViewModel.popBackstack()
        if (poppedScreen == AppNavKey.Settings && needsRefresh) {
            itemsViewModel.refreshData(context)
            searchViewModel.refreshIfInitialized(context)
            needsRefresh = false
        }
    }

    val returnToListOrListDetail: () -> Unit = {
        var poppedSettings = false
        while (backstack.size > 1) {
            val top = backstack.last()
            val topUnderlying = backstack.lastOrNull { !it.isDialogDestination }
            val isSidePaneDialog =
                isThreePane &&
                    (top is AppNavKey.DeviceInfo || top is AppNavKey.DeviceIssues) &&
                    (topUnderlying == AppNavKey.List || topUnderlying is AppNavKey.Details)
            val shouldPop =
                top == AppNavKey.Settings ||
                    top == AppNavKey.About ||
                    (top.isDialogDestination && !isSidePaneDialog) ||
                    (!isTwoPane && top is AppNavKey.Details)
            if (!shouldPop) break
            if (mainViewModel.popBackstack() == AppNavKey.Settings) {
                poppedSettings = true
            }
        }
        if (poppedSettings && needsRefresh) {
            itemsViewModel.refreshData(context)
            searchViewModel.refreshIfInitialized(context)
            needsRefresh = false
        }
    }

    Row(
        modifier =
            modifier
                .fillMaxSize()
                // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
                .semantics { testTagsAsResourceId = true }
                .onFocusChanged { hasChildFocus[0] = it.hasFocus }
                .onPreviewKeyEvent { event ->
                    if (hasZoomableContent && zoomState.handleKeyEvent(event)) {
                        true
                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                            event.isBareKeyDown(Key.F11)
                    ) {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            onToggleFullscreen()
                        }
                        true
                    } else if (event.type == KeyEventType.KeyDown && event.isCtrlOnly) {
                        when (event.key) {
                            Key.F -> {
                                returnToListOrListDetail()
                                searchViewModel.requestExpand()
                                true
                            }

                            Key.S -> {
                                onShareDetailed()
                                true
                            }

                            Key.I -> {
                                mainViewModel.pushBackstack(
                                    AppNavKey.DeviceInfo,
                                    isTwoPane,
                                    isThreePane,
                                )
                                true
                            }

                            Key.G -> {
                                mainViewModel.pushBackstack(AppNavKey.About)
                                true
                            }

                            Key.Comma -> {
                                onSettingsClick()
                                true
                            }

                            Key.N -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    activity?.openNewWindow(mainViewModel.currentDetailItem)
                                }
                                true
                            }

                            Key.One -> {
                                returnToListOrListDetail()
                                itemsViewModel.selectTab(InfoType.Audio.tabPosition)
                                true
                            }

                            Key.Two -> {
                                returnToListOrListDetail()
                                itemsViewModel.selectTab(InfoType.Video.tabPosition)
                                true
                            }

                            Key.Three -> {
                                returnToListOrListDetail()
                                itemsViewModel.selectTab(InfoType.DRM.tabPosition)
                                true
                            }

                            else -> false
                        }
                    } else false
                }
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when {
                        event.isCtrlOnly &&
                            event.key == Key.C &&
                            mainViewModel.currentDetailItem != null -> {
                            onCopyCurrentItem()
                            true
                        }

                        event.isCtrlOnly && event.key == Key.V -> {
                            if (onPasteIntoSearch()) {
                                returnToListOrListDetail()
                                searchViewModel.requestExpand()
                                true
                            } else {
                                false
                            }
                        }

                        event.key == Key.Escape &&
                            event.hasNoModifiers &&
                            event.nativeKeyEvent.repeatCount == 0 &&
                            (selection.items.isNotEmpty() ||
                                backstack.size > 1 ||
                                isFullscreenMode ||
                                hasChildFocus[0]) -> {
                            when {
                                selection.items.isNotEmpty() &&
                                    currentDestination !is AppNavKey.Share -> selection.clear()
                                backstack.size > 1 -> navigateBack()
                                isFullscreenMode -> onToggleFullscreen()
                                else -> focusManager.clearFocus()
                            }
                            true
                        }

                        else -> false
                    }
                }
    ) {
        if (showOuterNavRail) {
            CodecInfoNavigationRail(
                pagerState = pagerState,
                railState = railState,
                isCompactHeight = isCompactHeight,
                onTabClick = returnToListOrListDetail,
            )
        }

        Scaffold(
            modifier =
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (showOuterNavRail) {
                            Modifier.consumeWindowInsets(
                                WideNavigationRailDefaults.windowInsets.only(
                                    WindowInsetsSides.Start
                                )
                            )
                        } else {
                            Modifier
                        }
                    ),
            contentWindowInsets =
                when {
                    showOuterNavRail && showOuterTopBar ->
                        ScaffoldDefaults.contentWindowInsets.only(
                            WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                        )
                    showOuterNavRail ->
                        ScaffoldDefaults.contentWindowInsets.only(
                            WindowInsetsSides.End + WindowInsetsSides.Bottom
                        )
                    showFoldLayout && tabletop ->
                        tabletopInsets(
                            adaptiveInfo.windowPosture.separatingHorizontalHingeBounds.first()
                        )
                    showFoldLayout || showOuterTopBar -> ScaffoldDefaults.contentWindowInsets
                    isCompactListScreen -> WindowInsets(0)
                    else ->
                        ScaffoldDefaults.contentWindowInsets.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                        )
                },
            topBar = {
                if (showOuterTopBar) {
                    Column {
                        searchBarContent(null, Modifier)
                        UpdateDownloadProgress(inAppUpdateViewModel.inAppUpdateStatus)
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier =
                        when {
                            isCompactListScreen ->
                                Modifier.navigationBarsPadding().padding(bottom = 64.dp)
                            showFoldLayout -> Modifier.padding(bottom = 64.dp)
                            else -> Modifier
                        },
                )
            },
        ) { innerPadding ->
            val density = LocalDensity.current
            val scrimColor = HorizontalSharedAxisNavigationTransitions.scrimColor
            val sharedAxisMetadata =
                remember(density, scrimColor) {
                    NavDisplay.transitionSpec {
                        HorizontalSharedAxisNavigationTransitions.forwardTransform()
                    } +
                        NavDisplay.popTransitionSpec {
                            HorizontalSharedAxisNavigationTransitions.backwardTransform()
                        } +
                        NavDisplay.predictivePopTransformSpec { backEvent ->
                            HorizontalSharedAxisNavigationTransitions.predictiveBackTransform(
                                backEvent = backEvent,
                                density = density,
                                scrimColor = scrimColor,
                            )
                        }
                }
            val saveableStateDecorator = rememberSaveableStateHolderNavEntryDecorator<AppNavKey>()
            val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<AppNavKey>()
            val entryDecorators =
                remember(saveableStateDecorator, viewModelStoreDecorator) {
                    listOf(saveableStateDecorator, viewModelStoreDecorator)
                }
            val sceneStrategies =
                remember(dialogStrategy, listDetailStrategy) {
                    listOf(dialogStrategy, listDetailStrategy)
                }

            // Navigation 3 remembers entries by back stack even when pane metadata changes.
            val currentEntryProvider by
                rememberUpdatedState(
                    entryProvider<AppNavKey> {
                        entry<AppNavKey.List>(
                            metadata =
                                ListDetailSceneStrategy.listPane(
                                    detailPlaceholder = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(stringResource(R.string.no_item_selected))
                                        }
                                    }
                                ) +
                                    ListDetailSceneStrategy.preferredPaneSize(
                                        width = 0.45f,
                                        height = 0.5f,
                                    )
                        ) {
                            MainScreen(
                                viewModel = itemsViewModel,
                                searchViewModel = searchViewModel,
                                searchListState = searchListState,
                                pagerState = pagerState,
                                showTopBar = !showOuterTopBar,
                                showBottomBar = !showOuterNavRail,
                                searchBarContent = searchBarContent,
                                showWarning = showWarning,
                                updateStatusFlow = inAppUpdateViewModel.inAppUpdateStatus,
                                selectedItemProvider = selectedItemProvider,
                                showFullscreenAction = showFullscreenAction,
                                isFullscreenMode = isFullscreenMode,
                                onToggleFullscreen = onToggleFullscreen,
                                onTabChanged = mainViewModel::updateCurrentInfoType,
                                onItemClick = onItemClick,
                                onCopyName = onCopyName,
                                onCopyDetails = onCopyDetails,
                                onShare = onShare,
                                onSettingsClick = onSettingsClick,
                                onDeviceInfoClick = onDeviceInfoClick,
                                onDeviceIssuesClick = onDeviceIssuesClick,
                                onVoiceSearchClick = onVoiceSearchClick,
                                onShareDialogClick = onShareDetailed,
                            )
                        }

                        entry<AppNavKey.Settings>(metadata = sharedAxisMetadata) {
                            SettingsScreen(
                                onBackClick = navigateBack,
                                onAboutClick = { mainViewModel.pushBackstack(AppNavKey.About) },
                                onFeedbackClick = {
                                    coroutineScope.launch {
                                        context.sendFeedbackEmail(snackbarHostState)
                                    }
                                },
                                onSettingChanged = { keyChanged ->
                                    if (keyChanged != "immersive_mode") {
                                        needsRefresh = true
                                    }
                                },
                            )
                        }

                        entry<AppNavKey.About>(metadata = sharedAxisMetadata) {
                            AboutScreen(
                                snackbarHostState = snackbarHostState,
                                onBackClick = { mainViewModel.popBackstack() },
                                onRateAppClick = { launchStoreIntent(context) },
                                onPrefetchExternalLink =
                                    externalLinksViewModel::setPrefetchedExternalLink,
                                onLaunchExternalLink =
                                    externalLinksViewModel::setLaunchedExternalLink,
                            )
                        }

                        entry<AppNavKey.Details>(
                            metadata = ListDetailSceneStrategy.detailPane() + sharedAxisMetadata
                        ) { key ->
                            DetailsScreenWrapper(
                                item = key.item,
                                refreshDetailsTrigger = itemsViewModel.refreshDetailsTrigger,
                                isTwoPane = isTwoPane,
                                onBackClick = { mainViewModel.popBackstack() },
                                onShareClick = { onShare(key.item) },
                                onCopyName = { onCopyName(key.item) },
                                onCopyDetails = { onCopyDetails(key.item) },
                                onCopyPropertyValue = onCopyPropertyValue,
                                onCopyPropertyFull = onCopyPropertyFull,
                                onLinkClicked = onExternalLinkClicked,
                            )
                        }

                        entry<AppNavKey.DeviceInfo>(
                            metadata =
                                if (showExtraAsSidePane) {
                                    ListDetailSceneStrategy.extraPane()
                                } else {
                                    DialogSceneStrategy.dialog(dialogProperties)
                                }
                        ) {
                            val properties by
                                produceState(
                                    initialValue = emptyObjectList(),
                                    context,
                                ) {
                                    value =
                                        withContext(Dispatchers.IO) {
                                            getDeviceInfoCapabilities(context)
                                        }
                                }
                            if (showExtraAsSidePane) {
                                DeviceInfoScreen(
                                    properties = properties,
                                    isSidePane = true,
                                    onShareClick = {
                                        mainViewModel.pushBackstack(
                                            AppNavKey.Share(ExportScope.DeviceInfo)
                                        )
                                    },
                                    onCloseClick = { mainViewModel.popBackstack() },
                                    onCopyPropertyValue = onCopyPropertyValue,
                                    onCopyPropertyFull = onCopyPropertyFull,
                                )
                            } else {
                                Box(
                                    modifier =
                                        Modifier.safeDrawingPadding()
                                            .widthIn(max = 560.dp)
                                            .padding(horizontal = 24.dp, vertical = 16.dp)
                                ) {
                                    DeviceInfoScreen(
                                        properties = properties,
                                        onShareClick = {
                                            mainViewModel.pushBackstack(
                                                AppNavKey.Share(ExportScope.DeviceInfo)
                                            )
                                        },
                                        onCloseClick = { mainViewModel.popBackstack() },
                                        onCopyPropertyValue = onCopyPropertyValue,
                                        onCopyPropertyFull = onCopyPropertyFull,
                                    )
                                }
                            }
                        }

                        entry<AppNavKey.DeviceIssues>(
                            metadata =
                                if (showExtraAsSidePane) {
                                    ListDetailSceneStrategy.extraPane()
                                } else {
                                    DialogSceneStrategy.dialog(dialogProperties)
                                }
                        ) {
                            val deviceIssuesList by
                                produceState(
                                    initialValue = emptyObjectList(),
                                    context,
                                ) {
                                    value =
                                        withContext(Dispatchers.IO) {
                                            loadDatabases(context)
                                            DEVICE_PROBLEMS_DB.fastFilter {
                                                it.isAffected(context, null)
                                            }
                                        }
                                }
                            if (showExtraAsSidePane) {
                                DeviceIssuesScreen(
                                    deviceIssuesList = deviceIssuesList,
                                    isSidePane = true,
                                    onCloseClick = { mainViewModel.popBackstack() },
                                    onLinkClicked = onExternalLinkClicked,
                                )
                            } else {
                                Box(
                                    modifier =
                                        Modifier.safeDrawingPadding()
                                            .widthIn(max = 560.dp)
                                            .padding(horizontal = 24.dp, vertical = 16.dp)
                                ) {
                                    DeviceIssuesScreen(
                                        deviceIssuesList = deviceIssuesList,
                                        onCloseClick = { mainViewModel.popBackstack() },
                                        onLinkClicked = onExternalLinkClicked,
                                    )
                                }
                            }
                        }

                        entry<AppNavKey.Share>(
                            metadata = DialogSceneStrategy.dialog(dialogProperties)
                        ) { key ->
                            val currentDetail =
                                (backstack.lastOrNull { it is AppNavKey.Details }
                                        as? AppNavKey.Details)
                                    ?.item
                            ShareSelectionDialog(
                                initialScope = key.scope,
                                isDrmTab = mainViewModel.currentInfoType == InfoType.DRM,
                                selectedItem = currentDetail,
                                selectedFormat = selectedExportFormat,
                                isSafAvailable = isSafAvailable,
                                isPrintAvailable = isPrintAvailable,
                                onFormatSelected = { format ->
                                    coroutineScope.launch {
                                        context.settingsRepository.setExportFormat(format.prefValue)
                                    }
                                },
                                onActionSelected = onExportRequest,
                                onDismiss = { mainViewModel.popBackstack() },
                            )
                        }
                    }
                )

            CompositionLocalProvider(
                LocalExportSelection provides selection,
                LocalZoomState provides zoomState,
            ) {
                NavDisplay(
                    modifier =
                        Modifier.fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    backStack = backstack,
                    entryDecorators = entryDecorators,
                    sceneStrategies = sceneStrategies,
                    transitionSpec = { FadeThroughNavigationTransitions.transform() },
                    popTransitionSpec = { FadeThroughNavigationTransitions.transform() },
                    predictivePopTransformSpec = { backEvent ->
                        FadeThroughNavigationTransitions.predictiveBackTransform(
                            backEvent = backEvent,
                            density = density,
                        )
                    },
                    onBack = navigateBack,
                    entryProvider = { currentEntryProvider(it) },
                )
            }
        }
    }
}

@Composable
private fun DetailsScreenWrapper(
    item: SimpleInfo,
    refreshDetailsTrigger: SharedFlow<Unit>,
    isTwoPane: Boolean,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onCopyPropertyValue: (DetailsProperty) -> Unit,
    onCopyPropertyFull: (DetailsProperty) -> Unit,
    onLinkClicked: (String) -> Unit,
    detailsViewModel: DetailsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val key = remember(item) { DetailsKey.from(item) }
    val uiState by detailsViewModel.uiState.collectAsStateWithLifecycle()
    // Already cached details are shown right away on the first frame, without the loading skeleton
    val cachedDetails = remember(key) { DetailsViewModel.getCachedDetails(context, key) }

    val isMatchingState = uiState.key == key
    val propertyList =
        if (isMatchingState) uiState.propertyList else cachedDetails?.first ?: emptyObjectList()
    val knownProblems =
        if (isMatchingState) uiState.knownProblems else cachedDetails?.second ?: emptyObjectList()
    val isLoading = if (isMatchingState) uiState.isLoading else cachedDetails == null

    ReportDrawnAfter {
        snapshotFlow { isLoading }.first { !it }.let {}
    }

    LaunchedEffect(key, refreshDetailsTrigger) {
        detailsViewModel.loadDetails(context, key)

        refreshDetailsTrigger.collect {
            detailsViewModel.loadDetails(context, key, forceRefresh = true)
        }
    }

    val hasKnownProblems = (item as? CodecSimpleInfo)?.hasKnownProblem == true

    DetailsScreen(
        itemName = item.displayName,
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading,
        hasKnownProblems = hasKnownProblems,
        isTwoPane = isTwoPane,
        isDrm = item is DrmSimpleInfo,
        onBackClick = onBackClick,
        onShareClick = onShareClick,
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onCopyPropertyValue = onCopyPropertyValue,
        onCopyPropertyFull = onCopyPropertyFull,
        onLinkClicked = onLinkClicked,
    )
}

private val KeyEvent.isCtrlOnly: Boolean
    get() = isCtrlPressed && !isAltPressed && !isMetaPressed && !isShiftPressed

private val KeyEvent.hasNoModifiers: Boolean
    get() = !isCtrlPressed && !isAltPressed && !isMetaPressed && !isShiftPressed

private fun KeyEvent.isBareKeyDown(targetKey: Key): Boolean =
    type == KeyEventType.KeyDown && hasNoModifiers && key == targetKey

@Immutable
private data class AppCapabilities(
    val showWarning: Boolean = false,
    val isSafAvailable: Boolean = false,
    val isPrintAvailable: Boolean = false,
)

@Composable
internal fun UpdateDownloadProgress(updateStatusFlow: StateFlow<AppUpdateStatus>) {
    val updateStatus by updateStatusFlow.collectAsStateWithLifecycle()
    if (updateStatus is AppUpdateStatus.Downloading) {
        val label = stringResource(R.string.update_flexible_progress_description)
        val progress =
            (updateStatus as AppUpdateStatus.Downloading).progress.coerceIn(0, 100) / 100f
        LinearWavyProgressIndicator(
            progress = { progress },
            modifier =
                Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(
                            current = progress,
                            range = 0f..1f,
                        )
                },
        )
    }
}
