package com.parseus.codecinfo.ui

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.net.toUri
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.ui.externalLinks.TvFallbackWebBrowser
import com.parseus.codecinfo.ui.settings.TvSettingsScreen
import com.parseus.codecinfo.utils.*
import com.parseus.codecinfo.viewmodels.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TvCodecInfoApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current

    val mainViewModel: MainViewModel = viewModel()
    val itemsViewModel: ItemsViewModel = viewModel()
    val searchViewModel: SearchViewModel = viewModel()
    val backstack = mainViewModel.backstack

    TrackScreenState(backstack.last().toString())

    var needsRefresh by rememberSaveable { mutableStateOf(false) }

    val hasDeviceIssues by produceState(initialValue = false, context) {
        value = withContext(Dispatchers.IO) {
            loadDatabases(context)
            DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) }
        }
    }

    val onBackClick = remember { {
        if (backstack.size > 1) {
            val poppedScreen = backstack.lastOrNull()
            mainViewModel.popBackstack()

            if (poppedScreen == SETTINGS_DESTINATION && needsRefresh) {
                itemsViewModel.refreshData(context)
                needsRefresh = false
            }
        }
    } }

    val isBackHandlerEnabled = backstack.size > 1
    BackHandler(enabled = isBackHandlerEnabled) { onBackClick() }

    val shortcutHandler = remember(context, resources, mainViewModel, itemsViewModel, searchViewModel, onBackClick) {
        { event: KeyEvent ->
            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                when (event.key) {
                    Key.F -> { mainViewModel.pushBackstack(SEARCH_DESTINATION); true }
                    Key.S -> { mainViewModel.pushBackstack(SHARE_DESTINATION); true }
                    Key.Comma -> { mainViewModel.pushBackstack(SETTINGS_DESTINATION); true }
                    Key.I -> { mainViewModel.pushBackstack(DEVICE_INFO_DESTINATION); true }
                    Key.G -> { mainViewModel.pushBackstack(ABOUT_DESTINATION); true }
                    Key.C -> {
                        val textToCopy = (backstack.lastOrNull() as? SimpleInfo)?.displayName
                        if (textToCopy != null) context.copyToClipboard(resources.getString(R.string.app_name), textToCopy)
                        true
                    }
                    Key.V -> {
                        context.handlePaste { query ->
                            mainViewModel.pushBackstack(SEARCH_DESTINATION)
                            searchViewModel.setSearchQuery(query)
                        }
                        true
                    }
                    Key.One -> { itemsViewModel.selectTab(InfoType.Audio.tabPosition); if (backstack.lastOrNull() != LIST_DESTINATION) onBackClick(); true }
                    Key.Two -> { itemsViewModel.selectTab(InfoType.Video.tabPosition); if (backstack.lastOrNull() != LIST_DESTINATION) onBackClick(); true }
                    Key.Three -> { itemsViewModel.selectTab(InfoType.DRM.tabPosition); if (backstack.lastOrNull() != LIST_DESTINATION) onBackClick(); true }
                    else -> false
                }
            } else false
        }
    }

    Box(modifier = Modifier
        .fillMaxSize()
        // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
        .semantics { testTagsAsResourceId = true }
        .onPreviewKeyEvent(shortcutHandler)) {
        NavDisplay(
            backStack = backstack,
            onBack = onBackClick,
            transitionSpec = {
                slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
            },
            popTransitionSpec = {
                slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
            }
        ) { key ->
            when (key) {
                LIST_DESTINATION -> NavEntry(key) {
                    ListRoute(mainViewModel, itemsViewModel, hasDeviceIssues, lifecycleOwner.lifecycleScope)
                }
                SETTINGS_DESTINATION -> NavEntry(key) {
                    val onSettingChanged = remember { { _: String -> needsRefresh = true } }
                    TvSettingsScreen(onSettingChanged = onSettingChanged)
                }
                SEARCH_DESTINATION -> NavEntry(key) {
                    SearchRoute(mainViewModel, searchViewModel, lifecycleOwner.lifecycleScope)
                }
                ABOUT_DESTINATION -> NavEntry(key) {
                    AboutRoute(onBackClick)
                }
                DEVICE_INFO_DESTINATION -> NavEntry(key) {
                    DeviceInfoRoute(lifecycleOwner.lifecycleScope)
                }
                DEVICE_ISSUES_DESTINATION -> NavEntry(key) {
                    DeviceIssuesRoute()
                }
                SHARE_DESTINATION -> NavEntry(key) {
                    TvShareScreen(onDismiss = onBackClick)
                }
                KEYBOARD_SHORTCUTS_DESTINATION -> NavEntry(key) {
                    TvKeyboardShortcutsScreen(onDismiss = onBackClick)
                }
                else -> NavEntry(key) {
                    (key as? SimpleInfo)?.let {
                        TvDetailsScreenWrapper(item = key)
                    }
                }
            }
        }

        RateDialog(onRateClick = { launchStoreIntent(context) })
    }
}

