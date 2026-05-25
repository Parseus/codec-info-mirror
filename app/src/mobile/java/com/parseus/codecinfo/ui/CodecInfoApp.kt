package com.parseus.codecinfo.ui

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.NavEntry
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoCached
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.isDetailedDrmInfoCached
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.copyDetails
import com.parseus.codecinfo.utils.copyName
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.getActivity
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.shareItem
import com.parseus.codecinfo.viewmodels.AppUpdateStatus
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CodecInfoApp : Application() {

    override fun onCreate(): Unit = trace("CodecInfoApp.onCreate") {
        super.onCreate()

        // Trigger DataStore initialization early
        settingsRepository

        enableSettingsIntentFilter()
    }

    private fun enableSettingsIntentFilter() {
        val pm = packageManager
        val standardComponentName = ComponentName(packageName, "alias.SettingsActivity")
        val samsungComponentName = ComponentName(packageName, "alias.SettingsActivitySamsung")

        // This is done to avoid duplicate settings entries on Samsung devices.
        if (Build.MANUFACTURER != "samsung") {
            pm.setComponentEnabledSetting(samsungComponentName, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(standardComponentName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        } else {
            pm.setComponentEnabledSetting(samsungComponentName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(standardComponentName, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }

}

private const val LIST_DESTINATION = "list"

enum class DialogShown {
    None, DeviceInfo, DeviceIssues, ShareOptions
}

@Composable
fun CodecInfoMainApp(
    itemsViewModel: ItemsViewModel,
    searchViewModel: SearchViewModel,
    thirdPartyViewModel: ThirdPartyViewModel,
    snackbarHostState: SnackbarHostState,
    onSettingsClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareSingleItem: (String, String) -> Unit,
    onShareOptionSelected: (Int) -> Unit,
    onDetailItemChanged: (Any?) -> Unit,
    onShareDeviceInfo: () -> Unit,
    onCopyCurrentItem: () -> Unit,
    onPasteIntoSearch: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.smallestScreenWidthDp >= 600

    val backstack = remember { mutableStateListOf<Any>(LIST_DESTINATION) }
    val listDetailStrategy = rememberListDetailSceneStrategy<Any>(
        paneExpansionDragHandle = {
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    )

    val searchFocusRequester = remember { FocusRequester() }

    val updateStatus by thirdPartyViewModel.inAppUpdateStatus.collectAsStateWithLifecycle()

    var openDialog by remember { mutableStateOf(DialogShown.None) }
    val onDeviceInfoClick = { openDialog = DialogShown.DeviceInfo }
    val onDeviceIssuesClick = { openDialog = DialogShown.DeviceIssues }
    val onShareDetailed = {
        if (Build.VERSION.SDK_INT >= 34) {
            onShareOptionSelected(if (backstack.lastOrNull() != LIST_DESTINATION) 2 else 0)
        } else {
            openDialog = DialogShown.ShareOptions
        }
    }

    LaunchedEffect(backstack.lastOrNull()) {
        val last = backstack.lastOrNull()
        onDetailItemChanged(if (last != LIST_DESTINATION) last else null)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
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
            Column {
                if (isWideScreen) {
                    TopAppBar(
                        title = {
                            Text(stringResource(R.string.app_name))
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
                        }
                    )
                } else {
                    ItemSearchBar(
                        viewModel = searchViewModel,
                        modifier = Modifier.focusRequester(searchFocusRequester),
                        onItemClick = { item ->
                            if (backstack.lastOrNull() != item) {
                                backstack.add(item)
                            }
                        },
                        onCopyName = { item -> copyName(context, item) },
                        onCopyDetails = { item -> copyDetails(context, lifecycleOwner, item) },
                        onShare = { item ->
                            shareItem(context, lifecycleOwner, item, onShareSingleItem)
                        },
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
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        NavDisplay(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            backStack = backstack,
            sceneStrategies = listOf(listDetailStrategy),
            onBack = { if (backstack.size > 1) backstack.removeAt(backstack.size - 1) }
        ) { key: Any ->
            when (key) {
                LIST_DESTINATION -> {
                    NavEntry(
                        key = key,
                        metadata = ListDetailSceneStrategy.listPane() + ListDetailSceneStrategy.preferredPaneSize(width = 0.45f)
                    ) {
                        MainScreen(
                            modifier = Modifier.focusRequester(searchFocusRequester),
                            viewModel = itemsViewModel,
                            searchViewModel = searchViewModel,
                            isWideScreen = isWideScreen,
                            onItemClick = { item ->
                                if (backstack.lastOrNull() != item) {
                                    backstack.add(item)
                                }
                            },
                            onCopyName = { item -> copyName(context, item) },
                            onCopyDetails = { item -> copyDetails(context, lifecycleOwner, item) },
                            onShare = { item ->
                                shareItem(context, lifecycleOwner, item, onShareSingleItem)
                            },
                            onSettingsClick = onSettingsClick,
                            onDeviceInfoClick = onDeviceInfoClick,
                            onDeviceIssuesClick = onDeviceIssuesClick,
                            onVoiceSearchClick = onVoiceSearchClick,
                            onShareDialogClick = onShareDetailed
                        )
                    }
                }
                else -> {
                    NavEntry(
                        key = key,
                        metadata = ListDetailSceneStrategy.detailPane()
                    ) {
                        DetailsScreenWrapper(
                            item = key,
                            itemsViewModel = itemsViewModel
                        )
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
    item: Any,
    itemsViewModel: ItemsViewModel
) {
    val context = LocalContext.current
    var propertyList by remember { mutableStateOf<ObjectList<DetailsProperty>>(emptyObjectList()) }
    var knownProblems by remember { mutableStateOf<ObjectList<KnownProblem>>(emptyObjectList()) }
    var isLoading by remember { mutableStateOf(false) }

    val itemName = when (item) {
        is CodecSimpleInfo -> item.codecName
        is DrmSimpleInfo -> item.drmName
        else -> ""
    }

    LaunchedEffect(item) {
        (context.getActivity() as? ComponentActivity)?.fullyDrawnReporter?.addReporter()

        launch {
            itemsViewModel.refreshDetailsTrigger.collect {
                loadDetails(context, item) { p, k, l ->
                    propertyList = p
                    knownProblems = k
                    isLoading = l
                }
            }
        }

        loadDetails(context, item) { p, k, l ->
            propertyList = p
            knownProblems = k
            isLoading = l
        }

        (context.getActivity() as? ComponentActivity)?.fullyDrawnReporter?.removeReporter()
    }

    DetailsScreen(
        itemName = itemName,
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading
    )
}

private suspend fun loadDetails(
    context: android.content.Context,
    item: Any,
    onResult: (ObjectList<DetailsProperty>, ObjectList<KnownProblem>, Boolean) -> Unit
) {
    onResult(emptyObjectList(), emptyObjectList(), true)

    val codecId = (item as? CodecSimpleInfo)?.codecId
    val codecName = (item as? CodecSimpleInfo)?.codecName
    val drmName = (item as? DrmSimpleInfo)?.drmName
    val drmUuid = (item as? DrmSimpleInfo)?.drmUuid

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

    if (codecName != null) {
        loadDatabases(context)
    }
    val problems = if (codecName != null && KNOWN_PROBLEMS_DB.isNotEmpty()) {
        KNOWN_PROBLEMS_DB.fastFilter {
            it.isAffected(context, codecName)
        }
    } else {
        emptyObjectList()
    }

    onResult(properties, problems, false)
}
