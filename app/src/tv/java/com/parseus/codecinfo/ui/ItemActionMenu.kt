package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

data class MenuAction(
    @StringRes val label: Int = -1,
    val labelString: String? = null,
    @DrawableRes val icon: Int,
    val onClick: () -> Unit
)

@Composable
fun ItemActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    actions: List<MenuAction>
) {
    if (expanded) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            text = {
                Column {
                    actions.forEach { action ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()

                        val contentColor = if (isFocused) {
                            MaterialTheme.colorScheme.inverseOnSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        ListItem(
                            selected = false,
                            onClick = {
                                action.onClick()
                                onDismissRequest()
                            },
                            headlineContent = {
                                val text = when {
                                    action.label != -1 -> stringResource(action.label)
                                    action.labelString != null -> action.labelString
                                    else -> ""
                                }
                                Text(
                                    text = text,
                                    color = contentColor
                                )
                            },
                            leadingContent = {
                                Icon(
                                    painter = painterResource(action.icon),
                                    contentDescription = null,
                                    tint = contentColor
                                )
                            },
                            interactionSource = interactionSource
                        )
                    }
                }
            },
            confirmButton = {},
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}