package com.parseus.codecinfo.ui

import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.tracing.trace
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.initializeAppRating
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.MainViewModel

class TvMainActivity : BaseCodecInfoActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val appRatingViewModel: AppRatingViewModel by viewModels { AppRatingViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) = trace("TvMainActivity.onCreate") {
        super.onCreate(savedInstanceState)

        setContent {
            CodecInfoTheme {
                TvCodecInfoApp()
            }
        }

        initializeAppRating(this, appRatingViewModel)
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

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int
    ) {
        data.add(createKeyboardShortcutGroup(includeEscape = false))
    }

}
