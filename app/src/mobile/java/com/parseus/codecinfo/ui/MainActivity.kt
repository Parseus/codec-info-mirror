package com.parseus.codecinfo.ui

import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.OutcomeReceiver
import android.service.chooser.ChooserAction
import android.speech.RecognizerIntent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import androidx.window.layout.WindowEngagementInfo
import androidx.window.layout.WindowInfoTracker
import com.parseus.codecinfo.BuildConfig
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.ReceivedWearExport
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.externalLinks.FallbackWebBrowserDialog
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.widgets.ensureWidgetPreviewsPublished
import com.parseus.codecinfo.ui.widgets.startMobileWidgetSettingsObserver
import com.parseus.codecinfo.utils.*
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.InAppUpdateViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Must match the path exposed in res/xml/file_paths.xml.
private const val SHARE_DIR = "share"

class MainActivity : BaseCodecInfoActivity() {

    private val windowId = UUID.randomUUID().toString()
    private val appRatingViewModel: AppRatingViewModel by viewModels { AppRatingViewModel.Factory }
    private val inAppUpdateViewModel: InAppUpdateViewModel by viewModels()
    private val mainViewModel: MainViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
    private val itemsViewModel: ItemsViewModel by viewModels()
    private val externalLinksViewModel: ExternalLinksViewModel by viewModels()
    private lateinit var externalLinksHelper: ExternalLinksHelper

    private var notificationPermissionTick by mutableIntStateOf(0)
    private var isInMultiWindow by mutableStateOf(false)
    private var isPrecisePointer by mutableStateOf(false)

    private val useImmersiveMode: Boolean
        get() = settingsRepository.getSettingsSync().immersiveMode

