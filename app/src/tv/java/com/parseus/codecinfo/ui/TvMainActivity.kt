package com.parseus.codecinfo.ui

import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.metrics.performance.JankStats
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.createJankStats
import com.parseus.codecinfo.utils.disableApiBlacklistOnPie
import com.parseus.codecinfo.utils.initializeAppRating
import com.parseus.codecinfo.viewmodels.MainViewModel
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel

class TvMainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val thirdPartyViewModel: ThirdPartyViewModel by viewModels {
        viewModelFactory {
            initializer {
                ThirdPartyViewModel(settingsRepository, createSavedStateHandle())
            }
        }
    }
    private var jankStats: JankStats? = null

    override fun onCreate(savedInstanceState: Bundle?) = trace("TvMainActivity.onCreate") {
        disableApiBlacklistOnPie()

        super.onCreate(savedInstanceState)

        jankStats = createJankStats(window)

        setContent {
            CodecInfoTheme {
                TvCodecInfoApp()
            }
        }

        initializeAppRating(this, thirdPartyViewModel)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_MENU -> {
                    mainViewModel.pushBackstack(SETTINGS_DESTINATION)
                    return true
                }

                KeyEvent.KEYCODE_INFO -> {
                    mainViewModel.pushBackstack(DEVICE_INFO_DESTINATION)
                    return true
                }

                KeyEvent.KEYCODE_SEARCH -> {
                    mainViewModel.pushBackstack(SEARCH_DESTINATION)
                    return true
                }

                KeyEvent.KEYCODE_GUIDE, KeyEvent.KEYCODE_BOOKMARK -> {
                    mainViewModel.pushBackstack(ABOUT_DESTINATION)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    @RequiresApi(24)
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int
    ) {
        val group = KeyboardShortcutGroup(getString(R.string.keyboard_shortcuts)).apply {
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_audio_tab),
                KeyEvent.KEYCODE_1, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_video_tab),
                KeyEvent.KEYCODE_2, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_drm_tab),
                KeyEvent.KEYCODE_3, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_search),
                KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_share),
                KeyEvent.KEYCODE_S, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_device_info),
                KeyEvent.KEYCODE_I, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_about_app),
                KeyEvent.KEYCODE_G, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_settings),
                KeyEvent.KEYCODE_COMMA, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_copy),
                KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_paste),
                KeyEvent.KEYCODE_V, KeyEvent.META_CTRL_ON))
        }
        data.add(group)
    }

    override fun onResume() {
        super.onResume()
        jankStats?.isTrackingEnabled = true
    }

    override fun onPause() {
        super.onPause()
        jankStats?.isTrackingEnabled = false
    }

    override fun onDestroy() {
        if (isFinishing) {
            clearCodecCaches()
            clearDrmCaches()
        }
        super.onDestroy()
    }
}