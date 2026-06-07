package com.parseus.codecinfo.ui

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
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.Settings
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
            timeText = { TimeText() }
        ) {
            NavDisplay(
                backStack = backstack,
                onBack = { if (backstack.size > 1) backstack.removeAt(backstack.size - 1) },
                modifier = modifier
            ) { key ->
                when (key) {
                    is WearNavKey.Home -> {
                        NavEntry(key) {
                            WearHomePager(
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
                                }
                            )
                        }
                    }

                    is WearNavKey.Search -> {
                        NavEntry(key) {
                            SwipeToDismissBox(
                                onDismissed = { backstack.remove(key) },
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    LaunchedEffect(key.initialQuery) {
                                        key.initialQuery?.let { searchViewModel.setSearchQuery(it) }
                                    }
                                    WearSearchScreen(
                                        viewModel = searchViewModel,
                                        onSearchClick = onVoiceSearchClick,
                                        onItemClick = { item ->
                                            if (item is String) {
                                                searchViewModel.setSearchQuery(item)
                                            } else {
                                                searchViewModel.addToHistory(context, searchViewModel.searchResultState.value.query)
                                                val detailsKey = WearNavKey.Details.fromItem(item)
                                                if (backstack.lastOrNull() != detailsKey) {
                                                    backstack.add(detailsKey)
                                                }
                                            }
                                        },
                                        onRemoveHistory = { query ->
                                            searchViewModel.removeFromHistory(context, query)
                                        },
                                        isAmbientMode = isAmbientMode
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Details -> {
                        NavEntry(key) {
                            SwipeToDismissBox(
                                onDismissed = { backstack.remove(key) },
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    WearDetailsWrapper(
                                        key = key,
                                        isAmbientMode = isAmbientMode,
                                        onShareClick = { onShareDetails(key.codecId, key.codecName, key.drmName, key.drmUuid) },
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.About -> {
                        NavEntry(key) {
                            SwipeToDismissBox(
                                onDismissed = { backstack.remove(key) },
                                userSwipeEnabled = !isAmbientMode
                            ) { isBackground ->
                                if (!isBackground) {
                                    val appVersion by aboutViewModel.appVersion.collectAsStateWithLifecycle()
                                    WearAboutScreen(
                                        appVersion = appVersion,
                                        onChangelogClick = { backstack.add(WearNavKey.Changelog) },
                                        onLicensesClick = { backstack.add(WearNavKey.Licenses) },
                                        onBugReportClick = { openUrl(context, ISSUE_PAGE) },
                                        onCodebergClick = { openUrl(context, REPOSITORY_PAGE) },
                                        onDismiss = { backstack.remove(key) },
                                        isAmbientMode = isAmbientMode
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Changelog -> {
                        NavEntry(key) {
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
                                if (!isBackground) {
                                    val entries by aboutViewModel.changelogEntries.collectAsStateWithLifecycle()
                                    WearChangelogScreen(
                                        changelogEntries = entries,
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Licenses -> {
                        NavEntry(key) {
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
                                if (!isBackground) {
                                    WearLicensesScreen(
                                        libraries = VARIANT_LIBRARIES,
                                        onLibraryClick = { openUrl(context, it.url) },
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Share -> {
                        NavEntry(key) {
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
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
                                        onActionClick = { action ->
                                            when (action.id) {
                                                ID_SHARE_ITEM_LIST -> onShareItemList(InfoType.currentInfoType == InfoType.DRM)
                                                ID_SHARE_ALL_INFO -> onShareAllInfo()
                                            }
                                        },
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.DeviceIssues -> {
                        NavEntry(key) {
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
                                if (!isBackground) {
                                    val deviceIssuesList = remember(context) {
                                        DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
                                    }
                                    WearDeviceIssuesScreen(
                                        deviceIssuesList = deviceIssuesList,
                                        isAmbientMode = isAmbientMode,
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.DeviceInfo -> {
                        NavEntry(key) {
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
                                if (!isBackground) {
                                    val properties = remember(context) { getDeviceInfoCapabilities(context) }
                                    WearDetailsScreen(
                                        itemName = stringResource(R.string.device_info),
                                        propertyList = properties,
                                        knownProblems = emptyObjectList(),
                                        isLoading = false,
                                        isAmbientMode = isAmbientMode,
                                        onShareClick = onShareDeviceInfo,
                                        onDismiss = { backstack.remove(key) }
                                    )
                                }
                            }
                        }
                    }

                    is WearNavKey.Settings -> {
                        NavEntry(key) {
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
                            SwipeToDismissBox(onDismissed = { backstack.remove(key) }) { isBackground ->
                                if (!isBackground) {
                                    WearSettingsScreen(onDismiss = { backstack.remove(key) })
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

private fun openUrl(context: android.content.Context, url: String) {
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