    private val voiceSearchContract =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val queries = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                if (!queries.isNullOrEmpty()) {
                    val query = queries[0]
                    searchViewModel.setSearchQuery(query)
                }
            }
        }

    private val createDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val pendingWearPath = mainViewModel.pendingSafWearFilePath
            val pendingRequest = mainViewModel.pendingSafRequest
            mainViewModel.pendingSafWearFilePath = null
            mainViewModel.pendingSafRequest = null

            val uri = if (result.resultCode == RESULT_OK) result.data?.data else null
            if (uri == null) return@registerForActivityResult

            lifecycleScope.launch {
                val saved =
                    when {
                        pendingWearPath != null -> {
                            copyFileToUri(this@MainActivity, File(pendingWearPath), uri).also { ok
                                ->
                                if (ok) {
                                    WearExportStore.clearPendingExport(
                                        this@MainActivity,
                                        pendingWearPath,
                                    )
                                    if (WearExportStore.pendingExport.value == null) {
                                        cancelWearExportNotification(this@MainActivity)
                                    }
                                }
                            }
                        }
                        pendingRequest != null -> {
                            val payload =
                                buildExportPayload(
                                    this@MainActivity,
                                    pendingRequest.scope,
                                    pendingRequest.format,
                                )
                            writeContentToUri(this@MainActivity, uri, payload.content)
                        }
                        else -> return@launch
                    }
                mainViewModel.snackbarHostState.showSnackbar(
                    getString(
                        if (saved) R.string.export_saved_success else R.string.export_saved_error
                    )
                )
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationPermissionTick++
            handleWearNotificationPermissionResult(this, granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) =
        trace("MainActivity.onCreate") {
            val splashScreen = installSplashScreen()

            WindowCompat.enableEdgeToEdge(window)

            super.onCreate(savedInstanceState)

            if (savedInstanceState == null && isRedundantLauncherStart()) {
                finish()
                return@trace
            }

            createInAppUpdateResultLauncher(this, mainViewModel.snackbarHostState)
            observeWindowState()

            splashScreen.setKeepOnScreenCondition { !mainViewModel.isSettingsLoaded }

            startMobileWidgetSettingsObserver(applicationContext)
            lifecycleScope.launch(Dispatchers.IO) {
                ensureWidgetPreviewsPublished(applicationContext)
            }

            externalLinksHelper = ExternalLinksHelper(this, lifecycle)

            setContent {
                val darkTheme = shouldUseDarkTheme()
                CodecInfoTheme(darkTheme = darkTheme, isPrecisePointer = isPrecisePointer) {
                    val colorPrimary = MaterialTheme.colorScheme.primary.toArgb()
                    val colorToolbar = MaterialTheme.colorScheme.surfaceContainer.toArgb()

                    val currentColorPrimary by rememberUpdatedState(colorPrimary)
                    val currentColorToolbar by rememberUpdatedState(colorToolbar)
                    val currentDarkTheme by rememberUpdatedState(darkTheme)

                    LaunchedEffect(Unit) {
                        launch {
                            mainViewModel.exportEvents.collect { request ->
                                launchExport(request, currentColorPrimary)
                            }
                        }
                        launch {
                            externalLinksViewModel.launchExternalLink.collect { uri ->
                                externalLinksHelper.launchInBrowser(
                                    this@MainActivity,
                                    uri,
                                    mainViewModel.snackbarHostState,
                                    currentColorToolbar,
                                    currentDarkTheme,
                                ) { fallbackUri ->
                                    externalLinksViewModel.setUrlOpened(fallbackUri)
                                }
                            }
                        }
                        launch {
                            externalLinksViewModel.prefetchExternalLink.collect { uri ->
                                externalLinksHelper.prefetchUrl(uri)
                            }
                        }
                    }

                    val openedUrl by externalLinksViewModel.urlOpened.collectAsStateWithLifecycle()
                    openedUrl?.let {
                        FallbackWebBrowserDialog(it) {
                            externalLinksViewModel.setUrlOpened(null)
                        }
                    }

                    WearExportDialogHost(
                        windowId = windowId,
                        notificationPermissionTick = notificationPermissionTick,
                        isSafCreateDocumentAvailable = ::isSafCreateDocumentAvailable,
                        shouldOfferNotificationPermission = ::shouldOfferWearNotificationPermission,
                        onShare = ::shareWearExport,
                        onSaveToFile = { export ->
                            mainViewModel.pendingSafRequest = null
                            mainViewModel.pendingSafWearFilePath = export.filePath
                            launchSafPicker(export.fileName, export.mimeType)
                        },
                        onEnableNotifications = {
                            requestWearNotificationPermission(
                                this@MainActivity,
                                notificationPermissionLauncher,
                            )
                        },
                        onDismiss = { export ->
                            lifecycleScope.launch {
                                WearExportStore.clearPendingExport(
                                    applicationContext,
                                    export.filePath,
                                )
                                if (WearExportStore.pendingExport.value == null) {
                                    cancelWearExportNotification(applicationContext)
                                }
                            }
                        },
                    )

                    CodecInfoApp(
                        onSettingsClick = { mainViewModel.pushBackstack(AppNavKey.Settings) },
                        onVoiceSearchClick = { launchVoiceSearch() },
                        onExportRequest = { request -> launchExport(request, colorPrimary) },
                        onDetailItemChanged = { item ->
                            mainViewModel.updateCurrentDetailItem(item)
                            if (item is CodecSimpleInfo) {
                                lifecycleScope.launch {
                                    addRecentCodecShortcut(applicationContext, item)
                                }
                            }
                        },
                        onCopyCurrentItem = {
                            mainViewModel.currentDetailItem?.let { item ->
                                val name = item.displayName
                                lifecycleScope.launch {
                                    copyToClipboard(
                                        getString(R.string.app_name),
                                        name,
                                        mainViewModel.snackbarHostState,
                                    )
                                }
                            }
                        },
                        onPasteIntoSearch = {
                            val clipboard = getSystemService(ClipboardManager::class.java)
                            val clip = clipboard?.primaryClip
                            val rawText =
                                if (clip != null && clip.itemCount > 0) {
                                    try {
                                        clip.getItemAt(0)?.coerceToText(this)
                                    } catch (_: RuntimeException) {
                                        null
                                    }
                                } else {
                                    null
                                }
                            val sanitized = sanitizeSearchQuery(rawText)
                            if (sanitized != null) {
                                searchViewModel.setSearchQuery(sanitized)
                                true
                            } else {
                                false
                            }
                        },
                        onToggleFullscreen = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                toggleFullscreen()
                            }
                        },
                        showFullscreenAction = shouldShowFullscreenAction(),
                        isFullscreenMode = isRequestedFullscreenActive(),
                    )

                    RateBottomSheet(onRateClick = { launchStoreIntent(this) })
                }
            }

            itemsViewModel.loadData(this)

            // A restored activity gets its original intent again, which has already been handled.
            if (savedInstanceState == null) {
                handleIntent(intent)
            }

            @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
            if (!BuildConfig.DEBUG && !mainViewModel.hasPerformedUpdateAndRatingChecks) {
                initializeAppRating(this, appRatingViewModel)
                checkForUpdate(
                    this,
                    inAppUpdateViewModel,
                    mainViewModel.snackbarHostState,
                    lifecycleScope,
                )
                mainViewModel.setPerformedUpdateAndRatingChecks()
            }
        }

    /**
     * If a task was started by something else than the launcher icon (e.g. a shortcut), tapping the
     * icon puts another instance on top of the existing one instead of only showing the task.
     * singleTop would prevent that, but it also blocks opening new windows from the focused one.
     */
    private fun isRedundantLauncherStart(): Boolean =
        !isTaskRoot &&
            intent.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_LAUNCHER) &&
            intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        data.add(
            createKeyboardShortcutGroup(
                includeEscape = true,
                extraShortcuts = MOBILE_KEYBOARD_SHORTCUTS,
            )
        )
    }

    private fun launchVoiceSearch() {
        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                getPerAppLanguageTag()?.let { putExtra(RecognizerIntent.EXTRA_LANGUAGE, it) }
            }
        try {
            voiceSearchContract.launch(intent)
        } catch (_: ActivityNotFoundException) {
            lifecycleScope.launch {
                mainViewModel.snackbarHostState.showSnackbar(getString(R.string.no_apps_for_action))
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val actionFormat =
            ExportFormat.fromPrefValue(
                intent.getStringExtra(EXTRA_EXPORT_FORMAT)
                    ?: settingsRepository.getSettingsSync().exportFormat
            )
        when (intent.action) {
            Intent.ACTION_SEARCH -> {
                sanitizeSearchQuery(intent.getStringExtra(SearchManager.QUERY))?.also { query ->
                    // The search bar isn't visible on every screen, so start from the list.
                    mainViewModel.popToRoot()
                    searchViewModel.setSearchQuery(query)
                    searchViewModel.addToHistory(this, query)
                    searchViewModel.requestExpand()
                }
                intent.action = null
            }
            Intent.ACTION_APPLICATION_PREFERENCES -> {
                mainViewModel.pushBackstack(AppNavKey.Settings)
                intent.action = null
            }
            ACTION_OPEN_SEARCH -> {
                mainViewModel.popToRoot()
                searchViewModel.requestExpand()
                intent.action = null
            }
            ACTION_OPEN_DEVICE_INFO -> {
                mainViewModel.popToRoot()
                mainViewModel.pushBackstack(AppNavKey.DeviceInfo)
                intent.action = null
            }
            ACTION_OPEN_DEVICE_ISSUES -> {
                mainViewModel.popToRoot()
                mainViewModel.pushBackstack(AppNavKey.DeviceIssues)
                intent.action = null
            }
            ACTION_OPEN_TAB -> {
                val position = intent.getIntExtra(EXTRA_TAB_POSITION, -1)
                if (position in 0 until InfoType.INFO_TYPE_COUNT) {
                    mainViewModel.popToRoot()
                    itemsViewModel.selectTab(position)
                }
                intent.action = null
            }
            ACTION_OPEN_CODEC -> {
                openCodecFromShortcut(intent)
                intent.action = null
            }
            ACTION_OPEN_DRM -> {
                openDrmFromIntent(intent)
                intent.action = null
            }
            ACTION_SHARE_LIST,
            ACTION_SHARE_ALL,
            ACTION_SHARE_DETAILS -> {
                // The scope comes with the intent, since it might be delivered to another window.
                val scope =
                    try {
                        IntentCompat.getParcelableExtra(
                            intent,
                            EXTRA_EXPORT_SCOPE,
                            ExportScope::class.java,
                        )
                    } catch (_: RuntimeException) {
                        null
                    }
                scope?.let { shareFromIntent(it, actionFormat) }
                intent.action = null
            }
            ACTION_HANDLE_WEAR_EXPORT -> {
                WearExportStore.markWindowActive(windowId)
                val fileName = intent.getStringExtra(EXTRA_WEAR_EXPORT_FILE)
                lifecycleScope.launch {
                    WearExportStore.loadPendingFromDisk(applicationContext, fileName)
                }
                cancelWearExportNotification(this)
                intent.action = null
            }
        }
    }

    private fun shareFromIntent(scope: ExportScope, format: ExportFormat) {
        mainViewModel.viewModelScope.launch {
            val validScope = resolveSharedScope(scope) ?: return@launch
            mainViewModel.requestExport(ExportRequest(validScope, format, ExportAction.Share))
        }
    }

    /** The activity is exported, so make sure that the requested item actually exists. */
    private suspend fun resolveSharedScope(scope: ExportScope): ExportScope? =
        when (scope) {
            is ExportScope.CodecDetails ->
                itemsViewModel
                    .findCodec(
                        scope.codecId,
                        scope.codecName,
                        scope.codecId.startsWith("audio/", ignoreCase = true),
                    )
                    ?.let { ExportScope.fromItem(it) }
            is ExportScope.DrmDetails ->
                itemsViewModel.findDrm(scope.drmUuid)?.let { ExportScope.fromItem(it) }
            // The app never sends it in an intent.
            is ExportScope.Selection -> null
            is ExportScope.CurrentList,
            ExportScope.CodecAndDrmList,
            ExportScope.AllInfo,
            ExportScope.DeviceInfo -> scope
        }

    private fun openCodecFromShortcut(intent: Intent) {
        val shortcut = RecentCodec.fromIntent(intent) ?: return
        val message = getString(R.string.codec_not_available, shortcut.codecName)
        // Has to outlive configuration changes, since the intent is handled only once.
        mainViewModel.viewModelScope.launch {
            val codec =
                itemsViewModel.findCodec(shortcut.codecId, shortcut.codecName, shortcut.isAudio)
            mainViewModel.popToRoot()
            if (codec != null) {
                mainViewModel.pushBackstack(AppNavKey.Details(codec))
            } else {
                mainViewModel.snackbarHostState.showSnackbar(message)
            }
        }
    }

    private fun openDrmFromIntent(intent: Intent) {
        val drmUuid = parseUuidOrNull(intent.getStringExtra(EXTRA_DRM_UUID)) ?: return
        val vendor = DrmVendor.getFromUuid(drmUuid)
        val fallbackName =
            when {
                vendor == null -> drmUuid.toString()
                vendor.properNameResId != -1 -> getString(vendor.properNameResId)
                else -> vendor.name
            }
        val message = getString(R.string.drm_not_available, fallbackName)
        mainViewModel.viewModelScope.launch {
            val drm = itemsViewModel.findDrm(drmUuid)
            mainViewModel.popToRoot()
            if (drm != null) {
                mainViewModel.pushBackstack(AppNavKey.Details(drm))
            } else {
                mainViewModel.snackbarHostState.showSnackbar(message)
            }
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        val screenContext =
            resolveAppNavAssistContext(
                openedUrl = externalLinksViewModel.urlOpened.value,
                backstack = mainViewModel.backstack,
                currentInfoType = mainViewModel.currentInfoType,
                isSearchExpanded = searchViewModel.isSearchExpanded,
                searchViewModel = searchViewModel,
                itemsViewModel = itemsViewModel,
            )
        populateAssistContent(this, outContent, screenContext, MainActivity::class.java)
    }

    override fun onResume() {
        super.onResume()
        WearExportStore.markWindowActive(windowId)
        notificationPermissionTick++
        lifecycleScope.launch { WearExportStore.loadPendingFromDisk(applicationContext) }

        @Suppress("KotlinConstantConditions")
        if (!BuildConfig.DEBUG) {
            handleAppUpdateOnResume(this, mainViewModel.snackbarHostState, lifecycleScope)
        }
    }

    override fun recreate() {
        super.recreate()
        clearSavedLists()
    }

    @Suppress("USELESS_CAST")
    override fun onDestroy() {
        WearExportStore.unregisterWindow(windowId)
        cleanInAppUpdateReferences(this)
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            WearExportStore.markWindowActive(windowId)
            updateImmersiveMode()
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun toggleFullscreen() {
        // Exiting works only if full screen was entered this way, otherwise the system rejects it.
        val shouldEnter = isInMultiWindowMode
        requestFullscreenMode(
            if (shouldEnter) FULLSCREEN_MODE_REQUEST_ENTER else FULLSCREEN_MODE_REQUEST_EXIT,
            // Activity.requestFullscreenMode is a Java API requiring java.lang.Void.
            @Suppress("ForbiddenVoid")
            object : OutcomeReceiver<Void, Throwable> {
                override fun onResult(result: Void?) {
                    lifecycleScope.launch {
                        mainViewModel.updateRequestedFullscreen(shouldEnter)
                    }
                }

                override fun onError(error: Throwable) {
                    if (!shouldEnter) return
                    // Might be called on any thread on API 36.1 and lower.
                    lifecycleScope.launch {
                        mainViewModel.snackbarHostState.showSnackbar(
                            getString(R.string.fullscreen_error)
                        )
                    }
                }
            },
        )
    }

    private fun observeWindowState() {
        isInMultiWindow = isInMultiWindowMode
        addOnMultiWindowModeChangedListener { info ->
            isInMultiWindow = info.isInMultiWindowMode
            if (info.isInMultiWindowMode) {
                mainViewModel.updateRequestedFullscreen(false)
            }
        }

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                WindowInfoTracker.getOrCreate(this@MainActivity)
                    .windowEngagementInfo(this@MainActivity)
                    .collect { engagementInfo ->
                        isPrecisePointer =
                            engagementInfo.hasEngagementMode(
                                WindowEngagementInfo.EngagementMode.PRECISE_POINTER
                            )
                    }
            }
        }

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
                launch(Dispatchers.IO) {
                    applicationContext.isVoiceSearchAvailable()
                }
                settingsRepository.isLoaded.first { it }
                mainViewModel.isSettingsLoaded = true

                settingsRepository.settingsStateFlow
                    .map { it.immersiveMode }
                    .distinctUntilChanged()
                    .collect { updateImmersiveMode(it) }
            }
        }
    }

    private fun shouldShowFullscreenAction(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            (isInMultiWindow || mainViewModel.isRequestedFullscreen)

    private fun isRequestedFullscreenActive(): Boolean =
        !isInMultiWindow && mainViewModel.isRequestedFullscreen

    private fun shareWearExport(export: ReceivedWearExport) {
        lifecycleScope.launch {
            val stagedFile =
                stageFileForShare(this@MainActivity, File(export.filePath), export.fileName)
            if (stagedFile == null) {
                WearExportStore.clearPendingExport(this@MainActivity, export.filePath)
                if (WearExportStore.pendingExport.value == null) {
                    cancelWearExportNotification(this@MainActivity)
                }
                mainViewModel.snackbarHostState.showSnackbar(
                    getString(R.string.export_saved_error)
                )
                return@launch
            }
            val shareIntent =
                buildFileShareIntent(
                    this@MainActivity,
                    stagedFile,
                    export.mimeType,
                    export.fileName,
                )
            if (!launchShareChooser(shareIntent)) {
                withContext(Dispatchers.IO) { stagedFile.delete() }
                mainViewModel.snackbarHostState.showSnackbar(getString(R.string.no_apps_for_action))
            } else {
                WearExportStore.clearPendingExport(this@MainActivity, export.filePath)
                if (WearExportStore.pendingExport.value == null) {
                    cancelWearExportNotification(this@MainActivity)
                }
            }
        }
    }

    private fun updateImmersiveMode(enabled: Boolean = useImmersiveMode) {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            insetsController.hide(systemBars())
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            insetsController.show(systemBars())
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }

    private fun launchSafPicker(fileName: String, mimeType: String) {
        try {
            createDocumentLauncher.launch(createSafDocumentIntent(fileName, mimeType))
        } catch (_: ActivityNotFoundException) {
            if (mimeType == ExportFormat.MARKDOWN.mimeType) {
                try {
                    createDocumentLauncher.launch(
                        createSafDocumentIntent(fileName, ExportFormat.TXT.mimeType)
                    )
                    return
                } catch (_: ActivityNotFoundException) {}
            }
            mainViewModel.pendingSafRequest = null
            mainViewModel.pendingSafWearFilePath = null
            lifecycleScope.launch {
                mainViewModel.snackbarHostState.showSnackbar(getString(R.string.no_apps_for_action))
            }
        }
    }

    private fun launchExport(request: ExportRequest, @ColorInt shareIconColor: Int) {
        when (request.action) {
            ExportAction.SaveToFile -> {
                mainViewModel.pendingSafWearFilePath = null
                mainViewModel.pendingSafRequest = request
                val fileName = buildExportFileName(request.scope, request.format)
                launchSafPicker(fileName, request.format.mimeType)
            }
            ExportAction.Print -> {
                lifecycleScope.launch {
                    val report = buildPrintableReport(this@MainActivity, request.scope)
                    if (!launchPrintReport(report)) {
                        mainViewModel.snackbarHostState.showSnackbar(
                            getString(R.string.print_error)
                        )
                    }
                }
            }
            ExportAction.Share -> {
                val isCodecTab = mainViewModel.currentInfoType != InfoType.DRM
                val detailItem = mainViewModel.currentDetailItem
                lifecycleScope.launch {
                    val payload =
                        buildExportPayload(this@MainActivity, request.scope, request.format)
                    val iconClipData =
                        if (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                request.format == ExportFormat.TXT
                        ) {
                            storeInfoIconForShare(shareIconColor)
                        } else {
                            null
                        }
                    val shareIntent = buildShareIntent(this@MainActivity, payload, iconClipData)
                    val launched =
                        launchShareChooser(shareIntent) { chooserIntent ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                val customActions = mutableListOf<ChooserAction>()
                                if (request.scope !is ExportScope.CurrentList) {
                                    val listLabel =
                                        getString(
                                            if (isCodecTab) R.string.codec_list
                                            else R.string.drm_list
                                        )
                                    customActions.add(
                                        createShareAction(
                                            this@MainActivity,
                                            listLabel,
                                            R.drawable.ic_sort,
                                            ACTION_SHARE_LIST,
                                            0,
                                            ExportScope.CurrentList(isDrm = !isCodecTab),
                                            request.format,
                                        )
                                    )
                                }
                                if (request.scope !is ExportScope.AllInfo) {
                                    customActions.add(
                                        createShareAction(
                                            this@MainActivity,
                                            getString(R.string.codec_drm_all_info),
                                            R.drawable.ic_info,
                                            ACTION_SHARE_ALL,
                                            1,
                                            ExportScope.AllInfo,
                                            request.format,
                                        )
                                    )
                                }
                                val isDetailScope =
                                    request.scope is ExportScope.CodecDetails ||
                                        request.scope is ExportScope.DrmDetails
                                if (!isDetailScope && detailItem != null) {
                                    val detailLabel =
                                        getString(
                                            if (detailItem is CodecSimpleInfo) {
                                                R.string.codec_details_selected
                                            } else {
                                                R.string.drm_details_selected
                                            }
                                        )
                                    customActions.add(
                                        createShareAction(
                                            this@MainActivity,
                                            detailLabel,
                                            R.drawable.ic_hardware,
                                            ACTION_SHARE_DETAILS,
                                            2,
                                            ExportScope.fromItem(detailItem),
                                            request.format,
                                        )
                                    )
                                }
                                if (customActions.isNotEmpty()) {
                                    chooserIntent.putExtra(
                                        Intent.EXTRA_CHOOSER_CUSTOM_ACTIONS,
                                        customActions.toTypedArray(),
                                    )
                                }
                            }
                        }
                    if (!launched) {
                        mainViewModel.snackbarHostState.showSnackbar(
                            getString(R.string.no_apps_for_action)
                        )
                    }
                }
            }
            ExportAction.SendToPhone -> Unit
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun storeInfoIconForShare(@ColorInt shareIconColor: Int): ClipData? =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "info_icon_${Integer.toHexString(shareIconColor)}.png"
                val shareDir = File(filesDir, SHARE_DIR).apply { mkdirs() }
                val iconFile = File(shareDir, fileName)
                if (!iconFile.exists()) {
                    val drawable =
                        ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_info)?.mutate()
                            ?: return@withContext null
                    val bitmap =
                        drawable
                            .toBitmap(
                                width = drawable.intrinsicWidth,
                                height = drawable.intrinsicHeight,
                                config = Bitmap.Config.ARGB_8888,
                            )
                            .apply {
                                val canvas = Canvas(this)
                                drawable.mutate().apply {
                                    setBounds(0, 0, canvas.width, canvas.height)
                                    setTint(shareIconColor)
                                    draw(canvas)
                                }
                            }
                    iconFile.outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
                val imageUri =
                    FileProvider.getUriForFile(
                        this@MainActivity,
                        "${packageName}.fileprovider",
                        iconFile,
                    )
                ClipData.newUri(contentResolver, null, imageUri)
            } catch (_: Exception) {
                null
            }
        }
}

