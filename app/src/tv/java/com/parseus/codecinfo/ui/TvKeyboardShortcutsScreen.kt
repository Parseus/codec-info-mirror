package com.parseus.codecinfo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding

@Composable
fun TvKeyboardShortcutsScreen(
    onDismiss: () -> Unit
) {
    TvKeyboardShortcutsScreenContent(onDismiss = onDismiss)
}

@Composable
private fun TvKeyboardShortcutsScreenContent(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .overscanSafePadding()
    ) {
        Text(
            text = stringResource(R.string.keyboard_shortcuts),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(bottom = 24.dp)
                .semantics { heading() }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("KeyboardShortcutsList"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            shortcutItem(R.string.keyboard_key_ctrl_1, R.string.keyboard_shortcut_audio_tab)
            shortcutItem(R.string.keyboard_key_ctrl_2, R.string.keyboard_shortcut_video_tab)
            shortcutItem(R.string.keyboard_key_ctrl_3, R.string.keyboard_shortcut_drm_tab)
            shortcutItem(R.string.keyboard_key_ctrl_f, R.string.keyboard_shortcut_search)
            shortcutItem(R.string.keyboard_key_ctrl_s, R.string.keyboard_shortcut_share)
            shortcutItem(R.string.keyboard_key_ctrl_i, R.string.keyboard_shortcut_device_info)
            shortcutItem(R.string.keyboard_key_ctrl_g, R.string.keyboard_shortcut_about_app)
            shortcutItem(R.string.keyboard_key_ctrl_comma, R.string.keyboard_shortcut_settings)
            shortcutItem(R.string.keyboard_key_ctrl_c, R.string.keyboard_shortcut_copy)
            shortcutItem(R.string.keyboard_key_ctrl_v, R.string.keyboard_shortcut_paste)

            item {
                ListItem(
                    selected = false,
                    onClick = onDismiss,
                    headlineContent = {
                        Text(
                            text = stringResource(android.R.string.ok),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }
        }
    }
}

private fun LazyListScope.shortcutItem(
    @StringRes titleResId: Int,
    @StringRes descriptionResId: Int
) {
    item {
        ListItem(
            selected = false,
            onClick = {},
            enabled = false,
            headlineContent = { Text(stringResource(titleResId)) },
            supportingContent = { Text(stringResource(descriptionResId)) }
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvKeyboardShortcutsScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvKeyboardShortcutsScreenContent(onDismiss = {})
        }
    }
}