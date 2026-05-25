package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.parseus.codecinfo.R

private data class ShareOption(
    val optionIndex: Int,
    @StringRes val textResId: Int,
    @DrawableRes val iconResId: Int
)

@Composable
fun ShareSelectionDialog(
    isDrmTab: Boolean,
    hasSelectedItem: Boolean,
    onDismiss: () -> Unit,
    onOptionSelected: (Int) -> Unit
) {
    val options = remember(isDrmTab, hasSelectedItem) {
        val list = mutableListOf(
            ShareOption(
                optionIndex = 0,
                textResId = if (isDrmTab) R.string.drm_list else R.string.codec_list,
                iconResId = R.drawable.ic_sort
            ),
            ShareOption(
                optionIndex = 1,
                textResId = R.string.codec_drm_all_info,
                iconResId = R.drawable.ic_info
            )
        )
        if (hasSelectedItem) {
            list.add(ShareOption(
                optionIndex = 2,
                textResId = if (isDrmTab) R.string.drm_details_selected else R.string.codec_details_selected,
                iconResId = R.drawable.ic_hardware
            )
            )
        }
        list
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.choose_share),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                options.forEach { option ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(option.textResId),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(option.iconResId),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                onClickLabel = stringResource(option.textResId),
                                role = Role.Button
                            ) {
                                onOptionSelected(option.optionIndex)
                                onDismiss()
                            }
                            .semantics { role = Role.Button },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
                    )
                }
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