@Composable
private fun ListRoute(
    mainViewModel: MainViewModel,
    itemsViewModel: ItemsViewModel,
    hasDeviceIssues: Boolean,
    scope: CoroutineScope
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    MainTvScreen(
        viewModel = itemsViewModel,
        hasDeviceIssues = hasDeviceIssues,
        onItemClick = remember { { mainViewModel.pushBackstack(it) } },
        onCopyName = remember { { item -> copyItemName(context, resources, item) } },
        onCopyDetails = remember { { item -> copyItemDetails(context, resources, scope, item) } },
        onShare = remember { { item -> shareItem(context, resources, scope, item) } },
        onSettingsClick = remember { { mainViewModel.pushBackstack(SETTINGS_DESTINATION) } },
        onDeviceInfoClick = remember { { mainViewModel.pushBackstack(DEVICE_INFO_DESTINATION) } },
        onDeviceIssuesClick = remember { { mainViewModel.pushBackstack(DEVICE_ISSUES_DESTINATION) } },
        onAboutClick = remember { { mainViewModel.pushBackstack(ABOUT_DESTINATION) } },
        onSearchClick = remember { { mainViewModel.pushBackstack(SEARCH_DESTINATION) } },
        onKeyboardShortcutsClick = remember { { mainViewModel.pushBackstack(KEYBOARD_SHORTCUTS_DESTINATION) } },
        onShareClick = remember { { mainViewModel.pushBackstack(SHARE_DESTINATION) } }
    )
}

@Composable
private fun SearchRoute(
    mainViewModel: MainViewModel,
    searchViewModel: SearchViewModel,
    scope: CoroutineScope
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val queries = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!queries.isNullOrEmpty()) {
                searchViewModel.setSearchQuery(queries[0])
            }
        }
    }

    TvSearchScreen(
        viewModel = searchViewModel,
        onItemClick = remember { { mainViewModel.pushBackstack(it) } },
        onCopyName = remember { { item: SimpleInfo -> copyItemName(context, resources, item) } },
        onCopyDetails = remember { { item: SimpleInfo -> copyItemDetails(context, resources, scope, item) } },
        onShare = remember { { item: SimpleInfo -> shareItem(context, resources, scope, item) } },
        onVoiceSearchClick = remember {
            {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, resources.getString(R.string.search_hint))
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                try {
                    voiceSearchLauncher.launch(intent)
                } catch (_: Exception) {
                    ToastCompat.makeText(context, R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
                }
            }
        }
    )
}

@Composable
private fun AboutRoute(onBackClick: () -> Unit) {
    val context = LocalContext.current
    var currentSubScreen by rememberSaveable { mutableStateOf(AboutSubScreen.Main) }
    var previousSubScreen by rememberSaveable { mutableStateOf(AboutSubScreen.Main) }
    var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

    BackHandler(enabled = fallbackUrl != null || currentSubScreen != AboutSubScreen.Main) {
        if (fallbackUrl != null) {
            fallbackUrl = null
        } else {
            previousSubScreen = currentSubScreen
            currentSubScreen = AboutSubScreen.Main
        }
    }

    if (fallbackUrl != null) {
        TvFallbackWebBrowser(url = fallbackUrl!!, onDismissRequest = { fallbackUrl = null })
    } else {
        when (currentSubScreen) {
            AboutSubScreen.Main -> TvAboutScreen(
                returnedFrom = previousSubScreen,
                onChangelogClick = { currentSubScreen = AboutSubScreen.Changelog },
                onLicensesClick = { currentSubScreen = AboutSubScreen.Licenses },
                onFeedbackClick = { context.sendFeedbackEmail() },
                onRateClick = { launchStoreIntent(context) },
                onBugReportClick = { context.openUrlWithFallback("https://codeberg.org/Parseus/codecinfo/issues".toUri()) { fallbackUrl = it } },
                onCodebergClick = { context.openUrlWithFallback("https://codeberg.org/Parseus/codecinfo".toUri()) { fallbackUrl = it } },
                onBackClick = onBackClick
            )
            AboutSubScreen.Licenses -> TvLicensesScreen { library ->
                context.openUrlWithFallback(library.url.toUri()) { fallbackUrl = it }
            }
            AboutSubScreen.Changelog -> TvChangelogScreen()
        }
    }
}

