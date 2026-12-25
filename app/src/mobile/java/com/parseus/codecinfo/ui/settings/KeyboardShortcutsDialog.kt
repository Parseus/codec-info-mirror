package com.parseus.codecinfo.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
import com.parseus.codecinfo.ui.COMMON_KEYBOARD_SHORTCUTS
import com.parseus.codecinfo.ui.ESCAPE_KEYBOARD_SHORTCUT
import com.parseus.codecinfo.ui.FULLSCREEN_KEYBOARD_SHORTCUT
import com.parseus.codecinfo.ui.NEW_WINDOW_KEYBOARD_SHORTCUT
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.verticalInteractiveScrollbar

@Composable
fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard),
                contentDescription = null,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.keyboard_shortcuts),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier =
                    Modifier.verticalInteractiveScrollbar(scrollState).verticalScroll(scrollState)
            ) {
                COMMON_KEYBOARD_SHORTCUTS.forEach { shortcut ->
                    KeyboardShortcutRow(shortcut.keyLabelResId, shortcut.descriptionResId)
                }
                KeyboardShortcutRow(
                    NEW_WINDOW_KEYBOARD_SHORTCUT.keyLabelResId,
                    NEW_WINDOW_KEYBOARD_SHORTCUT.descriptionResId,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    KeyboardShortcutRow(
                        FULLSCREEN_KEYBOARD_SHORTCUT.keyLabelResId,
                        FULLSCREEN_KEYBOARD_SHORTCUT.descriptionResId,
                    )
                }
                KeyboardShortcutRow(
                    ESCAPE_KEYBOARD_SHORTCUT.keyLabelResId,
                    ESCAPE_KEYBOARD_SHORTCUT.descriptionResId,
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        modifier = Modifier.widthIn(max = 560.dp).padding(horizontal = 24.dp),
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    )
}

@Composable
private fun KeyboardShortcutRow(
    @StringRes shortcutResId: Int,
    @StringRes descriptionResId: Int,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().padding(bottom = 16.dp).semantics(mergeDescendants = true) {}
    ) {
        Text(
            text = stringResource(shortcutResId),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(descriptionResId),
            modifier = Modifier.weight(1f).padding(start = 16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun KeyboardShortcutRowPreview() {
    CodecInfoTheme {
        KeyboardShortcutRow(
            shortcutResId = R.string.keyboard_key_ctrl_f,
            descriptionResId = R.string.keyboard_shortcut_search,
        )
    }
}
