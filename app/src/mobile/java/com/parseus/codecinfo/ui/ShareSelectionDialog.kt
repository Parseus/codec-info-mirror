package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
            list.add(
                ShareOption(
                    optionIndex = 2,
                    textResId = if (isDrmTab) R.string.drm_details_selected else R.string.codec_details_selected,
                    iconResId = R.drawable.ic_hardware
                )
            )
        }
        list
    }

    Surface(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp),
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = stringResource(R.string.choose_share),
                style = MaterialTheme.typography.headlineSmall,
                color = AlertDialogDefaults.titleContentColor,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(16.dp))
            options.forEach { option ->
                val optionLabel = stringResource(option.textResId)
                ListItem(
                    onClick = {
                        onOptionSelected(option.optionIndex)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            onClick(label = optionLabel, action = null)
                        },
                    leadingContent = {
                        Icon(
                            painter = painterResource(option.iconResId),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = AlertDialogDefaults.containerColor)
                ) {
                    Text(
                        text = optionLabel,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        }
    }
}
