package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.externalLinks.TvFallbackWebBrowser
import com.parseus.codecinfo.ui.settings.TvSettingsScreen
import com.parseus.codecinfo.utils.*
import com.parseus.codecinfo.viewmodels.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PRIVACY_POLICY_PAGE =
    "https://codeberg.org/Parseus/codecinfo/src/branch/master/PrivacyPolicy.md"

private val SETTINGS_FLOW_DESTINATIONS =
    setOf(AppNavKey.Settings, AppNavKey.KeyboardShortcuts, AppNavKey.About)

// Activity-scoped ViewModels are forwarded into Navigation 3 entries because each entry has its own
// ViewModelStore.
@SuppressLint("ComposeViewModelForwarding")
@Composable
fun TvCodecInfoApp(
    modifier: Modifier = Modifier,
    mainViewModel: MainViewModel = viewModel(),
    itemsViewModel: ItemsViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    externalLinksViewModel: ExternalLinksViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()

    val backstack = mainViewModel.backstack

    TrackScreenState(backstack.last().toString())

    var needsRefresh by rememberSaveable { mutableStateOf(false) }

    val hasDeviceIssues by
        produceState(initialValue = false, context) {
            value =
                withContext(Dispatchers.IO) {
                    loadDatabases(context)
                    DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) }
                }
        }

    val onBackClick: () -> Unit = { mainViewModel.popBackstack() }

    val currentDestination = backstack.lastOrNull()
    LaunchedEffect(currentDestination, needsRefresh) {
        if (needsRefresh && currentDestination !in SETTINGS_FLOW_DESTINATIONS) {
            itemsViewModel.refreshData(context)
            searchViewModel.refreshIfInitialized(context)
            needsRefresh = false
        }
    }

    val previewShortcutHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
            when (event.key) {
                Key.F -> {
                    mainViewModel.pushSingleInstance(AppNavKey.Search)
                    true
                }
                Key.S -> {
                    mainViewModel.pushSingleInstance(AppNavKey.Share(scope = null))
                    true
                }
                Key.Comma -> {
                    mainViewModel.pushSingleInstance(AppNavKey.Settings)
                    true
                }
                Key.I -> {
                    mainViewModel.pushSingleInstance(AppNavKey.DeviceInfo)
                    true
                }
                Key.G -> {
                    mainViewModel.pushSingleInstance(AppNavKey.About)
                    true
                }
                Key.One -> {
                    itemsViewModel.selectTab(InfoType.Audio.tabPosition)
                    mainViewModel.popToRoot()
                    true
                }
                Key.Two -> {
                    itemsViewModel.selectTab(InfoType.Video.tabPosition)
                    mainViewModel.popToRoot()
                    true
                }
                Key.Three -> {
                    itemsViewModel.selectTab(InfoType.DRM.tabPosition)
                    mainViewModel.popToRoot()
                    true
                }
                else -> false
            }
        } else false
    }

    val keyEventHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
            when (event.key) {
                Key.C -> {
                    val textToCopy =
                        (backstack.lastOrNull() as? AppNavKey.Details)?.item?.displayName
                    if (textToCopy != null) {
                        context.copyToClipboard(resources.getString(R.string.app_name), textToCopy)
                        true
                    } else {
                        false
                    }
                }
                Key.V -> {
                    context.handlePaste { query ->
                        mainViewModel.pushSingleInstance(AppNavKey.Search)
                        searchViewModel.setSearchQuery(query)
                    }
                }
                else -> false
            }
        } else false
    }

    val saveableStateDecorator = rememberSaveableStateHolderNavEntryDecorator<AppNavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<AppNavKey>()
    val entryDecorators =
        remember(saveableStateDecorator, viewModelStoreDecorator) {
            listOf(saveableStateDecorator, viewModelStoreDecorator)
        }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RectangleShape,
        colors =
            SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ),
    ) {
        Box(
            modifier =
                Modifier.fillMaxSize()
                    // Exposes test tags as view IDs to UiAutomator for Baseline Profile generation.
                    .semantics { testTagsAsResourceId = true }
                    .onPreviewKeyEvent(previewShortcutHandler)
                    .onKeyEvent(keyEventHandler)
        ) {
            NavDisplay(
                backStack = backstack,
                entryDecorators = entryDecorators,
                onBack = onBackClick,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 210, delayMillis = 90)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(durationMillis = 210, delayMillis = 90),
                        )) togetherWith fadeOut(animationSpec = tween(durationMillis = 90))
                },
                popTransitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 210, delayMillis = 90)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(durationMillis = 210, delayMillis = 90),
                        )) togetherWith fadeOut(animationSpec = tween(durationMillis = 90))
                },
                entryProvider =
                    entryProvider {
                        entry<AppNavKey.List> {
                            ListRoute(
                                mainViewModel,
                                itemsViewModel,
                                searchViewModel,
                                hasDeviceIssues,
                                coroutineScope,
                            )
                        }
                        entry<AppNavKey.Settings> {
                            TvSettingsScreen(
                                onSettingChanged = { needsRefresh = true },
                                onKeyboardShortcutsClick = {
                                    mainViewModel.pushBackstack(AppNavKey.KeyboardShortcuts)
                                },
                                onAboutClick = { mainViewModel.pushBackstack(AppNavKey.About) },
                            )
                        }
                        entry<AppNavKey.Search> {
                            SearchRoute(mainViewModel, searchViewModel, coroutineScope)
                        }
                        entry<AppNavKey.About> {
                            AboutRoute(
                                onBackClick = onBackClick,
                                onFallbackUrlChanged = externalLinksViewModel::setUrlOpened,
                            )
                        }
                        entry<AppNavKey.DeviceInfo> {
                            DeviceInfoRoute(
                                onShareClick = {
                                    mainViewModel.pushBackstack(
                                        AppNavKey.Share(ExportScope.DeviceInfo)
                                    )
                                }
                            )
                        }
                        entry<AppNavKey.DeviceIssues> {
                            DeviceIssuesRoute(
                                onFallbackUrlChanged = externalLinksViewModel::setUrlOpened
                            )
                        }
                        entry<AppNavKey.Share> { key ->
                            TvShareScreen(initialScope = key.scope, onDismiss = onBackClick)
                        }
                        entry<AppNavKey.KeyboardShortcuts> {
                            TvKeyboardShortcutsScreen(onDismiss = onBackClick)
                        }
                        entry<AppNavKey.Details> { key ->
                            TvDetailsScreenWrapper(
                                item = key.item,
                                onShareClick = {
                                    mainViewModel.pushBackstack(
                                        AppNavKey.Share(ExportScope.fromItem(key.item))
                                    )
                                },
                                onFallbackUrlChanged = externalLinksViewModel::setUrlOpened,
                            )
                        }
                    },
            )

            RateDialog(onRateClick = { context.openStoreOrToast() })
        }
    }
}

