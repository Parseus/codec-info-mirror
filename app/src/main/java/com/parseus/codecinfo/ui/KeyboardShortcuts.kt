package com.parseus.codecinfo.ui

import android.content.Context
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.parseus.codecinfo.R

@Immutable
data class AppKeyboardShortcut(
    @param:StringRes val keyLabelResId: Int,
    @param:StringRes val descriptionResId: Int,
    val keyCode: Int,
    val modifiers: Int = KeyEvent.META_CTRL_ON,
)

val COMMON_KEYBOARD_SHORTCUTS: List<AppKeyboardShortcut> =
    listOf(
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_1,
            R.string.keyboard_shortcut_audio_tab,
            KeyEvent.KEYCODE_1,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_2,
            R.string.keyboard_shortcut_video_tab,
            KeyEvent.KEYCODE_2,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_3,
            R.string.keyboard_shortcut_drm_tab,
            KeyEvent.KEYCODE_3,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_f,
            R.string.keyboard_shortcut_search,
            KeyEvent.KEYCODE_F,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_s,
            R.string.keyboard_shortcut_share,
            KeyEvent.KEYCODE_S,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_i,
            R.string.keyboard_shortcut_device_info,
            KeyEvent.KEYCODE_I,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_g,
            R.string.keyboard_shortcut_about_app,
            KeyEvent.KEYCODE_G,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_comma,
            R.string.keyboard_shortcut_settings,
            KeyEvent.KEYCODE_COMMA,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_c,
            R.string.keyboard_shortcut_copy,
            KeyEvent.KEYCODE_C,
        ),
        AppKeyboardShortcut(
            R.string.keyboard_key_ctrl_v,
            R.string.keyboard_shortcut_paste,
            KeyEvent.KEYCODE_V,
        ),
    )

val ESCAPE_KEYBOARD_SHORTCUT =
    AppKeyboardShortcut(
        R.string.keyboard_key_esc,
        R.string.keyboard_shortcut_close,
        KeyEvent.KEYCODE_ESCAPE,
        0,
    )

val NEW_WINDOW_KEYBOARD_SHORTCUT =
    AppKeyboardShortcut(
        R.string.keyboard_key_ctrl_n,
        R.string.keyboard_shortcut_new_window,
        KeyEvent.KEYCODE_N,
    )

val FULLSCREEN_KEYBOARD_SHORTCUT =
    AppKeyboardShortcut(
        R.string.keyboard_key_f11,
        R.string.keyboard_shortcut_fullscreen,
        KeyEvent.KEYCODE_F11,
        0,
    )

fun Context.createKeyboardShortcutGroup(
    includeEscape: Boolean = false,
    extraShortcuts: List<AppKeyboardShortcut> = emptyList(),
): KeyboardShortcutGroup =
    KeyboardShortcutGroup(getString(R.string.keyboard_shortcuts)).apply {
        (COMMON_KEYBOARD_SHORTCUTS + extraShortcuts).forEach { shortcut ->
            addItem(
                KeyboardShortcutInfo(
                    getString(shortcut.descriptionResId),
                    shortcut.keyCode,
                    shortcut.modifiers,
                )
            )
        }
        if (includeEscape) {
            addItem(
                KeyboardShortcutInfo(
                    getString(ESCAPE_KEYBOARD_SHORTCUT.descriptionResId),
                    ESCAPE_KEYBOARD_SHORTCUT.keyCode,
                    ESCAPE_KEYBOARD_SHORTCUT.modifiers,
                )
            )
        }
    }
