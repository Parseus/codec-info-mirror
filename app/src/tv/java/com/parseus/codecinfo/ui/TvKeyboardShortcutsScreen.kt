package com.parseus.codecinfo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding

private val TV_REMOTE_SHORTCUTS =
    listOf(
        R.string.remote_key_menu to R.string.keyboard_shortcut_settings,
        R.string.remote_key_info to R.string.keyboard_shortcut_device_info,
        R.string.remote_key_search to R.string.keyboard_shortcut_search,
        R.string.remote_key_guide_bookmark to R.string.keyboard_shortcut_about_app,
    )

@Composable
fun TvKeyboardShortcutsScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Text(
            text = stringResource(R.string.keyboard_shortcuts),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp).semantics { heading() },
        )

        LazyColumn(
            modifier = Modifier.weight(1f).testTag("KeyboardShortcutsList"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item(key = "remote_header", contentType = "header") {
                Text(
                    text = stringResource(R.string.remote_shortcuts),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
                )
            }
            TV_REMOTE_SHORTCUTS.forEach { shortcut ->
                shortcutItem(shortcut.first, shortcut.second)
            }

            item(key = "keyboard_header", contentType = "header") {
                Text(
                    text = stringResource(R.string.keyboard_shortcuts),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier.padding(top = 16.dp, bottom = 8.dp).semantics { heading() },
                )
            }
            COMMON_KEYBOARD_SHORTCUTS.forEach { shortcut ->
                shortcutItem(shortcut.keyLabelResId, shortcut.descriptionResId)
            }

            item(key = "ok") {
                ListItem(
                    selected = false,
                    onClick = onDismiss,
                    scale = ListItemScale.None,
                    headlineContent = {
                        Text(
                            text = stringResource(android.R.string.ok),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }
        }
    }
}

private fun LazyListScope.shortcutItem(
    @StringRes titleResId: Int,
    @StringRes descriptionResId: Int,
) {
    item(key = "shortcut_${titleResId}_$descriptionResId", contentType = "shortcut") {
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()
        Surface(
            modifier =
                Modifier.fillMaxWidth()
                    .focusable(interactionSource = interactionSource)
                    .semantics(mergeDescendants = true) {},
            shape = MaterialTheme.shapes.medium,
            colors =
                SurfaceDefaults.colors(
                    containerColor =
                        if (isFocused) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        } else {
                            Color.Transparent
                        },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            border =
                if (isFocused) {
                    Border(
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        shape = MaterialTheme.shapes.medium,
                    )
                } else {
                    Border.None
                },
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = stringResource(titleResId),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(descriptionResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvKeyboardShortcutsScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvKeyboardShortcutsScreen(onDismiss = {})
        }
    }
}