@SuppressLint("ComposeViewModelForwarding")
@Composable
private fun ListRoute(
    mainViewModel: MainViewModel,
    itemsViewModel: ItemsViewModel,
    searchViewModel: SearchViewModel,
    hasDeviceIssues: Boolean,
    scope: CoroutineScope,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    MainTvScreen(
        viewModel = itemsViewModel,
        hasDeviceIssues = hasDeviceIssues,
        onItemClick = { mainViewModel.pushBackstack(AppNavKey.Details(it)) },
        onCopyName = { item -> copyItemName(context, resources, item) },
        onCopyDetails = { item -> copyItemDetails(context, resources, scope, item) },
        onShare = { item ->
            mainViewModel.pushBackstack(AppNavKey.Share(ExportScope.fromItem(item)))
        },
        onSettingsClick = { mainViewModel.pushBackstack(AppNavKey.Settings) },
        onDeviceInfoClick = { mainViewModel.pushBackstack(AppNavKey.DeviceInfo) },
        onDeviceIssuesClick = { mainViewModel.pushBackstack(AppNavKey.DeviceIssues) },
        onSearchClick = { mainViewModel.pushBackstack(AppNavKey.Search) },
        onShareClick = { mainViewModel.pushBackstack(AppNavKey.Share(scope = null)) },
        onFilterChanged = {
            itemsViewModel.refreshCodecs(context)
            searchViewModel.refreshIfInitialized(context)
        },
    )
}

