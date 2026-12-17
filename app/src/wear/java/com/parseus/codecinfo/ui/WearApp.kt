package com.parseus.codecinfo.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.externalAppIntentFlags
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.TrackScreenState
import com.parseus.codecinfo.viewmodels.AboutViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import com.parseus.data.VARIANT_LIBRARIES
import java.util.UUID

@Composable
fun WearApp(
    backstack: MutableList<Any>,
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

    TrackScreenState(backstack.last().toString())

    CodecInfoTheme {
        AppScaffold(
            // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            timeText = { TimeText() }
        ) {
            NavDisplay(
                backStack = backstack,
                sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
                onBack = { if (backstack.size > 1) backstack.removeAt(backstack.size - 1) },
                modifier = modifier
            ) { key ->
                when (key) {
                    is WearNavKey.Home -> {
                        NavEntry(key) {
                            val onItemClickStable = remember(backstack) {
                                { item: SimpleInfo -> backstack.add(WearNavKey.Details.fromItem(item)); Unit }
                            }
                            val onMoreActionClickStable = remember(backstack, onSettingsClick) {
                                { action: MoreAction ->
                                    when (action.id) {
                                        ID_SEARCH -> backstack.add(WearNavKey.Search())
                                        ID_SHARE -> backstack.add(WearNavKey.Share)
                                        ID_WARNINGS -> backstack.add(WearNavKey.DeviceIssues)
                                        ID_DEVICE_INFO -> backstack.add(WearNavKey.DeviceInfo)
                                        ID_SETTINGS -> onSettingsClick()
                                        ID_ABOUT -> backstack.add(WearNavKey.About)
                                    }
                                    Unit
                                }
                            }
                            WearHomePager(
                                onItemClick = onItemClickStable,
                                onMoreActionClick = onMoreActionClickStable
                            )
                        }
                    }

                    is WearNavKey.Search -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val onItemClickStable = remember(context, searchViewModel, backstack) {
                                { item: SimpleInfo ->
                                    searchViewModel.addToHistory(context, searchViewModel.searchResultState.value.query)
                                    val detailsKey = WearNavKey.Details.fromItem(item)
                                    if (backstack.lastOrNull() != detailsKey) {
                                        backstack.add(detailsKey)
                                    }
                                    Unit
                                }
                            }
                            val onHistoryClickStable = remember(searchViewModel) {
                                { query: String -> searchViewModel.setSearchQuery(query) }
                            }
                            val onRemoveHistoryStable = remember(context, searchViewModel) {
                                { query: String -> searchViewModel.removeFromHistory(context, query) }
                            }

                            SwipeToDismissBox(
                                onDismissed = onDismissStable,
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    LaunchedEffect(key.initialQuery) {
                                        key.initialQuery?.let { searchViewModel.setSearchQuery(it) }
                                    }
                                    WearSearchScreen(
                                        viewModel = searchViewModel,
                                        onSearchClick = onVoiceSearchClick,
                                        onItemClick = onItemClickStable,
                                        onHistoryClick = onHistoryClickStable,
                                        onRemoveHistory = onRemoveHistoryStable,
                                        isAmbientMode = isAmbientMode
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Details -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val onShareClickStable = remember(key, onShareDetails) {
                                { onShareDetails(key.codecId, key.codecName, key.drmName, key.drmUuid) }
                            }

                            SwipeToDismissBox(
                                onDismissed = onDismissStable,
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    WearDetailsWrapper(
                                        key = key,
                                        isAmbientMode = isAmbientMode,
                                        onShareClick = onShareClickStable,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.About -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val onChangelogClickStable = remember(backstack) { { backstack.add(WearNavKey.Changelog); Unit } }
                            val onLicensesClickStable = remember(backstack) { { backstack.add(WearNavKey.Licenses); Unit } }
                            val onBugReportClickStable = remember(context) { { openUrl(context, ISSUE_PAGE) } }
                            val onCodebergClickStable = remember(context) { { openUrl(context, REPOSITORY_PAGE) } }

                            SwipeToDismissBox(
                                onDismissed = onDismissStable,
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    val appVersion by aboutViewModel.appVersion.collectAsStateWithLifecycle()
                                    WearAboutScreen(
                                        appVersion = appVersion,
                                        onChangelogClick = onChangelogClickStable,
                                        onLicensesClick = onLicensesClickStable,
                                        onBugReportClick = onBugReportClickStable,
                                        onCodebergClick = onCodebergClickStable,
                                        onDismiss = onDismissStable,
                                        isAmbientMode = isAmbientMode
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Changelog -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
                                    val entries by aboutViewModel.changelogEntries.collectAsStateWithLifecycle()
                                    WearChangelogScreen(
                                        changelogEntries = entries,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Licenses -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val onLibraryClickStable = remember(context) { { lib: com.parseus.codecinfo.data.Library -> openUrl(context, lib.url) } }

                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
                                    WearLicensesScreen(
                                        libraries = VARIANT_LIBRARIES,
                                        onLibraryClick = onLibraryClickStable,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Share -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val onActionClickStable = remember(onShareItemList, onShareAllInfo) {
                                { action: MoreAction ->
                                    when (action.id) {
                                        ID_SHARE_ITEM_LIST -> onShareItemList(InfoType.currentInfoType == InfoType.DRM)
                                        ID_SHARE_ALL_INFO -> onShareAllInfo()
                                    }
                                    Unit
                                }
                            }

                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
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
                                        onActionClick = onActionClickStable,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.DeviceIssues -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
                                    val deviceIssuesList = remember(context) {
                                        DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
                                    }
                                    WearDeviceIssuesScreen(
                                        deviceIssuesList = deviceIssuesList,
                                        isAmbientMode = isAmbientMode,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.DeviceInfo -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
                                    val properties = remember(context) { getDeviceInfoCapabilities(context) }
                                    WearDetailsScreen(
                                        itemName = stringResource(R.string.device_info),
                                        propertyList = properties,
                                        knownProblems = emptyObjectList(),
                                        isLoading = false,
                                        isAmbientMode = isAmbientMode,
                                        onShareClick = onShareDeviceInfo,
                                        onDismiss = onDismissStable
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Settings -> {
                        NavEntry(key) {
                            val onDismissStable = remember(backstack, key) { { backstack.remove(key); Unit } }
                            val settingsRepository = context.settingsRepository
                            val initialSettings = remember { settingsRepository.getSettingsSync() }
                            DisposableEffect(key) {
                                onDispose {
                                    val currentSettings = settingsRepository.getSettingsSync()
                                    if (shouldReload(initialSettings, currentSettings)) {
                                        itemsViewModel.refreshData(context)
                                    }
                                }
                            }
                            SwipeToDismissBox(onDismissed = onDismissStable) { isBackground ->
                                if (!isBackground) {
                                    WearSettingsScreen(onDismiss = onDismissStable)
                                }
                            }
                        }
                    }
                    else -> NavEntry(key) {}
                }
            }
        }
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
    val backstack = remember { mutableStateListOf<Any>(WearNavKey.Home) }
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
