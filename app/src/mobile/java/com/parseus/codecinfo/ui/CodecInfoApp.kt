package com.parseus.codecinfo.ui

import android.content.Context
import android.os.Build
import androidx.activity.compose.ReportDrawnAfter
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.codecinfo.getCachedDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoCached
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getCachedDetailedDrmInfo
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.isDetailedDrmInfoCached
import com.parseus.codecinfo.data.knownproblems.DATABASES_INITIALIZED
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.settings.AboutScreen
import com.parseus.codecinfo.ui.settings.SettingsScreen
import com.parseus.codecinfo.utils.copyDetails
import com.parseus.codecinfo.utils.copyName
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getActivity
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.TrackScreenState
import com.parseus.codecinfo.utils.launchStoreIntent
import com.parseus.codecinfo.utils.sendFeedbackEmail
import com.parseus.codecinfo.utils.shareItem
import com.parseus.codecinfo.viewmodels.AppUpdateStatus
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

enum class DialogShown {
    None, DeviceInfo, DeviceIssues, ShareOptions
}

@Composable
fun CodecInfoApp(
    onSettingsClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareSingleItem: (String, String) -> Unit,
    onShareOptionSelected: (Int) -> Unit,
    onDetailItemChanged: (SimpleInfo?) -> Unit,
    onShareDeviceInfo: () -> Unit,
    onCopyCurrentItem: () -> Unit,
    onPasteIntoSearch: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mainViewModel: MainViewModel = viewModel()
    val itemsViewModel: ItemsViewModel = viewModel()
    val searchViewModel: SearchViewModel = viewModel()
    val thirdPartyViewModel: ThirdPartyViewModel = viewModel(
        factory = remember {
            viewModelFactory {
                initializer {
                    val repository = context.settingsRepository
                    val savedStateHandle = createSavedStateHandle()
                    ThirdPartyViewModel(repository, savedStateHandle)
                }
            }
        }
    )

    val snackbarHostState = mainViewModel.snackbarHostState
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isTwoPane = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val twoPaneDirective = remember(adaptiveInfo, isTwoPane) {
        calculatePaneScaffoldDirective(adaptiveInfo).let {
            if (isTwoPane) it.copy(maxHorizontalPartitions = 2) else it
        }
    }

    val backstack = mainViewModel.backstack
    val listDetailStrategy = rememberListDetailSceneStrategy<Any>(
        directive = twoPaneDirective,
        paneExpansionDragHandle = {
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    )

    var needsRefresh by rememberSaveable { mutableStateOf(false) }

    val searchFocusRequester = remember { FocusRequester() }

    val updateStatus by thirdPartyViewModel.inAppUpdateStatus.collectAsStateWithLifecycle()

    var openDialog by remember { mutableStateOf(DialogShown.None) }
    val onDeviceInfoClick = remember { { openDialog = DialogShown.DeviceInfo } }
    val onDeviceIssuesClick = remember { { openDialog = DialogShown.DeviceIssues } }
    val onShareDetailed = remember(backstack.lastOrNull()) {{
        if (Build.VERSION.SDK_INT >= 34) {
            onShareOptionSelected(if (backstack.lastOrNull() != LIST_DESTINATION) 2 else 0)
        } else {
            openDialog = DialogShown.ShareOptions
        }
    }}
    val onItemClick = remember(isTwoPane) {{ item: SimpleInfo ->
        mainViewModel.pushBackstack(item, isTwoPane)
    }}

    val onCopyName = remember(context, snackbarHostState) {{ item: SimpleInfo ->
        lifecycleOwner.lifecycleScope.launch { copyName(context, item, snackbarHostState) }
        Unit
    }}
    val onCopyDetails = remember(context, snackbarHostState) {{ item: SimpleInfo ->
        copyDetails(context, lifecycleOwner, item, snackbarHostState)
    }}
    val onShare = remember(context, onShareSingleItem) {{ item: SimpleInfo ->
        shareItem(context, lifecycleOwner, item, onShareSingleItem)
    }}

    TrackScreenState(backstack.last().toString())

    LaunchedEffect(backstack.lastOrNull()) {
        val last = backstack.lastOrNull()
        onDetailItemChanged(last as? SimpleInfo)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
            .semantics { testTagsAsResourceId = true }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                    when (event.key) {
                        Key.F -> {
                            searchFocusRequester.requestFocus()
                            true
                        }

                        Key.S -> {
                            onShareDetailed()
                            true
                        }

                        Key.I -> {
                            mainViewModel.pushBackstack(DEVICE_INFO_DESTINATION)
                            true
                        }

                        Key.G -> {
                            mainViewModel.pushBackstack(ABOUT_DESTINATION)
                            true
                        }

                        Key.Comma -> {
                            onSettingsClick()
                            true
                        }

                        Key.C -> {
                            onCopyCurrentItem()
                            true
                        }

                        Key.V -> {
                            onPasteIntoSearch()
                            true
                        }

                        Key.One -> {
                            itemsViewModel.selectTab(InfoType.Audio.tabPosition)
                            true
                        }

                        Key.Two -> {
                            itemsViewModel.selectTab(InfoType.Video.tabPosition)
                            true
                        }

                        Key.Three -> {
                            itemsViewModel.selectTab(InfoType.DRM.tabPosition)
                            true
                        }

                        else -> false
                    }
                } else false
            },
        topBar = {
            val currentScreen = backstack.lastOrNull()
            if (currentScreen != SETTINGS_DESTINATION && currentScreen != ABOUT_DESTINATION) {
                Column {
                    if (isTwoPane || currentScreen != LIST_DESTINATION) {
                        TopAppBar(
                            title = {
                                Text(stringResource(R.string.app_name))
                            },
                            navigationIcon = {
                                if (!isTwoPane && currentScreen != LIST_DESTINATION) {
                                    TooltipIconButton(
                                        painter = painterResource(R.drawable.ic_back),
                                        contentDescription = stringResource(R.string.action_back)
                                    ) {
                                        mainViewModel.popBackstack()
                                    }
                                }
                            },
                            actions = {
                                val showWarning by remember {
                                    mutableStateOf(DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) })
                                }
                                GlobalActions(
                                    showWarning = showWarning,
                                    onDeviceIssuesClick = onDeviceIssuesClick,
                                    onDeviceInfoClick = onDeviceInfoClick,
                                    onSettingsClick = onSettingsClick,
                                    onShareDialogClick = onShareDetailed
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    } else {
                        ItemSearchBar(
                            viewModel = searchViewModel,
                            modifier = Modifier.focusRequester(searchFocusRequester),
                            onItemClick = onItemClick,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                            onShare = onShare,
                            onSettingsClick = onSettingsClick,
                            onDeviceInfoClick = onDeviceInfoClick,
                            onDeviceIssuesClick = onDeviceIssuesClick,
                            onVoiceSearchClick = onVoiceSearchClick,
                            onShareDialogClick = onShareDetailed
                        )
                    }

                    when (val status = updateStatus) {
                        is AppUpdateStatus.Downloading -> {
                            val label = stringResource(R.string.update_flexible_progress_description)
                            val progress = status.progress / 100f
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = label
                                        progressBarRangeInfo = ProgressBarRangeInfo(
                                            current = progress,
                                            range = 0f..100f
                                        )
                                    }
                            )
                        }
                        else -> {
                            // Empty for now, will think about how to use it later
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        NavDisplay(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            backStack = backstack,
            sceneStrategies = listOf(listDetailStrategy),
            onBack = {
                if (backstack.size > 1) {
                    val poppedScreen = backstack.removeAt(backstack.size - 1)
                    if (poppedScreen == SETTINGS_DESTINATION && needsRefresh) {
                        itemsViewModel.refreshData(context)
                        needsRefresh = false
                    }
                }
            }
        ) { key: Any ->
            when (key) {
                LIST_DESTINATION -> {
                    NavEntry(
                        key = key,
                        metadata = ListDetailSceneStrategy.listPane(
                            detailPlaceholder = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(stringResource(R.string.no_item_selected))
                                }
                            }
                        ) + ListDetailSceneStrategy.preferredPaneSize(width = 0.45f)
                    ) {
                        MainScreen(
                            modifier = Modifier.focusRequester(searchFocusRequester),
                            isWideScreen = isTwoPane,
                            onItemClick = onItemClick,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                            onShare = onShare,
                            onSettingsClick = onSettingsClick,
                            onDeviceInfoClick = onDeviceInfoClick,
                            onDeviceIssuesClick = onDeviceIssuesClick,
                            onVoiceSearchClick = onVoiceSearchClick,
                            onShareDialogClick = onShareDetailed
                        )
                    }
                }
                SETTINGS_DESTINATION -> {
                    NavEntry(
                        key = key,
                        metadata = NavDisplay.transitionSpec { slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut() }
                                + NavDisplay.popTransitionSpec { slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut() }                    ) {
                        SettingsScreen(
                            onBackClick = {
                                mainViewModel.popBackstack()
                                if (needsRefresh) {
                                    itemsViewModel.refreshData(context)
                                    needsRefresh = false
                                }
                            },
                            onAboutClick = { mainViewModel.pushBackstack(ABOUT_DESTINATION) },
                            onFeedbackClick = {
                                lifecycleOwner.lifecycleScope.launch {
                                    context.sendFeedbackEmail(snackbarHostState)
                                }
                            },
                            onSettingChanged = { keyChanged ->
                                if (keyChanged == "dynamic_theme" || keyChanged == "immersive_mode") {
                                    context.getActivity()?.let {
                                        ActivityCompat.recreate(it)
                                    }
                                } else {
                                    needsRefresh = true
                                }
                            }
                        )
                    }
                }
                ABOUT_DESTINATION -> {
                    NavEntry(
                        key = key,
                        metadata = NavDisplay.transitionSpec { slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut() }
                                + NavDisplay.popTransitionSpec { slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut() }                    ) {
                        AboutScreen(
                            snackbarHostState = snackbarHostState,
                            onBackClick = { mainViewModel.popBackstack() },
                            onRateAppClick = { launchStoreIntent(context) }
                        )
                    }
                }
                else -> {
                    NavEntry(
                        key = key,
                        metadata = ListDetailSceneStrategy.detailPane()
                    ) {
                        (key as? SimpleInfo)?.let { item ->
                            DetailsScreenWrapper(
                                item = item,
                                itemsViewModel = itemsViewModel
                            )
                        }
                    }
                }
            }
        }
    }

    when (openDialog) {
        DialogShown.DeviceInfo -> {
            BasicAlertDialog(
                onDismissRequest = { openDialog = DialogShown.None },
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                DeviceInfoScreen(
                    properties = getDeviceInfoCapabilities(context),
                    onShareClick = {
                        openDialog = DialogShown.None
                        onShareDeviceInfo()
                    },
                    onCloseClick = { openDialog = DialogShown.None }
                )
            }
        }
        DialogShown.DeviceIssues -> {
            BasicAlertDialog(
                onDismissRequest = { openDialog = DialogShown.None },
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                DeviceIssuesScreen(
                    deviceIssuesList = DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) },
                    onCloseClick = { openDialog = DialogShown.None }
                )
            }
        }
        DialogShown.ShareOptions -> {
            ShareSelectionDialog(
                isDrmTab = InfoType.currentInfoType == InfoType.DRM,
                hasSelectedItem = backstack.lastOrNull() != LIST_DESTINATION,
                onDismiss = { openDialog = DialogShown.None },
                onOptionSelected = onShareOptionSelected
            )
        }
        DialogShown.None -> {}
    }
}