@SuppressLint("ComposeViewModelForwarding")
@Composable
private fun SearchRoute(
    mainViewModel: MainViewModel,
    searchViewModel: SearchViewModel,
    scope: CoroutineScope,
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    val voiceSearchLauncher =
        rememberLauncherForActivityResult(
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
        onItemClick = { mainViewModel.pushBackstack(AppNavKey.Details(it)) },
        onCopyName = { item -> copyItemName(context, resources, item) },
        onCopyDetails = { item -> copyItemDetails(context, resources, scope, item) },
        onShare = { item ->
            mainViewModel.pushBackstack(AppNavKey.Share(ExportScope.fromItem(item)))
        },
        onVoiceSearchClick = {
            val intent =
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_PROMPT,
                        resources.getString(R.string.search_hint),
                    )
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    context.getPerAppLanguageTag()?.let {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, it)
                    }
                }
            try {
                voiceSearchLauncher.launch(intent)
            } catch (_: Exception) {
                ToastCompat.makeText(context, R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
            }
        },
    )
}

@Composable
private fun AboutRoute(
    onBackClick: () -> Unit,
    onFallbackUrlChanged: (Uri?) -> Unit,
) {
    val context = LocalContext.current
    var currentSubScreen by rememberSaveable { mutableStateOf(AboutSubScreen.Main) }
    var previousSubScreen by rememberSaveable { mutableStateOf(AboutSubScreen.Main) }
    var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

    LaunchedEffect(fallbackUrl) { onFallbackUrlChanged(fallbackUrl) }
    DisposableEffect(Unit) { onDispose { onFallbackUrlChanged(null) } }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = fallbackUrl == null && currentSubScreen != AboutSubScreen.Main,
        onBackCompleted = {
            previousSubScreen = currentSubScreen
            currentSubScreen = AboutSubScreen.Main
        },
    )

    val currentFallbackUrl = fallbackUrl
    if (currentFallbackUrl != null) {
        TvFallbackWebBrowser(
            url = currentFallbackUrl,
            onDismissRequest = { fallbackUrl = null },
        )
    } else {
        when (currentSubScreen) {
            AboutSubScreen.Main ->
                TvAboutScreen(
                    returnedFrom = previousSubScreen,
                    onChangelogClick = { currentSubScreen = AboutSubScreen.Changelog },
                    onLicensesClick = { currentSubScreen = AboutSubScreen.Licenses },
                    onFeedbackClick = { context.sendFeedbackEmail() },
                    onRateClick = { context.openStoreOrToast() },
                    onBugReportClick = {
                        context.openUrlWithFallback(
                            "https://codeberg.org/Parseus/codecinfo/issues".toUri()
                        ) {
                            fallbackUrl = it
                        }
                    },
                    onCodebergClick = {
                        context.openUrlWithFallback(
                            "https://codeberg.org/Parseus/codecinfo".toUri()
                        ) {
                            fallbackUrl = it
                        }
                    },
                    onPrivacyPolicyClick = {
                        context.openUrlWithFallback(PRIVACY_POLICY_PAGE.toUri()) {
                            fallbackUrl = it
                        }
                    },
                    onBackClick = onBackClick,
                )
            AboutSubScreen.Licenses ->
                TvLicensesScreen { library ->
                    context.openUrlWithFallback(library.url.toUri()) { fallbackUrl = it }
                }
            AboutSubScreen.Changelog -> TvChangelogScreen()
        }
    }
}

@Composable
private fun DeviceInfoRoute(onShareClick: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val properties by
        produceState<ObjectList<DetailsProperty>>(
            initialValue = emptyObjectList(),
            context,
        ) {
            value = withContext(Dispatchers.IO) { getDeviceInfoCapabilities(context) }
        }

    TvDeviceInfoScreen(
        properties = properties,
        onCopyValue = { context.copyToClipboard(resources.getString(R.string.app_name), it.value) },
        onCopyFull = {
            context.copyToClipboard(resources.getString(R.string.app_name), it.toString())
        },
        onShareClick = onShareClick,
    )
}

