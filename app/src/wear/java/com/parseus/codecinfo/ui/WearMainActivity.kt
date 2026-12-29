package com.parseus.codecinfo.ui

import android.app.RemoteInput
import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyEvent.KEYCODE_STEM_1
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.os.BundleCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.tracing.trace
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.utils.WearApiVersionHelper
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.widgets.ensureWearSurfaceUpdatesStarted
import com.parseus.codecinfo.utils.ACTION_OPEN_CODEC
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_INFO
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_ISSUES
import com.parseus.codecinfo.utils.ACTION_OPEN_DRM
import com.parseus.codecinfo.utils.ACTION_OPEN_SEARCH
import com.parseus.codecinfo.utils.ACTION_OPEN_TAB
import com.parseus.codecinfo.utils.AssistScreenContext
import com.parseus.codecinfo.utils.EXTRA_CODEC_ID
import com.parseus.codecinfo.utils.EXTRA_CODEC_IS_AUDIO
import com.parseus.codecinfo.utils.EXTRA_CODEC_NAME
import com.parseus.codecinfo.utils.EXTRA_DRM_UUID
import com.parseus.codecinfo.utils.EXTRA_TAB_POSITION
import com.parseus.codecinfo.utils.buildExportPayload
import com.parseus.codecinfo.utils.buildShareIntent
import com.parseus.codecinfo.utils.itemsForInfoType
import com.parseus.codecinfo.utils.launchShareChooser
import com.parseus.codecinfo.utils.parseUuidOrNull
import com.parseus.codecinfo.utils.populateAssistContent
import com.parseus.codecinfo.utils.sanitizeSearchQuery
import com.parseus.codecinfo.utils.sendExportToPhone
import com.parseus.codecinfo.viewmodels.DetailsKey
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WearMainActivity : BaseCodecInfoActivity() {

    private val viewModel: ItemsViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()

    @Volatile private var isSettingsLoaded = false

    private var openItemJob: Job? = null
    private var isExporting by mutableStateOf(false)
    private var confirmationState by mutableStateOf<WearConfirmationState?>(null)

    // Filled in onCreate, either from the saved state or with the home destination.
    private val backstack = mutableStateListOf<WearNavKey>()

    private val remoteInputLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) {
                val results = RemoteInput.getResultsFromIntent(it.data)
                sanitizeSearchQuery(results?.getCharSequence(EXTRA_QUERY))?.also { query ->
                    searchViewModel.setSearchQuery(query)
                    if (backstack.lastOrNull() != WearNavKey.Search) {
                        backstack.add(WearNavKey.Search)
                    }
                }
            }
        }

    // rememberAmbientModeManager() requires Wear SDK's AmbientManager (Wear OS 4+ / API 33.1+).
    private val isAmbientModeSupported: Boolean by lazy {
        try {
            if (WearApiVersionHelper.isApiVersionAtLeast(WearApiVersionHelper.WEAR_TIRAMISU_1)) {
                Class.forName("com.google.wear.services.ambient.AmbientManager", false, classLoader)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?): Unit =
        trace("WearMainActivity.onCreate") {
            val splashScreen = installSplashScreen()
            WindowCompat.enableEdgeToEdge(window)
            super.onCreate(savedInstanceState)

            splashScreen.setKeepOnScreenCondition { !isSettingsLoaded }

            lifecycleScope.launch {
                settingsRepository.isLoaded.first { it }
                isSettingsLoaded = true
            }
            ensureWearSurfaceUpdatesStarted(applicationContext)

            val savedBackstack = savedInstanceState?.let {
                BundleCompat.getParcelableArrayList(it, KEY_BACKSTACK, WearNavKey::class.java)
            }
            if (savedBackstack.isNullOrEmpty()) {
                backstack.add(WearNavKey.Home)
            } else {
                backstack.addAll(savedBackstack)
            }

            // On recreation the system redelivers the original intent, which has already been
            // handled.
            if (savedInstanceState == null) {
                handleIntent(intent, backstack)
            }

            setContent {
                val ambientModeManager =
                    if (isAmbientModeSupported) {
                        val manager = rememberAmbientModeManager()
                        LaunchedEffect(manager) {
                            snapshotFlow { manager.currentAmbientMode is AmbientMode.Ambient }
                                .distinctUntilChanged()
                                .collect { isAmbient ->
                                    viewModel.setAmbientMode(isAmbient)
                                    searchViewModel.setAmbientMode(isAmbient)
                                }
                        }
                        manager
                    } else {
                        null
                    }

                CompositionLocalProvider(LocalAmbientModeManager provides ambientModeManager) {
                    CodecInfoTheme {
                        WearApp(
                            backstack = backstack,
                            onVoiceSearchClick = { launchVoiceSearch() },
                            onSettingsClick = { backstack.add(WearNavKey.Settings) },
                            onExportRequest = { request -> executeWearExport(request) },
                            isExporting = isExporting,
                            confirmationState = confirmationState,
                            onDismissConfirmation = { confirmationState = null },
                            searchViewModel = searchViewModel,
                        )
                    }
                }
            }

            viewModel.loadData(this)
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, backstack)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(KEY_BACKSTACK, ArrayList(backstack))
    }

    private fun handleIntent(intent: Intent, backstack: MutableList<WearNavKey>) {
        when (intent.action) {
            Intent.ACTION_SEARCH -> {
                sanitizeSearchQuery(intent.getStringExtra(SearchManager.QUERY))?.also { query ->
                    searchViewModel.setSearchQuery(query)
                    searchViewModel.addToHistory(this, query)
                    if (backstack.lastOrNull() != WearNavKey.Search) {
                        backstack.add(WearNavKey.Search)
                    }
                }
                intent.action = null
            }
            Intent.ACTION_APPLICATION_PREFERENCES -> {
                if (backstack.lastOrNull() != WearNavKey.Settings) {
                    backstack.add(WearNavKey.Settings)
                }
                intent.action = null
            }
            ACTION_OPEN_SEARCH -> {
                if (backstack.lastOrNull() != WearNavKey.Search) {
                    searchViewModel.clearSearchQuery()
                    backstack.add(WearNavKey.Search)
                }
                intent.action = null
            }
            ACTION_OPEN_DEVICE_INFO -> {
                if (backstack.lastOrNull() != WearNavKey.DeviceInfo) {
                    backstack.add(WearNavKey.DeviceInfo)
                }
                intent.action = null
            }
            ACTION_OPEN_DEVICE_ISSUES -> {
                if (backstack.lastOrNull() != WearNavKey.DeviceIssues) {
                    backstack.add(WearNavKey.DeviceIssues)
                }
                intent.action = null
            }
            ACTION_OPEN_TAB -> {
                openTabFromIntent(intent, backstack)
                intent.action = null
            }
            ACTION_OPEN_CODEC,
            ACTION_OPEN_DRM -> {
                openItemFromIntent(intent)
                intent.action = null
            }
            null,
            Intent.ACTION_MAIN -> {
                // Wear tiles launch activities with extras rather than custom intent actions.
                if (intent.hasExtra(EXTRA_TAB_POSITION)) {
                    openTabFromIntent(intent, backstack)
                }
            }
        }
    }

    private fun openTabFromIntent(intent: Intent, backstack: MutableList<WearNavKey>) {
        val position = intent.getIntExtra(EXTRA_TAB_POSITION, -1)
        intent.removeExtra(EXTRA_TAB_POSITION)
        if (position in 0 until InfoType.INFO_TYPE_COUNT) {
            while (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
            InfoType.currentInfoType = InfoType.fromInt(position)
            viewModel.selectTab(position)
        }
    }

    private fun openItemFromIntent(intent: Intent) {
        when (intent.action) {
            ACTION_OPEN_CODEC -> {
                val codecId = intent.getStringExtra(EXTRA_CODEC_ID) ?: return
                val codecName = intent.getStringExtra(EXTRA_CODEC_NAME) ?: return
                val isAudio = intent.getBooleanExtra(EXTRA_CODEC_IS_AUDIO, false)
                openItemJob?.cancel()
                openItemJob = lifecycleScope.launch {
                    val codec = viewModel.findCodec(codecId, codecName, isAudio) ?: return@launch
                    val detailsKey = WearNavKey.Details.fromItem(codec)
                    while (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
                    if (backstack.lastOrNull() != detailsKey) {
                        backstack.add(detailsKey)
                    }
                }
            }
            ACTION_OPEN_DRM -> {
                val drmUuid = parseUuidOrNull(intent.getStringExtra(EXTRA_DRM_UUID)) ?: return
                openItemJob?.cancel()
                openItemJob = lifecycleScope.launch {
                    val drm = viewModel.findDrm(drmUuid) ?: return@launch
                    val detailsKey = WearNavKey.Details.fromItem(drm)
                    while (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
                    if (backstack.lastOrNull() != detailsKey) {
                        backstack.add(detailsKey)
                    }
                }
            }
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        if (viewModel.isAmbientMode.value) return
        val screenContext = resolveWearAssistContext(backstack, viewModel, searchViewModel)
        populateAssistContent(this, outContent, screenContext, WearMainActivity::class.java)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KEYCODE_STEM_1 && event.repeatCount == 0 && !viewModel.isAmbientMode.value) {
            launchVoiceSearch()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun launchVoiceSearch() {
        val remoteInput =
            RemoteInput.Builder(EXTRA_QUERY).setLabel(getString(R.string.action_search)).build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        try {
            remoteInputLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            confirmationState =
                WearConfirmationState(
                    isSuccess = false,
                    messageRes = R.string.no_apps_for_action,
                )
        }
    }

    private fun executeWearExport(request: ExportRequest) {
        if (isExporting) return
        isExporting = true
        lifecycleScope.launch {
            try {
                val cachedProperties =
                    when (val scope = request.scope) {
                        is ExportScope.CodecDetails ->
                            DetailsViewModel.getCachedDetails(
                                    this@WearMainActivity,
                                    DetailsKey(scope.codecId, scope.codecName, null, null),
                                )
                                ?.first
                        is ExportScope.DrmDetails ->
                            DetailsViewModel.getCachedDetails(
                                    this@WearMainActivity,
                                    DetailsKey(null, null, scope.drmName, scope.drmUuid),
                                )
                                ?.first
                        else -> null
                    }
                val payload =
                    buildExportPayload(
                        this@WearMainActivity,
                        request.scope,
                        request.format,
                        cachedProperties,
                    )
                when (request.action) {
                    ExportAction.SendToPhone -> {
                        val sent = sendExportToPhone(payload)
                        confirmationState =
                            WearConfirmationState(
                                isSuccess = sent,
                                messageRes =
                                    if (sent) R.string.wear_export_sent_to_phone
                                    else R.string.wear_export_send_failed,
                            )
                    }
                    ExportAction.Share -> {
                        val shareIntent = buildShareIntent(this@WearMainActivity, payload)
                        if (!launchShareChooser(shareIntent)) {
                            confirmationState =
                                WearConfirmationState(
                                    isSuccess = false,
                                    messageRes = R.string.no_apps_for_action,
                                )
                        }
                    }
                    ExportAction.SaveToFile,
                    ExportAction.Print -> Unit
                }
            } finally {
                isExporting = false
            }
        }
    }

    companion object {
        const val EXTRA_QUERY = "extra_query"
        private const val KEY_BACKSTACK = "backstack"
    }
}

private fun resolveWearAssistContext(
    backstack: List<WearNavKey>,
    itemsViewModel: ItemsViewModel,
    searchViewModel: SearchViewModel,
): AssistScreenContext {
    val destination = backstack.lastOrNull { it !is WearNavKey.Share } ?: WearNavKey.Home
    return when (destination) {
        WearNavKey.Home -> {
            val page = itemsViewModel.currentHomePage
            if (page in 0 until InfoType.INFO_TYPE_COUNT) {
                val infoType = InfoType.fromInt(page)
                AssistScreenContext.ItemList(infoType, itemsForInfoType(itemsViewModel, infoType))
            } else {
                AssistScreenContext.None
            }
        }
        is WearNavKey.Details -> {
            val codecId = destination.codecId
            val codecName = destination.codecName
            val drmName = destination.drmName
            val drmUuid = destination.drmUuid
            if (codecId != null && codecName != null) {
                val codec =
                    itemsViewModel.allAudioState.value?.asList()?.firstOrNull {
                        it.codecId == codecId && it.codecName == codecName
                    }
                        ?: itemsViewModel.allVideoState.value?.asList()?.firstOrNull {
                            it.codecId == codecId && it.codecName == codecName
                        }
                AssistScreenContext.CodecDetails(
                    codecId = codecId,
                    codecName = codecName,
                    isAudio = codec?.isAudio,
                    isEncoder = codec?.isEncoder,
                    isHardwareAccelerated = codec?.isHardwareAccelereated,
                )
            } else if (drmName != null && drmUuid != null) {
                AssistScreenContext.DrmDetails(drmName, drmUuid)
            } else {
                AssistScreenContext.None
            }
        }
        WearNavKey.Search ->
            AssistScreenContext.Search(
                searchViewModel.queryState.text.toString(),
                searchViewModel.searchResultState.value,
            )
        WearNavKey.DeviceInfo -> AssistScreenContext.DeviceInfo
        WearNavKey.DeviceIssues -> AssistScreenContext.DeviceIssues
        WearNavKey.About,
        WearNavKey.Changelog,
        WearNavKey.Licenses -> AssistScreenContext.About
        WearNavKey.Settings -> AssistScreenContext.Settings
        is WearNavKey.Share -> AssistScreenContext.None
    }
}