@Composable
private fun DeviceInfoRoute(scope: CoroutineScope) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val properties by produceState<ObjectList<DetailsProperty>>(
        initialValue = emptyObjectList(),
        context
    ) {
        value = withContext(Dispatchers.IO) { getDeviceInfoCapabilities(context) }
    }

    TvDeviceInfoScreen(
        properties = properties,
        onCopyValue = { context.copyToClipboard(resources.getString(R.string.app_name), it.value) },
        onCopyFull = { context.copyToClipboard(resources.getString(R.string.app_name), it.toString()) },
        onShareClick = {
            scope.launch {
                val text = withContext(Dispatchers.IO) { getDeviceInfoString(context) }
                context.sharePlainText(text, resources.getString(R.string.device_info), resources.getString(R.string.action_share))
            }
        }
    )
}

@Composable
private fun DeviceIssuesRoute() {
    val context = LocalContext.current
    var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }
    val deviceIssuesList by produceState<ObjectList<KnownProblem>>(
        initialValue = emptyObjectList(),
        context
    ) {
        value = withContext(Dispatchers.IO) {
            loadDatabases(context)
            DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
        }
    }

    BackHandler(enabled = fallbackUrl != null) { fallbackUrl = null }

    if (fallbackUrl != null) {
        TvFallbackWebBrowser(url = fallbackUrl!!, onDismissRequest = { fallbackUrl = null })
    } else {
        TvDeviceIssuesScreen(
            deviceIssuesList = deviceIssuesList,
            onOpenUrl = { url -> context.openUrlWithFallback(url) { fallbackUrl = it } }
        )
    }
}

@Composable
private fun TvDetailsScreenWrapper(item: SimpleInfo) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current

    val viewModel: DetailsViewModel = viewModel()
    val key = remember(item) { DetailsKey.from(item) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cachedDetails = remember(key) { DetailsViewModel.getCachedDetails(context, key) }

    val isMatchingState = uiState.key == key
    val propertyList = if (isMatchingState) uiState.propertyList else cachedDetails?.first ?: emptyObjectList()
    val knownProblems = if (isMatchingState) uiState.knownProblems else cachedDetails?.second ?: emptyObjectList()
    val isLoading = if (isMatchingState) uiState.isLoading else cachedDetails == null

    LaunchedEffect(key) { viewModel.loadDetails(context, key) }

    val hasKnownProblems = (item as? CodecSimpleInfo)?.hasKnownProblem == true

    DetailsScreen(
        itemName = item.displayName,
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading,
        hasKnownProblems = hasKnownProblems,
        onCopyValue = { property -> context.copyToClipboard(resources.getString(R.string.app_name), property.value) },
        onCopyFull = { property -> context.copyToClipboard(resources.getString(R.string.app_name), property.toString()) },
        onShare = {
            lifecycleOwner.lifecycleScope.launch {
                val text = withContext(Dispatchers.IO) {
                    getSelectedItemInfoString(context, item, propertyList)
                }
                context.sharePlainText(text, getSelectedItemTitle(context, item), resources.getString(R.string.action_share))
            }
        }
    )
}

private fun Context.sendFeedbackEmail() {
    if (!tryStartFeedbackEmail()) {
        copyToClipboard("email", getString(R.string.feedback_email), false)
        ToastCompat.makeText(this, R.string.no_email_apps_clipboard, Toast.LENGTH_LONG).show()
    }
}

private fun copyItemName(context: Context, resources: Resources, item: SimpleInfo) {
    context.copyToClipboard(resources.getString(R.string.app_name), item.displayName)
}

private fun copyItemDetails(context: Context, resources: Resources, scope: CoroutineScope, item: SimpleInfo) {
    scope.launch {
        val text = withContext(Dispatchers.IO) { getSelectedItemInfoString(context, item) }
        context.copyToClipboard(resources.getString(R.string.app_name), text)
    }
}

private fun shareItem(context: Context, resources: Resources, scope: CoroutineScope, item: SimpleInfo) {
    scope.launch {
        val text = withContext(Dispatchers.IO) { getSelectedItemInfoString(context, item) }
        context.sharePlainText(text, getSelectedItemTitle(context, item), resources.getString(R.string.action_share))
    }
}

private fun Context.handlePaste(onPaste: (String) -> Unit) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val textToPaste = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
    if (textToPaste != null) {
        val cleanedText = textToPaste.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), "").trim()
        if (cleanedText.isNotEmpty()) onPaste(cleanedText)
    }
}