@Composable
private fun DeviceIssuesRoute(onFallbackUrlChanged: (Uri?) -> Unit) {
    val context = LocalContext.current
    var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

    LaunchedEffect(fallbackUrl) { onFallbackUrlChanged(fallbackUrl) }
    DisposableEffect(Unit) { onDispose { onFallbackUrlChanged(null) } }
    val deviceIssuesList by
        produceState<ObjectList<KnownProblem>>(
            initialValue = emptyObjectList(),
            context,
        ) {
            value =
                withContext(Dispatchers.IO) {
                    loadDatabases(context)
                    DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
                }
        }

    val currentFallbackUrl = fallbackUrl
    if (currentFallbackUrl != null) {
        TvFallbackWebBrowser(
            url = currentFallbackUrl,
            onDismissRequest = { fallbackUrl = null },
        )
    } else {
        TvDeviceIssuesScreen(
            deviceIssuesList = deviceIssuesList,
            onOpenUrl = { url -> context.openUrlWithFallback(url) { fallbackUrl = it } },
        )
    }
}

@Composable
private fun TvDetailsScreenWrapper(
    item: SimpleInfo,
    onShareClick: () -> Unit,
    onFallbackUrlChanged: (Uri?) -> Unit,
    viewModel: DetailsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

    LaunchedEffect(fallbackUrl) { onFallbackUrlChanged(fallbackUrl) }
    DisposableEffect(Unit) { onDispose { onFallbackUrlChanged(null) } }

    val key = remember(item) { DetailsKey.from(item) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cachedDetails = remember(key) { DetailsViewModel.getCachedDetails(context, key) }

    val isMatchingState = uiState.key == key
    val propertyList =
        if (isMatchingState) uiState.propertyList else cachedDetails?.first ?: emptyObjectList()
    val knownProblems =
        if (isMatchingState) uiState.knownProblems else cachedDetails?.second ?: emptyObjectList()
    val isLoading = if (isMatchingState) uiState.isLoading else cachedDetails == null

    LaunchedEffect(key) { viewModel.loadDetails(context, key) }

    val hasKnownProblems = (item as? CodecSimpleInfo)?.hasKnownProblem == true

    val currentFallbackUrl = fallbackUrl
    if (currentFallbackUrl != null) {
        TvFallbackWebBrowser(
            url = currentFallbackUrl,
            onDismissRequest = { fallbackUrl = null },
        )
    } else {
        DetailsScreen(
            itemName = item.displayName,
            propertyList = propertyList,
            knownProblems = knownProblems,
            isLoading = isLoading,
            hasKnownProblems = hasKnownProblems,
            onCopyValue = { property ->
                context.copyToClipboard(resources.getString(R.string.app_name), property.value)
            },
            onCopyFull = { property ->
                context.copyToClipboard(resources.getString(R.string.app_name), property.toString())
            },
            onShare = onShareClick,
            onOpenUrl = { url -> context.openUrlWithFallback(url) { fallbackUrl = it } },
        )
    }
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

private fun copyItemDetails(
    context: Context,
    resources: Resources,
    scope: CoroutineScope,
    item: SimpleInfo,
) {
    scope.launch {
        val text = withContext(Dispatchers.IO) { getSelectedItemInfoString(context, item) }
        context.copyToClipboard(resources.getString(R.string.app_name), text)
    }
}

private val NON_PRINTABLE_REGEX = Regex("""[^\p{L}\p{N}\p{P}\p{Z}]""")

private fun Context.handlePaste(onPaste: (String) -> Unit): Boolean {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val primaryClip = clipboard.primaryClip ?: return false
    if (primaryClip.itemCount == 0) return false
    val textToPaste = primaryClip.getItemAt(0)?.text?.toString() ?: return false
    val cleanedText = textToPaste.replace(NON_PRINTABLE_REGEX, "").trim()
    if (cleanedText.isEmpty()) return false
    onPaste(cleanedText)
    return true
}
