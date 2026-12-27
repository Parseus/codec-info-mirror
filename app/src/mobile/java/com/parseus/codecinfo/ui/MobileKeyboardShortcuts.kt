package com.parseus.codecinfo.ui

import android.os.Build
import android.view.KeyEvent
import com.parseus.codecinfo.R

internal val MOBILE_KEYBOARD_SHORTCUTS = buildList {
    add(NEW_WINDOW_KEYBOARD_SHORTCUT)
    add(
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_a,
            R.string.keyboard_shortcut_select_all,
            KeyEvent.KEYCODE_A,
        )
    )
    add(
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_plus,
            R.string.keyboard_shortcut_zoom_in,
            KeyEvent.KEYCODE_PLUS,
        )
    )
    add(
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_minus,
            R.string.keyboard_shortcut_zoom_out,
            KeyEvent.KEYCODE_MINUS,
        )
    )
    add(
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_0,
            R.string.keyboard_shortcut_reset_zoom,
            KeyEvent.KEYCODE_0,
        )
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        add(FULLSCREEN_KEYBOARD_SHORTCUT)
    }
}
