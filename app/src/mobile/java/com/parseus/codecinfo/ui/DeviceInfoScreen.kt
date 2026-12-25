package com.parseus.codecinfo.ui

import android.content.ClipData
import android.view.View
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun DeviceInfoScreen(
    properties: ObjectList<DetailsProperty>,
    onShareClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSidePane: Boolean = false,
    onCopyPropertyValue: ((DetailsProperty) -> Unit)? = null,
    onCopyPropertyFull: ((DetailsProperty) -> Unit)? = null,
) {
    val listState = rememberLazyListState()

    Surface(
        modifier =
            if (isSidePane) {
                modifier.fillMaxSize()
            } else {
                modifier.fillMaxWidth().wrapContentHeight()
            },
        color =
            if (isSidePane) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                AlertDialogDefaults.containerColor
            },
        shape = if (isSidePane) RectangleShape else AlertDialogDefaults.shape,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.device_info),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TooltipIconButton(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.action_share),
                    onClick = onShareClick,
                )
                if (isSidePane) {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onCloseClick,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                state = listState,
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = isSidePane)
                        .verticalInteractiveScrollbar(listState),
                contentPadding =
                    PaddingValues(
                        top = 8.dp,
                        bottom = if (isSidePane) 16.dp else 8.dp,
                    ),
            ) {
                items(
                    count = properties.size,
                    key = { index -> properties[index].id },
                    contentType = { "device_info" },
                ) { index ->
                    val property = properties[index]
                    DeviceInfoItem(
                        property = property,
                        onCopyValue = onCopyPropertyValue?.let { { it(property) } },
                        onCopyFull = onCopyPropertyFull?.let { { it(property) } },
                    )
                }
            }

            if (!isSidePane) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Box(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    TextButton(
                        onClick = onCloseClick,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceInfoItem(
    property: DetailsProperty,
    modifier: Modifier = Modifier,
    onCopyValue: (() -> Unit)? = null,
    onCopyFull: (() -> Unit)? = null,
) {
    var showMenu by remember { mutableStateOf(false) }
    val hasCopyActions = onCopyValue != null && onCopyFull != null
    val fullText = remember(property) { property.toString() }
    val valueText = property.value
    val showActionsLabel = stringResource(R.string.action_show_actions)
    val copyValueLabel = stringResource(R.string.context_menu_copy_property_value)
    val copyFullLabel = stringResource(R.string.context_menu_copy_property_full)

    Box(modifier = modifier) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        if (hasCopyActions) {
                            customActions =
                                listOf(
                                    CustomAccessibilityAction(copyValueLabel) {
                                        onCopyValue()
                                        true
                                    },
                                    CustomAccessibilityAction(copyFullLabel) {
                                        onCopyFull()
                                        true
                                    },
                                )
                        }
                    }
                    .then(
                        if (hasCopyActions) {
                            Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = { showMenu = true },
                                    onLongClickLabel = showActionsLabel,
                                )
                                .onSecondaryClick { showMenu = true }
                        } else {
                            Modifier
                        }
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .dragAndDropSource { _ ->
                        DragAndDropTransferData(
                            clipData = ClipData.newPlainText(property.name, fullText),
                            flags = View.DRAG_FLAG_GLOBAL,
                        )
                    }
        ) {
            if (property.name.isNotEmpty()) {
                Text(
                    text = property.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        if (showMenu && hasCopyActions) {
            PropertyActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                onCopyValue = {
                    onCopyValue()
                    showMenu = false
                },
                onCopyFull = {
                    onCopyFull()
                    showMenu = false
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceInfoScreenPreview() {
    CodecInfoTheme {
        Surface {
            DeviceInfoScreen(
                properties =
                    objectListOf(
                        DetailsProperty(1, "Model", "Pixel 8a"),
                        DetailsProperty(2, "Manufacturer", "Google"),
                        DetailsProperty(3, "OS Version", "14"),
                    ),
                onShareClick = {},
                onCloseClick = {},
            )
        }
    }
}