@Composable
private fun DetailsScreenWrapper(
    item: SimpleInfo,
    itemsViewModel: ItemsViewModel
) {
    val context = LocalContext.current
    // Already cached details are shown right away, without the loading skeleton
    val cachedDetails = remember(item) { getCachedDetails(context, item) }
    var propertyList by remember(item) {
        mutableStateOf<ObjectList<DetailsProperty>>(cachedDetails?.first ?: emptyObjectList())
    }
    var knownProblems by remember(item) {
        mutableStateOf<ObjectList<KnownProblem>>(cachedDetails?.second ?: emptyObjectList())
    }
    var isLoading by remember(item) { mutableStateOf(cachedDetails == null) }

    val itemName = when (item) {
        is CodecSimpleInfo -> item.codecName
        is DrmSimpleInfo -> item.drmName
    }

    ReportDrawnAfter {
        snapshotFlow { isLoading }.first { !it }
    }

    LaunchedEffect(item) {
        loadDetails(context, item) { list, problems, loading ->
            propertyList = list
            knownProblems = problems
            isLoading = loading
        }

        itemsViewModel.refreshDetailsTrigger.collect {
            loadDetails(context, item) { list, problems, loading ->
                propertyList = list
                knownProblems = problems
                isLoading = loading
            }
        }
    }

    val hasKnownProblems = (item as? CodecSimpleInfo)?.hasKnownProblem == true

    DetailsScreen(
        itemName = itemName,
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading,
        hasKnownProblems = hasKnownProblems
    )
}

