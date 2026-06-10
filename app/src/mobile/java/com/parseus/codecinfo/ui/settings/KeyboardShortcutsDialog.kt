package com.parseus.codecinfo.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard),
                contentDescription = null
            )
        },
        title = {
            Text(
                text = stringResource(R.string.keyboard_shortcuts),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_1, R.string.keyboard_shortcut_audio_tab)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_2, R.string.keyboard_shortcut_video_tab)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_3, R.string.keyboard_shortcut_drm_tab)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_f, R.string.keyboard_shortcut_search)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_s, R.string.keyboard_shortcut_share)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_i, R.string.keyboard_shortcut_device_info)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_g, R.string.keyboard_shortcut_about_app)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_comma, R.string.keyboard_shortcut_settings)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_c, R.string.keyboard_shortcut_copy)
                KeyboardShortcutRow(R.string.keyboard_key_ctrl_v, R.string.keyboard_shortcut_paste)
                KeyboardShortcutRow(R.string.keyboard_key_esc, R.string.keyboard_shortcut_close)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp),
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    )
}

@Composable
private fun KeyboardShortcutRow(
    @StringRes shortcutResId: Int,
    @StringRes descriptionResId: Int
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 16.dp)
        .semantics(mergeDescendants = true) {}
    ) {
        Text(
            text = stringResource(shortcutResId),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelLarge
        )
        Text(
            text = stringResource(descriptionResId),
            modifier = Modifier.weight(1f).padding(start = 16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun KeyboardShortcutRowPreview() {
    CodecInfoTheme {
        KeyboardShortcutRow(
            shortcutResId = R.string.keyboard_key_ctrl_f,
            descriptionResId = R.string.keyboard_shortcut_search
        )
    }
}

