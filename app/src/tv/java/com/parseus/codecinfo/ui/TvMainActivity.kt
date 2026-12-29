package com.parseus.codecinfo.ui

import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.BuildConfig
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.ACTION_OPEN_CODEC
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_INFO
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_ISSUES
import com.parseus.codecinfo.utils.ACTION_OPEN_DRM
import com.parseus.codecinfo.utils.ACTION_OPEN_SEARCH
import com.parseus.codecinfo.utils.ACTION_OPEN_TAB
import com.parseus.codecinfo.utils.EXTRA_CODEC_ID
import com.parseus.codecinfo.utils.EXTRA_CODEC_IS_AUDIO
import com.parseus.codecinfo.utils.EXTRA_CODEC_NAME
import com.parseus.codecinfo.utils.EXTRA_DRM_UUID
import com.parseus.codecinfo.utils.EXTRA_TAB_POSITION
import com.parseus.codecinfo.utils.initializeAppRating
import com.parseus.codecinfo.utils.parseUuidOrNull
import com.parseus.codecinfo.utils.populateAssistContent
import com.parseus.codecinfo.utils.resolveAppNavAssistContext
import com.parseus.codecinfo.utils.sanitizeSearchQuery
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TvMainActivity : BaseCodecInfoActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val itemsViewModel: ItemsViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
    private val externalLinksViewModel: ExternalLinksViewModel by viewModels()
    private val appRatingViewModel: AppRatingViewModel by viewModels { AppRatingViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) =
        trace("TvMainActivity.onCreate") {
            val splashScreen = installSplashScreen()
            WindowCompat.enableEdgeToEdge(window)
            super.onCreate(savedInstanceState)

            splashScreen.setKeepOnScreenCondition { !mainViewModel.isSettingsLoaded }

            lifecycleScope.launch {
                settingsRepository.isLoaded.first { it }
                mainViewModel.isSettingsLoaded = true
            }

            setContent {
                CodecInfoTheme {
                    TvCodecInfoApp()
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
                mainViewModel.setPerformedUpdateAndRatingChecks()
            }
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SEARCH -> {
                sanitizeSearchQuery(intent.getStringExtra(SearchManager.QUERY))?.also { query ->
                    searchViewModel.setSearchQuery(query)
                    searchViewModel.addToHistory(this, query)
                    mainViewModel.pushBackstack(AppNavKey.Search)
                }
                intent.action = null
            }
            Intent.ACTION_APPLICATION_PREFERENCES -> {
                mainViewModel.pushBackstack(AppNavKey.Settings)
                intent.action = null
            }
            ACTION_OPEN_SEARCH -> {
                mainViewModel.popToRoot()
                mainViewModel.pushBackstack(AppNavKey.Search)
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
                openCodecFromIntent(intent)
                intent.action = null
            }
            ACTION_OPEN_DRM -> {
                openDrmFromIntent(intent)
                intent.action = null
            }
        }
    }

    private fun openCodecFromIntent(intent: Intent) {
        val codecId = intent.getStringExtra(EXTRA_CODEC_ID) ?: return
        val codecName = intent.getStringExtra(EXTRA_CODEC_NAME) ?: return
        val isAudio = intent.getBooleanExtra(EXTRA_CODEC_IS_AUDIO, false)
        mainViewModel.viewModelScope.launch {
            val codec = itemsViewModel.findCodec(codecId, codecName, isAudio) ?: return@launch
            mainViewModel.popToRoot()
            mainViewModel.pushBackstack(AppNavKey.Details(codec))
        }
    }

    private fun openDrmFromIntent(intent: Intent) {
        val drmUuid = parseUuidOrNull(intent.getStringExtra(EXTRA_DRM_UUID)) ?: return
        mainViewModel.viewModelScope.launch {
            val drm = itemsViewModel.findDrm(drmUuid) ?: return@launch
            mainViewModel.popToRoot()
            mainViewModel.pushBackstack(AppNavKey.Details(drm))
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        val currentInfoType =
            InfoType.fromInt(
                itemsViewModel.currentHomePage.coerceIn(0, InfoType.INFO_TYPE_COUNT - 1)
            )
        val screenContext =
            resolveAppNavAssistContext(
                openedUrl = externalLinksViewModel.urlOpened.value,
                backstack = mainViewModel.backstack,
                currentInfoType = currentInfoType,
                isSearchExpanded = false,
                searchViewModel = searchViewModel,
                itemsViewModel = itemsViewModel,
            )
        populateAssistContent(this, outContent, screenContext, TvMainActivity::class.java)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_MENU -> {
                    mainViewModel.pushSingleInstance(AppNavKey.Settings)
                    return true
                }

                KeyEvent.KEYCODE_INFO -> {
                    mainViewModel.pushSingleInstance(AppNavKey.DeviceInfo)
                    return true
                }

                KeyEvent.KEYCODE_SEARCH -> {
                    mainViewModel.pushSingleInstance(AppNavKey.Search)
                    return true
                }

                KeyEvent.KEYCODE_GUIDE,
                KeyEvent.KEYCODE_BOOKMARK -> {
                    mainViewModel.pushSingleInstance(AppNavKey.About)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        data.add(createKeyboardShortcutGroup(includeEscape = false))
    }
}