private suspend fun loadDetails(
    context: Context,
    item: Any,
    onResult: (ObjectList<DetailsProperty>, ObjectList<KnownProblem>, Boolean) -> Unit
) {
    val codecId = (item as? CodecSimpleInfo)?.codecId
    val codecName = (item as? CodecSimpleInfo)?.codecName
    val drmName = (item as? DrmSimpleInfo)?.drmName
    val drmUuid = (item as? DrmSimpleInfo)?.drmUuid

    val isCached = when {
        codecId != null && codecName != null -> isDetailedCodecInfoCached(codecId, codecName)
        drmName != null && drmUuid != null -> isDetailedDrmInfoCached(drmUuid)
        else -> false
    }
    // Cached details are already displayed, so there's no need to show the loading state
    if (!isCached) {
        onResult(emptyObjectList(), emptyObjectList(), true)
    }

    var problems: ObjectList<KnownProblem> = emptyObjectList()
    if (codecName != null) {
        loadDatabases(context)
        problems = findKnownProblems(context, codecName)
        // Update result with known problems while still loading properties
        if (!isCached && problems.isNotEmpty()) {
            onResult(emptyObjectList(), problems, true)
            yield()
        }
    }

    val properties = if (codecId != null && codecName != null && isDetailedCodecInfoCached(codecId, codecName)) {
        getDetailedCodecInfo(context, codecId, codecName)
    } else if (drmName != null && drmUuid != null && isDetailedDrmInfoCached(drmUuid)) {
        getDetailedDrmInfo(context, drmUuid, DrmVendor.getFromUuid(drmUuid))
    } else {
        withContext(Dispatchers.IO) {
            when {
                codecId != null && codecName != null ->
                    getDetailedCodecInfo(context, codecId, codecName)

                drmName != null && drmUuid != null ->
                    getDetailedDrmInfo(context, drmUuid, DrmVendor.getFromUuid(drmUuid))

                else -> emptyObjectList()
            }
        }
    }

    onResult(properties, problems, false)
}

private fun getCachedDetails(
    context: Context,
    item: SimpleInfo
): Pair<ObjectList<DetailsProperty>, ObjectList<KnownProblem>>? = when (item) {
    is CodecSimpleInfo -> if (DATABASES_INITIALIZED) {
        getCachedDetailedCodecInfo(item.codecId, item.codecName)?.let {
            it to findKnownProblems(context, item.codecName)
        }
    } else {
        null
    }
    is DrmSimpleInfo -> getCachedDetailedDrmInfo(item.drmUuid)?.let { it to emptyObjectList() }
}

private fun findKnownProblems(context: Context, codecName: String): ObjectList<KnownProblem> =
    if (KNOWN_PROBLEMS_DB.isNotEmpty()) {
        KNOWN_PROBLEMS_DB.fastFilter { it.isAffected(context, codecName) }
    } else {
        emptyObjectList()
    }