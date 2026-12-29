package com.parseus.codecinfo.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.OpenOnPhoneDialog
import androidx.wear.compose.material3.OpenOnPhoneDialogDefaults
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.openOnPhoneDialogCurvedText
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.VARIANT_LIBRARIES
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScreenState
import com.parseus.codecinfo.utils.externalAppIntentFlags
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.isPhoneExportAvailable
import com.parseus.codecinfo.utils.isShareIntentAvailable
import com.parseus.codecinfo.utils.openUrlOnPhone
import com.parseus.codecinfo.utils.rememberPhysicalButtonShortcut
import com.parseus.codecinfo.viewmodels.AboutViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class WearConfirmationState(
    val isSuccess: Boolean,
    @param:StringRes val messageRes: Int,
)

// The Navigation 3 back stack is hoisted to the activity and mutated here by design.
@Suppress("ComposeMutableParameters")
@Composable
fun WearApp(
    backstack: MutableList<WearNavKey>,
    onVoiceSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onExportRequest: (ExportRequest) -> Unit,
    modifier: Modifier = Modifier,
    isExporting: Boolean = false,
    confirmationState: WearConfirmationState? = null,
    onDismissConfirmation: () -> Unit = {},
    itemsViewModel: ItemsViewModel = viewModel(),
    aboutViewModel: AboutViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()
    val showHwIcon by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.showHwIcon }
                    .distinctUntilChanged()
            }
            .collectAsStateWithLifecycle(
                initialValue =
                    remember(context) { context.settingsRepository.getSettingsSync().showHwIcon }
            )
    val searchButtonShortcut = rememberPhysicalButtonShortcut()
    val hasDeviceIssues by
        produceState(initialValue = false, context) {
            value =
                withContext(Dispatchers.IO) {
                    loadDatabases(context)
                    DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) }
                }
        }

    var showOpenOnPhoneDialog by remember { mutableStateOf(false) }
    var localConfirmationState by remember { mutableStateOf<WearConfirmationState?>(null) }
    var isOpeningUrl by remember { mutableStateOf(false) }
    val onOpenUrl: (String) -> Unit = { url ->
        if (!isOpeningUrl) {
            isOpeningUrl = true
            coroutineScope.launch {
                try {
                    if (context.openUrlOnPhone(url.toUri())) {
                        showOpenOnPhoneDialog = true
                    } else if (!openUrl(context, url)) {
                        localConfirmationState =
                            WearConfirmationState(
                                isSuccess = false,
                                messageRes = R.string.no_apps_for_action,
                            )
                    }
                } finally {
                    isOpeningUrl = false
                }
            }
        }
    }

    var needsRefresh by rememberSaveable { mutableStateOf(false) }
    val isSettingsOpen = backstack.any { it == WearNavKey.Settings }
    LaunchedEffect(isSettingsOpen) {
        if (!isSettingsOpen && needsRefresh) {
            itemsViewModel.refreshData(context)
            searchViewModel.refreshIfInitialized(context)
            needsRefresh = false
        }
    }

    TrackScreenState(backstack.last().toString())

    val saveableStateDecorator = rememberSaveableStateHolderNavEntryDecorator<WearNavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<WearNavKey>()
    val entryDecorators =
        remember(saveableStateDecorator, viewModelStoreDecorator) {
            listOf(saveableStateDecorator, viewModelStoreDecorator)
        }
    val swipeDismissableStrategy = rememberSwipeDismissableSceneStrategy<WearNavKey>()
    val sceneStrategies =
        remember(swipeDismissableStrategy) {
            listOf(swipeDismissableStrategy)
        }

    AppScaffold(
        // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
        modifier = Modifier.semantics { testTagsAsResourceId = true }
    ) {
        NavDisplay(
            backStack = backstack,
            entryDecorators = entryDecorators,
            sceneStrategies = sceneStrategies,
            onBack = {
                if (!isAmbientMode && backstack.size > 1) backstack.removeAt(backstack.size - 1)
            },
            modifier = modifier,
            entryProvider =
                entryProvider {
                    entry<WearNavKey.Home> {
                        val audioList by itemsViewModel.allAudioState.collectAsStateWithLifecycle()
                        val videoList by itemsViewModel.allVideoState.collectAsStateWithLifecycle()
                        val drmList by itemsViewModel.allDrmsState.collectAsStateWithLifecycle()
                        WearHomePager(
                            audioList = audioList,
                            videoList = videoList,
                            drmList = drmList,
                            isAmbientMode = isAmbientMode,
                            showHwIcon = showHwIcon,
                            selectTabFlow = itemsViewModel.selectTabFlow,
                            onLoadItems = { infoType ->
                                when (infoType) {
                                    InfoType.Audio -> itemsViewModel.updateAudioList(context)
                                    InfoType.Video -> itemsViewModel.updateVideoList(context)
                                    InfoType.DRM -> itemsViewModel.updateDrmList(context)
                                }
                            },
                            onCurrentPageChanged = { page ->
                                itemsViewModel.currentHomePage = page
                            },
                            onScrollStateChanged = { sourceKey, isScrolling ->
                                itemsViewModel.setScrolling(sourceKey, isScrolling)
                            },
                            onVisibleItemsChanged = { items ->
                                itemsViewModel.prefetchVisibleItems(context, items)
                            },
                            hasDeviceIssues = hasDeviceIssues,
                            onItemClick = { item ->
                                backstack.add(WearNavKey.Details.fromItem(item))
                            },
                            onMoreActionClick = { action ->
                                when (action.id) {
                                    ID_SEARCH -> {
                                        searchViewModel.clearSearchQuery()
                                        backstack.add(WearNavKey.Search)
                                    }
                                    ID_SHARE -> backstack.add(WearNavKey.Share(scope = null))
                                    ID_WARNINGS -> backstack.add(WearNavKey.DeviceIssues)
                                    ID_DEVICE_INFO -> backstack.add(WearNavKey.DeviceInfo)
                                    ID_SETTINGS -> onSettingsClick()
                                    ID_ABOUT -> backstack.add(WearNavKey.About)
                                }
                            },
                        )
                    }

                    entry<WearNavKey.Search> {
                        LaunchedEffect(searchViewModel, context) {
                            searchViewModel.initData(context)
                        }
                        val searchResultState by
                            searchViewModel.searchResultState.collectAsStateWithLifecycle()
                        val suggestionState by
                            searchViewModel.suggestionState.collectAsStateWithLifecycle()
                        WearSearchScreenContent(
                            searchResultState = searchResultState,
                            suggestionState = suggestionState,
                            showHwIcon = showHwIcon,
                            onSearchClick = onVoiceSearchClick,
                            onClearQuery = { searchViewModel.clearSearchQuery() },
                            onItemClick = { item ->
                                searchViewModel.addToHistory(
                                    context,
                                    searchViewModel.searchResultState.value.query,
                                )
                                val detailsKey = WearNavKey.Details.fromItem(item)
                                if (backstack.lastOrNull() != detailsKey) {
                                    backstack.add(detailsKey)
                                }
                            },
                            onHistoryClick = { query -> searchViewModel.setSearchQuery(query) },
                            onRemoveHistory = { query ->
                                searchViewModel.removeFromHistory(context, query)
                            },
                            isAmbientMode = isAmbientMode,
                            searchButtonShortcut = searchButtonShortcut,
                        )
                    }

                    entry<WearNavKey.Details> { key ->
                        WearDetailsWrapper(
                            key = key,
                            isAmbientMode = isAmbientMode,
                            onShareClick = {
                                val scope =
                                    when {
                                        key.codecId != null && key.codecName != null ->
                                            ExportScope.CodecDetails(key.codecId, key.codecName)
                                        key.drmName != null && key.drmUuid != null ->
                                            ExportScope.DrmDetails(key.drmName, key.drmUuid)
                                        else -> null
                                    }
                                if (scope != null) {
                                    backstack.add(WearNavKey.Share(scope))
                                }
                            },
                            refreshDetailsTrigger = itemsViewModel.refreshDetailsTrigger,
                            onUrlClick = onOpenUrl,
                        )
                    }

                    entry<WearNavKey.About> {
                        val appVersion by aboutViewModel.appVersion.collectAsStateWithLifecycle()
                        WearAboutScreen(
                            appVersion = appVersion,
                            onChangelogClick = { backstack.add(WearNavKey.Changelog) },
                            onLicensesClick = { backstack.add(WearNavKey.Licenses) },
                            onBugReportClick = { onOpenUrl(ISSUE_PAGE) },
                            onCodebergClick = { onOpenUrl(REPOSITORY_PAGE) },
                            onPrivacyPolicyClick = { onOpenUrl(PRIVACY_POLICY_PAGE) },
                            isAmbientMode = isAmbientMode,
                            physicalButtonShortcut = searchButtonShortcut,
                        )
                    }

                    entry<WearNavKey.Changelog> {
                        val entries by aboutViewModel.changelogEntries.collectAsStateWithLifecycle()
                        WearChangelogScreen(
                            changelogEntries = entries,
                            isAmbientMode = isAmbientMode,
                        )
                    }

                    entry<WearNavKey.Licenses> {
                        WearLicensesScreen(
                            libraries = VARIANT_LIBRARIES,
                            onLibraryClick = { lib -> onOpenUrl(lib.url) },
                            isAmbientMode = isAmbientMode,
                        )
                    }

                    entry<WearNavKey.Share> { key ->
                        val formatPref by
                            remember(context) {
                                    context.settingsRepository.settingsStateFlow
                                        .map { it.exportFormat }
                                        .distinctUntilChanged()
                                }
                                .collectAsStateWithLifecycle(
                                    initialValue =
                                        remember(context) {
                                            context.settingsRepository
                                                .getSettingsSync()
                                                .exportFormat
                                        }
                                )
                        val selectedFormat = ExportFormat.fromPrefValue(formatPref)
                        val isPhoneExportAvailable by
                            produceState(initialValue = false, context) {
                                value = context.isPhoneExportAvailable()
                            }
                        val isShareAvailable by
                            produceState(initialValue = false, context, selectedFormat) {
                                value =
                                    withContext(Dispatchers.IO) {
                                        context.isShareIntentAvailable(selectedFormat.mimeType)
                                    }
                            }

                        WearShareScreen(
                            scope = key.scope,
                            selectedFormat = selectedFormat,
                            isPhoneExportAvailable = isPhoneExportAvailable,
                            isShareAvailable = isShareAvailable,
                            isAmbientMode = isAmbientMode,
                            isExporting = isExporting,
                            onCycleFormat = {
                                val next = selectedFormat.next()
                                coroutineScope.launch {
                                    context.settingsRepository.setExportFormat(next.prefValue)
                                }
                            },
                            onScopeSelected = { chosenScope ->
                                if (isPhoneExportAvailable) {
                                    backstack.add(WearNavKey.Share(chosenScope))
                                } else {
                                    onExportRequest(
                                        ExportRequest(
                                            chosenScope,
                                            selectedFormat,
                                            ExportAction.Share,
                                        )
                                    )
                                }
                            },
                            onActionSelected = { chosenScope, action ->
                                onExportRequest(ExportRequest(chosenScope, selectedFormat, action))
                            },
                        )
                    }

                    entry<WearNavKey.DeviceIssues> {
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
                        WearDeviceIssuesScreen(
                            deviceIssuesList = deviceIssuesList,
                            isAmbientMode = isAmbientMode,
                            onUrlClick = onOpenUrl,
                        )
                    }

                    entry<WearNavKey.DeviceInfo> {
                        val properties by
                            produceState<ObjectList<DetailsProperty>?>(
                                initialValue = null,
                                context,
                            ) {
                                value =
                                    withContext(Dispatchers.IO) {
                                        getDeviceInfoCapabilities(context)
                                    }
                            }
                        WearDetailsScreen(
                            itemName = stringResource(R.string.device_info),
                            propertyList = properties ?: emptyObjectList(),
                            knownProblems = emptyObjectList(),
                            isLoading = properties == null,
                            isAmbientMode = isAmbientMode,
                            onShareClick = {
                                backstack.add(WearNavKey.Share(ExportScope.DeviceInfo))
                            },
                        )
                    }

                    entry<WearNavKey.Settings> {
                        WearSettingsScreen(
                            isAmbientMode = isAmbientMode,
                            onSettingChanged = { key ->
                                if (key in RELOAD_SETTING_KEYS) {
                                    needsRefresh = true
                                }
                            },
                        )
                    }
                },
        )

        val openOnPhoneText = OpenOnPhoneDialogDefaults.text
        val openOnPhoneStyle = OpenOnPhoneDialogDefaults.curvedTextStyle
        OpenOnPhoneDialog(
            visible = showOpenOnPhoneDialog && !isAmbientMode,
            onDismissRequest = { showOpenOnPhoneDialog = false },
            curvedText = {
                openOnPhoneDialogCurvedText(text = openOnPhoneText, style = openOnPhoneStyle)
            },
        )

        val activeConfirmation = localConfirmationState ?: confirmationState
        val dismissConfirmation: () -> Unit = {
            if (localConfirmationState != null) {
                localConfirmationState = null
            } else {
                onDismissConfirmation()
            }
        }
        val confirmationStyle = ConfirmationDialogDefaults.curvedTextStyle
        val confirmationText = activeConfirmation?.let { stringResource(it.messageRes) }.orEmpty()
        SuccessConfirmationDialog(
            visible = activeConfirmation?.isSuccess == true && !isAmbientMode,
            onDismissRequest = dismissConfirmation,
            curvedText = {
                confirmationDialogCurvedText(text = confirmationText, style = confirmationStyle)
            },
        )
        FailureConfirmationDialog(
            visible = activeConfirmation?.isSuccess == false && !isAmbientMode,
            onDismissRequest = dismissConfirmation,
            curvedText = {
                confirmationDialogCurvedText(text = confirmationText, style = confirmationStyle)
            },
        )
    }
}

private val RELOAD_SETTING_KEYS =
    setOf(
        "known_values_color_profiles",
        "known_values_profile_levels",
        "known_resolutions",
        "save_details_to_logcat",
        "filter_type",
        "sort_type",
        "show_aliases",
        "show_hw_codecs_only",
    )

private fun openUrl(context: Context, url: String): Boolean {
    val intent =
        Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(externalAppIntentFlags)
        }
    return try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"
private const val PRIVACY_POLICY_PAGE =
    "https://codeberg.org/Parseus/codecinfo/src/branch/master/PrivacyPolicy.md"

private const val ID_SEARCH = 1
private const val ID_SHARE = 2
private const val ID_WARNINGS = 3
private const val ID_SETTINGS = 4
private const val ID_ABOUT = 5
private const val ID_DEVICE_INFO = 6

@WearPreviewDevices
@Composable
private fun WearAppPreview() {
    val backstack = remember { mutableStateListOf<WearNavKey>(WearNavKey.Home) }
    CodecInfoTheme {
        WearApp(
            backstack = backstack,
            onVoiceSearchClick = {},
            onSettingsClick = {},
            onExportRequest = {},
        )
    }
}