@Composable
private fun WearExportDialogHost(
    windowId: String,
    notificationPermissionTick: Int,
    isSafCreateDocumentAvailable: () -> Boolean,
    shouldOfferNotificationPermission: () -> Boolean,
    onShare: (ReceivedWearExport) -> Unit,
    onSaveToFile: (ReceivedWearExport) -> Unit,
    onEnableNotifications: () -> Unit,
    onDismiss: (ReceivedWearExport) -> Unit,
) {
    val activeWindowId by WearExportStore.activeWindowId.collectAsStateWithLifecycle()
    val pendingWearExport by WearExportStore.pendingExport.collectAsStateWithLifecycle()
    val export = if (activeWindowId == windowId) pendingWearExport else null
    if (export != null) {
        val isSafAvailable by
            produceState(initialValue = false, export) {
                value = withContext(Dispatchers.IO) { isSafCreateDocumentAvailable() }
            }
        val showEnableNotifications =
            notificationPermissionTick >= 0 && shouldOfferNotificationPermission()
        IncomingWearExportDialog(
            export = export,
            isSafAvailable = isSafAvailable,
            showEnableNotifications = showEnableNotifications,
            onShare = { onShare(export) },
            onSaveToFile = { onSaveToFile(export) },
            onEnableNotifications = onEnableNotifications,
            onDismiss = { onDismiss(export) },
        )
    }
}
