package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding

@Composable
fun TvDeviceInfoScreen(
    properties: ObjectList<DetailsProperty>,
    onCopyValue: (DetailsProperty) -> Unit,
    onCopyFull: (DetailsProperty) -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.device_info),
                modifier = Modifier.weight(1f).semantics { heading() },
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
            )
            IconButton(onClick = onShareClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.action_share),
                )
            }
        }

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().focusRestorer().testTag("DeviceInfoList"),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalItemSpacing = 8.dp,
        ) {
            items(
                count = properties.size,
                key = { index -> properties[index].id },
                contentType = { "device_info" },
            ) { index ->
                val property = properties[index]
                val onCopyValueRef = remember(property, onCopyValue) { { onCopyValue(property) } }
                val onCopyFullRef = remember(property, onCopyFull) { { onCopyFull(property) } }
                TvDeviceInfoItem(
                    property = property,
                    onCopyValue = onCopyValueRef,
                    onCopyFull = onCopyFullRef,
                )
            }
        }
    }
}

@Composable
private fun TvDeviceInfoItem(
    property: DetailsProperty,
    onCopyValue: () -> Unit,
    onCopyFull: () -> Unit,
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val headlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface
        else MaterialTheme.colorScheme.secondary
    val supportingColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.onSurfaceVariant

    val resources = LocalResources.current
    val contentDesc =
        remember(property, resources) {
            if (property.name.isNotEmpty()) {
                resources.getString(
                    R.string.details_row_content_description,
                    property.name,
                    property.value,
                )
            } else {
                property.value
            }
        }

    Box(
        modifier =
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                role = Role.Button
            }
    ) {
        ListItem(
            selected = false,
            onClick = { showMenu = true },
            onLongClick = { showMenu = true },
            scale = ListItemScale.None,
            interactionSource = interactionSource,
            headlineContent = {
                if (property.name.isNotEmpty()) {
                    Text(
                        text = property.name,
                        color = headlineColor,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            },
            supportingContent = {
                Text(
                    text = property.value,
                    color = supportingColor,
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
        )

        if (showMenu) {
            val actions =
                remember(onCopyValue, onCopyFull) {
                    listOf(
                        MenuAction(
                            label = R.string.context_menu_copy_property_value,
                            icon = R.drawable.ic_copy,
                            onClick = onCopyValue,
                        ),
                        MenuAction(
                            label = R.string.context_menu_copy_property_full,
                            icon = R.drawable.ic_copy_all,
                            onClick = onCopyFull,
                        ),
                    )
                }
            ItemActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                actions = actions,
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvDeviceInfoScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvDeviceInfoScreen(
                properties =
                    objectListOf(
                        DetailsProperty(1, "Model", "Pixel 8a"),
                        DetailsProperty(2, "Manufacturer", "Google"),
                        DetailsProperty(3, "OS Version", "14"),
                    ),
                onCopyValue = {},
                onCopyFull = {},
                onShareClick = {},
            )
        }
    }
}
