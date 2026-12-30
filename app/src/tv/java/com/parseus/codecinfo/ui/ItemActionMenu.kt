package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text

@Immutable
data class MenuAction(
    @StringRes val label: Int = -1,
    val labelString: String? = null,
    @DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

@Composable
fun ItemActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    actions: List<MenuAction>,
    modifier: Modifier = Modifier,
) {
    if (expanded) {
        Dialog(onDismissRequest = onDismissRequest) {
            Surface(
                modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    SurfaceDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    actions.forEach { action ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()

                        val contentColor =
                            if (isFocused) {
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
                            scale = ListItemScale.None,
                            headlineContent = {
                                val text =
                                    when {
                                        action.label != -1 -> stringResource(action.label)
                                        action.labelString != null -> action.labelString
                                        else -> ""
                                    }
                                Text(
                                    text = text,
                                    color = contentColor,
                                )
                            },
                            leadingContent = {
                                Icon(
                                    painter = painterResource(action.icon),
                                    contentDescription = null,
                                    tint = contentColor,
                                )
                            },
                            interactionSource = interactionSource,
                        )
                    }
                }
            }
        }
    }
}
