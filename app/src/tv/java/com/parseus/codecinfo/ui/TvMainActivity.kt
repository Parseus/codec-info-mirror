package com.parseus.codecinfo.ui

import android.app.SearchManager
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
import androidx.tracing.trace
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.initializeAppRating
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TvMainActivity : BaseCodecInfoActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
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

            // A restored activity gets its original intent again, which has already been handled.
            if (savedInstanceState == null) {
                handleIntent(intent)
            }

            initializeAppRating(this, appRatingViewModel)
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SEARCH -> {
                intent
                    .getStringExtra(SearchManager.QUERY)
                    ?.takeIf { it.isNotBlank() }
                    ?.also { query ->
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
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_MENU -> {
                    mainViewModel.pushBackstack(AppNavKey.Settings)
                    return true
                }

                KeyEvent.KEYCODE_INFO -> {
                    mainViewModel.pushBackstack(AppNavKey.DeviceInfo)
                    return true
                }

                KeyEvent.KEYCODE_SEARCH -> {
                    mainViewModel.pushBackstack(AppNavKey.Search)
                    return true
                }

                KeyEvent.KEYCODE_GUIDE,
                KeyEvent.KEYCODE_BOOKMARK -> {
                    mainViewModel.pushBackstack(AppNavKey.About)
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
