package com.parseus.codecinfo.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.VARIANT_LIBRARIES
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScreenState
import com.parseus.codecinfo.utils.externalAppIntentFlags
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.viewmodels.AboutViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun WearApp(
    backstack: MutableList<WearNavKey>,
    onVoiceSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShareDetails: (codecId: String?, codecName: String?, drmName: String?, drmUuid: UUID?) -> Unit,
    onShareDeviceInfo: () -> Unit,
    onShareItemList: (Boolean) -> Unit,
    onShareAllInfo: () -> Unit,
    modifier: Modifier = Modifier,
    itemsViewModel: ItemsViewModel = viewModel(),
    aboutViewModel: AboutViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel()
) {
    val context = LocalContext.current
    val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()
    val hasDeviceIssues by produceState(initialValue = false, context) {
        value = withContext(Dispatchers.IO) {
            loadDatabases(context)
            DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) }
        }
    }

    TrackScreenState(backstack.last().toString())

    val saveableStateDecorator = rememberSaveableStateHolderNavEntryDecorator<WearNavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<WearNavKey>()
    val entryDecorators = remember(saveableStateDecorator, viewModelStoreDecorator) {
        listOf(saveableStateDecorator, viewModelStoreDecorator)
    }
    val swipeDismissableStrategy = rememberSwipeDismissableSceneStrategy<WearNavKey>()
    val sceneStrategies = remember(swipeDismissableStrategy) {
        listOf(swipeDismissableStrategy)
    }

    AppScaffold(
        // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        timeText = { TimeText() }
    ) {
        NavDisplay(
            backStack = backstack,
            entryDecorators = entryDecorators,
            sceneStrategies = sceneStrategies,
            onBack = { if (!isAmbientMode && backstack.size > 1) backstack.removeAt(backstack.size - 1) },
            modifier = modifier,
            entryProvider = entryProvider {
                entry<WearNavKey.Home> {
                    WearHomePager(
                        hasDeviceIssues = hasDeviceIssues,
                        onItemClick = { item -> backstack.add(WearNavKey.Details.fromItem(item)) },
                        onMoreActionClick = { action ->
                            when (action.id) {
                                ID_SEARCH -> backstack.add(WearNavKey.Search())
                                ID_SHARE -> backstack.add(WearNavKey.Share)
                                ID_WARNINGS -> backstack.add(WearNavKey.DeviceIssues)
                                ID_DEVICE_INFO -> backstack.add(WearNavKey.DeviceInfo)
                                ID_SETTINGS -> onSettingsClick()
                                ID_ABOUT -> backstack.add(WearNavKey.About)
                            }
                        },
                        viewModel = itemsViewModel
                    )
                }

                entry<WearNavKey.Search> { key ->
                    LaunchedEffect(key.initialQuery) {
                        key.initialQuery?.let { searchViewModel.setSearchQuery(it) }
                    }
                    WearSearchScreen(
                        viewModel = searchViewModel,
                        onSearchClick = onVoiceSearchClick,
                        onItemClick = { item ->
                            searchViewModel.addToHistory(context, searchViewModel.searchResultState.value.query)
                            val detailsKey = WearNavKey.Details.fromItem(item)
                            if (backstack.lastOrNull() != detailsKey) {
                                backstack.add(detailsKey)
                            }
                        },
                        onHistoryClick = { query -> searchViewModel.setSearchQuery(query) },
                        onRemoveHistory = { query -> searchViewModel.removeFromHistory(context, query) },
                        isAmbientMode = isAmbientMode
                    )
                }

                entry<WearNavKey.Details> { key ->
                    WearDetailsWrapper(
                        key = key,
                        isAmbientMode = isAmbientMode,
                        onShareClick = { onShareDetails(key.codecId, key.codecName, key.drmName, key.drmUuid) },
                        itemsViewModel = itemsViewModel
                    )
                }

                entry<WearNavKey.About> {
                    val appVersion by aboutViewModel.appVersion.collectAsStateWithLifecycle()
                    WearAboutScreen(
                        appVersion = appVersion,
                        onChangelogClick = { backstack.add(WearNavKey.Changelog) },
                        onLicensesClick = { backstack.add(WearNavKey.Licenses) },
                        onBugReportClick = { openUrl(context, ISSUE_PAGE) },
                        onCodebergClick = { openUrl(context, REPOSITORY_PAGE) },
                        isAmbientMode = isAmbientMode
                    )
                }

                entry<WearNavKey.Changelog> {
                    val entries by aboutViewModel.changelogEntries.collectAsStateWithLifecycle()
                    WearChangelogScreen(
                        changelogEntries = entries
                    )
                }

                entry<WearNavKey.Licenses> {
                    WearLicensesScreen(
                        libraries = VARIANT_LIBRARIES,
                        onLibraryClick = { lib -> openUrl(context, lib.url) }
                    )
                }

                entry<WearNavKey.Share> {
                    WearShareScreen(
                        actions = remember {
                            val isDrm = InfoType.currentInfoType == InfoType.DRM
                            val titleResId = if (isDrm) R.string.drm_list else R.string.codec_list
                            objectListOf(
                                MoreAction(ID_SHARE_ITEM_LIST, titleResId, R.drawable.ic_share),
                                MoreAction(ID_SHARE_ALL_INFO, R.string.codec_drm_all_info, R.drawable.ic_share)
                            )
                        },
                        isAmbientMode = isAmbientMode,
                        onActionClick = { action ->
                            when (action.id) {
                                ID_SHARE_ITEM_LIST -> onShareItemList(InfoType.currentInfoType == InfoType.DRM)
                                ID_SHARE_ALL_INFO -> onShareAllInfo()
                            }
                        }
                    )
                }

                entry<WearNavKey.DeviceIssues> {
                    val deviceIssuesList by produceState<ObjectList<KnownProblem>>(
                        initialValue = emptyObjectList(),
                        context
                    ) {
                        value = withContext(Dispatchers.IO) {
                            loadDatabases(context)
                            DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
                        }
                    }
                    WearDeviceIssuesScreen(
                        deviceIssuesList = deviceIssuesList,
                        isAmbientMode = isAmbientMode
                    )
                }

                entry<WearNavKey.DeviceInfo> {
                    val properties by produceState<ObjectList<DetailsProperty>?>(
                        initialValue = null,
                        context
                    ) {
                        value = withContext(Dispatchers.IO) { getDeviceInfoCapabilities(context) }
                    }
                    WearDetailsScreen(
                        itemName = stringResource(R.string.device_info),
                        propertyList = properties ?: emptyObjectList(),
                        knownProblems = emptyObjectList(),
                        isLoading = properties == null,
                        isAmbientMode = isAmbientMode,
                        onShareClick = onShareDeviceInfo
                    )
                }

                entry<WearNavKey.Settings> { key ->
                    val settingsRepository = context.settingsRepository
                    val initialSettings = remember { settingsRepository.getSettingsSync() }
                    DisposableEffect(key) {
                        onDispose {
                            val currentSettings = settingsRepository.getSettingsSync()
                            if (shouldReload(initialSettings, currentSettings)) {
                                itemsViewModel.refreshData(context)
                                searchViewModel.refreshIfInitialized(context)
                            }
                        }
                    }
                    WearSettingsScreen()
                }
            }
        )
    }
}

private fun shouldReload(old: Settings, new: Settings): Boolean {
    return old.filterType != new.filterType
            || old.sortType != new.sortType
            || old.showAliases != new.showAliases
            || old.showHwIcon != new.showHwIcon
            || old.showHwCodecsOnly != new.showHwCodecsOnly
            || old.saveDetailsToLogcat != new.saveDetailsToLogcat
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
        addFlags(externalAppIntentFlags)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
    }
}

private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"

private const val ID_SEARCH = 1
private const val ID_SHARE = 2
private const val ID_WARNINGS = 3
private const val ID_SETTINGS = 4
private const val ID_ABOUT = 5
private const val ID_DEVICE_INFO = 6

private const val ID_SHARE_ITEM_LIST = 1
private const val ID_SHARE_ALL_INFO = 2

@WearPreviewDevices
@Composable
private fun WearAppPreview() {
    val backstack = remember { mutableStateListOf<WearNavKey>(WearNavKey.Home) }
    CodecInfoTheme {
        WearApp(
            backstack = backstack,
            onVoiceSearchClick = {},
            onSettingsClick = {},
            onShareDetails = { _, _, _, _ -> },
            onShareDeviceInfo = {},
            onShareItemList = {},
            onShareAllInfo = {}
        )
    }
}
