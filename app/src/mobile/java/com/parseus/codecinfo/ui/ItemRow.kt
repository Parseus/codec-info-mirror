package com.parseus.codecinfo.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.res.Resources
import android.os.Build
import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.withCodecInfoMono
import com.parseus.codecinfo.utils.canShowMultipleWindows
import com.parseus.codecinfo.utils.createNewWindowPendingIntent
import com.parseus.codecinfo.utils.getHighlightedText
import com.parseus.codecinfo.utils.openNewWindow
import java.util.UUID

private val DRAG_PILL_MAX_WIDTH = 280.dp
private val DRAG_PILL_HORIZONTAL_PADDING = 16.dp
private val DRAG_PILL_VERTICAL_PADDING = 10.dp
private val DRAG_PILL_CORNER_RADIUS = 16.dp
private val DRAG_PILL_BORDER_WIDTH = 1.dp

@Immutable
data class CodecRowResources(
    val showActionsLabel: String,
    val copyNameLabel: String,
    val copyDetailsLabel: String,
    val shareLabel: String,
    val openInNewWindowLabel: String,
    val warningTooltipTitle: String,
    val warningTooltipDescription: String,
    val hwTooltipTitle: String,
    val hwTooltipDescription: String,
    val canShowMultipleWindows: Boolean,
)

@Composable
fun rememberCodecRowResources(
    resources: Resources = LocalResources.current,
    activity: Activity? = LocalActivity.current,
): CodecRowResources {
    val canShowMultipleWindows = activity?.canShowMultipleWindows() == true
    return remember(resources, canShowMultipleWindows) {
        CodecRowResources(
            showActionsLabel = resources.getString(R.string.action_show_actions),
            copyNameLabel = resources.getString(R.string.context_menu_copy_codec_name),
            copyDetailsLabel = resources.getString(R.string.context_menu_copy_codec_details),
            shareLabel = resources.getString(R.string.action_share),
            openInNewWindowLabel = resources.getString(R.string.context_menu_open_in_new_window),
            warningTooltipTitle = resources.getString(R.string.known_issue_detected),
            warningTooltipDescription =
                resources.getString(R.string.tooltip_known_issue_description),
            hwTooltipTitle = resources.getString(R.string.hardware_acceleration),
            hwTooltipDescription =
                resources.getString(R.string.tooltip_hw_acceleration_description),
            canShowMultipleWindows = canShowMultipleWindows,
        )
    }
}

@Immutable
data class DrmRowResources(
    val showActionsLabel: String,
    val copyNameLabel: String,
    val copyDetailsLabel: String,
    val shareLabel: String,
    val openInNewWindowLabel: String,
    val drmCategoryLabel: String,
    val canShowMultipleWindows: Boolean,
)

@Composable
fun rememberDrmRowResources(
    resources: Resources = LocalResources.current,
    activity: Activity? = LocalActivity.current,
): DrmRowResources {
    val canShowMultipleWindows = activity?.canShowMultipleWindows() == true
    return remember(resources, canShowMultipleWindows) {
        DrmRowResources(
            showActionsLabel = resources.getString(R.string.action_show_actions),
            copyNameLabel = resources.getString(R.string.context_menu_copy_drm_name),
            copyDetailsLabel = resources.getString(R.string.context_menu_copy_drm_details),
            shareLabel = resources.getString(R.string.action_share),
            openInNewWindowLabel = resources.getString(R.string.context_menu_open_in_new_window),
            drmCategoryLabel = resources.getString(R.string.category_drm),
            canShowMultipleWindows = canShowMultipleWindows,
        )
    }
}

@Composable
fun CodecItem(
    codec: CodecSimpleInfo,
    showHwIcon: Boolean,
    isTwoPane: Boolean,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    isSelected: Boolean = false,
    isSelectedProvider: (() -> Boolean)? = null,
    isActiveDetailProvider: (() -> Boolean)? = null,
    searchQuery: String = "",
    warningPainter: Painter? = null,
    hardwarePainter: Painter? = null,
    chevronPainter: Painter? = null,
    textMeasurer: TextMeasurer = rememberTextMeasurer(cacheSize = 0),
    resources: Resources = LocalResources.current,
    activity: Activity? = LocalActivity.current,
    rowResources: CodecRowResources = rememberCodecRowResources(resources, activity),
) {
    var showMenu by remember { mutableStateOf(false) }
    var menuAnchorOffset by remember { mutableStateOf<IntOffset?>(null) }

    val isRowSelected =
        if (isSelectedProvider != null) {
            val selected by
                remember(isSelectedProvider) { computedStateOf { isSelectedProvider() } }
            selected
        } else {
            isSelected
        }
    val primaryColor = MaterialTheme.colorScheme.primary
    val overlineColor =
        if (isRowSelected) MaterialTheme.colorScheme.onSecondaryContainer else primaryColor
    val highlightColor =
        if (isRowSelected) MaterialTheme.colorScheme.onSecondaryContainer else primaryColor
    val hasSearchQuery = searchQuery.isNotBlank()
    val highlightedId =
        remember(codec.codecId, searchQuery, highlightColor) {
            if (hasSearchQuery) getHighlightedText(codec.codecId, searchQuery, highlightColor)
            else null
        }
    val highlightedName =
        remember(codec.codecName, searchQuery, highlightColor) {
            if (hasSearchQuery) getHighlightedText(codec.codecName, searchQuery, highlightColor)
            else null
        }

    val selection = LocalExportSelection.current
    val onOpenInNewWindow: (() -> Unit)? =
        if (rowResources.canShowMultipleWindows && activity != null) {
            { activity.openNewWindow(codec) }
        } else {
            null
        }
    val dragContainerColor = MaterialTheme.colorScheme.secondaryContainer
    val dragContentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val dragBorderColor = MaterialTheme.colorScheme.outlineVariant
    val dragTextStyle = MaterialTheme.typography.titleMedium

    val rowModifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = buildCodecRowContentDescription(resources, codec, showHwIcon)
                if (!isTwoPane) {
                    role = Role.Button
                }
                customActions =
                    listOfNotNull(
                        CustomAccessibilityAction(rowResources.copyNameLabel) {
                            onCopyName()
                            true
                        },
                        CustomAccessibilityAction(rowResources.copyDetailsLabel) {
                            onCopyDetails()
                            true
                        },
                        CustomAccessibilityAction(rowResources.shareLabel) {
                            onShare()
                            true
                        },
                        onOpenInNewWindow?.let { openInNewWindow ->
                            CustomAccessibilityAction(rowResources.openInNewWindowLabel) {
                                openInNewWindow()
                                true
                            }
                        },
                    )
            }
            .onSecondaryClick { offset ->
                menuAnchorOffset = offset.round()
                showMenu = true
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .dragAndDropSource(
                drawDragDecoration = {
                    drawItemDragDecoration(
                        label =
                            selection?.dragGroup(codec)?.let {
                                resources.getQuantityString(
                                    R.plurals.export_selection,
                                    it.size,
                                    it.size,
                                )
                            } ?: codec.codecName,
                        textMeasurer = textMeasurer,
                        textStyle = dragTextStyle,
                        containerColor = dragContainerColor,
                        contentColor = dragContentColor,
                        borderColor = dragBorderColor,
                    )
                },
                transferData = { _ ->
                    createItemDragTransferData(codec, codec.codecId, activity, selection)
                },
            )

    val trailingChevron: (@Composable () -> Unit)? =
        if (!isTwoPane) {
            {
                RowChevron(chevronPainter)
            }
        } else {
            null
        }

    Box {
        // Custom two-row content is used inside SegmentedListItem so codecName keeps maximum
        // horizontal width
        // instead of sharing width with the type badge or status icons.
        SelectableSegmentedRow(
            modifier = rowModifier,
            isTwoPane = isTwoPane,
            isSelected = isRowSelected,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = itemRowColors(),
            onClick = onClick,
            onLongClick = {
                menuAnchorOffset = null
                showMenu = true
            },
            onLongClickLabel = rowResources.showActionsLabel,
            trailingContent = trailingChevron,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    HighlightableText(
                        text = codec.codecId,
                        highlightedText = highlightedId,
                        color = overlineColor,
                        style = MaterialTheme.typography.labelSmall.withCodecInfoMono(),
                    )
                    CodecTypeBadge(
                        isEncoder = codec.isEncoder,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HighlightableText(
                        text = codec.codecName,
                        highlightedText = highlightedName,
                        color = LocalContentColor.current,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )

                    val showWarningIcon = codec.hasKnownProblem
                    val showHardwareIcon = showHwIcon && codec.isHardwareAccelereated
                    if (showWarningIcon || showHardwareIcon) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            if (showWarningIcon) {
                                StatusIconWithTooltip(
                                    painter =
                                        warningPainter ?: painterResource(R.drawable.ic_warning),
                                    tint = MaterialTheme.colorScheme.error,
                                    tooltipTitle = rowResources.warningTooltipTitle,
                                    tooltipDescription = rowResources.warningTooltipDescription,
                                )
                            }
                            if (showHardwareIcon) {
                                StatusIconWithTooltip(
                                    painter =
                                        hardwarePainter ?: painterResource(R.drawable.ic_hardware),
                                    tint =
                                        if (isRowSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    tooltipTitle = rowResources.hwTooltipTitle,
                                    tooltipDescription = rowResources.hwTooltipDescription,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showMenu) {
            AnchoredItemActionMenu(
                anchorOffset = menuAnchorOffset,
                isDrm = false,
                showShortcutHints = isActiveDetailProvider?.invoke() == true,
                onDismissRequest = { showMenu = false },
                onCopyName = {
                    onCopyName()
                    showMenu = false
                },
                onCopyDetails = {
                    onCopyDetails()
                    showMenu = false
                },
                onShare = {
                    onShare()
                    showMenu = false
                },
                onOpenInNewWindow =
                    onOpenInNewWindow?.let { openInNewWindow ->
                        {
                            openInNewWindow()
                            showMenu = false
                        }
                    },
            )
        }
    }
}

@Composable
fun DrmItem(
    drm: DrmSimpleInfo,
    isTwoPane: Boolean,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    isSelected: Boolean = false,
    isSelectedProvider: (() -> Boolean)? = null,
    isActiveDetailProvider: (() -> Boolean)? = null,
    searchQuery: String = "",
    chevronPainter: Painter? = null,
    textMeasurer: TextMeasurer = rememberTextMeasurer(cacheSize = 0),
    resources: Resources = LocalResources.current,
    activity: Activity? = LocalActivity.current,
    rowResources: DrmRowResources = rememberDrmRowResources(resources, activity),
) {
    var showMenu by remember { mutableStateOf(false) }
    var menuAnchorOffset by remember { mutableStateOf<IntOffset?>(null) }

    val isRowSelected =
        if (isSelectedProvider != null) {
            val selected by
                remember(isSelectedProvider) { computedStateOf { isSelectedProvider() } }
            selected
        } else {
            isSelected
        }
    val primaryColor = MaterialTheme.colorScheme.primary
    val overlineColor =
        if (isRowSelected) MaterialTheme.colorScheme.onSecondaryContainer else primaryColor
    val highlightColor =
        if (isRowSelected) MaterialTheme.colorScheme.onSecondaryContainer else primaryColor
    val highlightedName =
        remember(drm.drmName, searchQuery, highlightColor) {
            if (searchQuery.isNotBlank())
                getHighlightedText(drm.drmName, searchQuery, highlightColor)
            else null
        }

    val selection = LocalExportSelection.current
    val onOpenInNewWindow: (() -> Unit)? =
        if (rowResources.canShowMultipleWindows && activity != null) {
            { activity.openNewWindow(drm) }
        } else {
            null
        }
    val dragContainerColor = MaterialTheme.colorScheme.secondaryContainer
    val dragContentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val dragBorderColor = MaterialTheme.colorScheme.outlineVariant
    val dragTextStyle = MaterialTheme.typography.titleMedium

    val rowModifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription =
                    resources.getString(R.string.drm_row_content_description, drm.drmName)
                if (!isTwoPane) {
                    role = Role.Button
                }
                customActions =
                    listOfNotNull(
                        CustomAccessibilityAction(rowResources.copyNameLabel) {
                            onCopyName()
                            true
                        },
                        CustomAccessibilityAction(rowResources.copyDetailsLabel) {
                            onCopyDetails()
                            true
                        },
                        CustomAccessibilityAction(rowResources.shareLabel) {
                            onShare()
                            true
                        },
                        onOpenInNewWindow?.let { openInNewWindow ->
                            CustomAccessibilityAction(rowResources.openInNewWindowLabel) {
                                openInNewWindow()
                                true
                            }
                        },
                    )
            }
            .onSecondaryClick { offset ->
                menuAnchorOffset = offset.round()
                showMenu = true
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .dragAndDropSource(
                drawDragDecoration = {
                    drawItemDragDecoration(
                        label =
                            selection?.dragGroup(drm)?.let {
                                resources.getQuantityString(
                                    R.plurals.export_selection,
                                    it.size,
                                    it.size,
                                )
                            } ?: drm.drmName,
                        textMeasurer = textMeasurer,
                        textStyle = dragTextStyle,
                        containerColor = dragContainerColor,
                        contentColor = dragContentColor,
                        borderColor = dragBorderColor,
                    )
                },
                transferData = { _ ->
                    createItemDragTransferData(
                        drm,
                        rowResources.drmCategoryLabel,
                        activity,
                        selection,
                    )
                },
            )

    val trailingChevron: (@Composable () -> Unit)? =
        if (!isTwoPane) {
            {
                RowChevron(chevronPainter)
            }
        } else {
            null
        }

    Box {
        SelectableSegmentedRow(
            modifier = rowModifier,
            isTwoPane = isTwoPane,
            isSelected = isRowSelected,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = itemRowColors(),
            onClick = onClick,
            onLongClick = {
                menuAnchorOffset = null
                showMenu = true
            },
            onLongClickLabel = rowResources.showActionsLabel,
            overlineContent = {
                Text(
                    text = rowResources.drmCategoryLabel,
                    style = MaterialTheme.typography.labelSmall.withCodecInfoMono(),
                    color = overlineColor,
                )
            },
            trailingContent = trailingChevron,
        ) {
            HighlightableText(
                text = drm.drmName,
                highlightedText = highlightedName,
                color = LocalContentColor.current,
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (showMenu) {
            AnchoredItemActionMenu(
                anchorOffset = menuAnchorOffset,
                isDrm = true,
                showShortcutHints = isActiveDetailProvider?.invoke() == true,
                onDismissRequest = { showMenu = false },
                onCopyName = {
                    onCopyName()
                    showMenu = false
                },
                onCopyDetails = {
                    onCopyDetails()
                    showMenu = false
                },
                onShare = {
                    onShare()
                    showMenu = false
                },
                onOpenInNewWindow =
                    onOpenInNewWindow?.let { openInNewWindow ->
                        {
                            openInNewWindow()
                            showMenu = false
                        }
                    },
            )
        }
    }
}

@Composable
private fun SelectableSegmentedRow(
    isTwoPane: Boolean,
    isSelected: Boolean,
    shapes: ListItemShapes,
    colors: ListItemColors,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLongClickLabel: String,
    modifier: Modifier = Modifier,
    overlineContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (isTwoPane || isSelected) {
        SegmentedListItem(
            selected = isSelected,
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            overlineContent = overlineContent,
            trailingContent = trailingContent,
            verticalAlignment = Alignment.CenterVertically,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            colors = colors,
            content = content,
        )
    } else {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            overlineContent = overlineContent,
            trailingContent = trailingContent,
            verticalAlignment = Alignment.CenterVertically,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            colors = colors,
            content = content,
        )
    }
}

@Composable
private fun itemRowColors(): ListItemColors =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    )

@Composable
private fun HighlightableText(
    text: String,
    highlightedText: AnnotatedString?,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    if (highlightedText != null) {
        Text(
            text = highlightedText,
            color = color,
            style = style,
            modifier = modifier,
        )
    } else {
        Text(
            text = text,
            color = color,
            style = style,
            modifier = modifier,
        )
    }
}

@Composable
private fun CodecTypeBadge(
    isEncoder: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor =
        if (isEncoder) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    val contentColor =
        if (isEncoder) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val border =
        if (isEncoder) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        border = border,
    ) {
        Text(
            text = stringResource(if (isEncoder) R.string.encoder else R.string.decoder),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun StatusIconWithTooltip(
    painter: Painter,
    tint: Color,
    tooltipTitle: String,
    tooltipDescription: String,
    modifier: Modifier = Modifier,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(
                title = { Text(text = tooltipTitle) },
                caretShape = TooltipDefaults.caretShape(),
            ) {
                Text(text = tooltipDescription)
            }
        },
        state = rememberTooltipState(isPersistent = false),
    ) {
        Icon(
            painter = painter,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(20.dp),
        )
    }
}

@Composable
private fun RowChevron(chevronPainter: Painter?) {
    Icon(
        painter = chevronPainter ?: painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun BoxScope.AnchoredItemActionMenu(
    anchorOffset: IntOffset?,
    isDrm: Boolean,
    showShortcutHints: Boolean,
    onDismissRequest: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit,
    onOpenInNewWindow: (() -> Unit)? = null,
) {
    if (anchorOffset != null) {
        Box(modifier = Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset { anchorOffset }) {
            ItemActionMenu(
                expanded = true,
                isDrm = isDrm,
                showShortcutHints = showShortcutHints,
                onDismissRequest = onDismissRequest,
                onCopyName = onCopyName,
                onCopyDetails = onCopyDetails,
                onShare = onShare,
                onOpenInNewWindow = onOpenInNewWindow,
            )
        }
    } else {
        ItemActionMenu(
            expanded = true,
            isDrm = isDrm,
            showShortcutHints = showShortcutHints,
            onDismissRequest = onDismissRequest,
            onCopyName = onCopyName,
            onCopyDetails = onCopyDetails,
            onShare = onShare,
            onOpenInNewWindow = onOpenInNewWindow,
        )
    }
}

internal fun Modifier.onSecondaryClick(onClick: (Offset) -> Unit): Modifier =
    pointerInput(onClick) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                    val position = event.changes.firstOrNull()?.position ?: Offset.Zero
                    event.changes.forEach { it.consume() }
                    onClick(position)
                }
            }
        }
    }

private fun DrawScope.drawItemDragDecoration(
    label: String,
    textMeasurer: TextMeasurer,
    textStyle: TextStyle,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
) {
    if (size.width <= 0f || size.height <= 0f) return

    val horizontalPaddingPx = DRAG_PILL_HORIZONTAL_PADDING.toPx()
    val verticalPaddingPx = DRAG_PILL_VERTICAL_PADDING.toPx()
    val maxPillWidthPx = minOf(size.width, DRAG_PILL_MAX_WIDTH.toPx())
    val maxTextWidthPx = (maxPillWidthPx - horizontalPaddingPx * 2).toInt().coerceAtLeast(1)
    val textLayout =
        textMeasurer.measure(
            text = label,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = maxTextWidthPx),
        )
    val pillWidth = (textLayout.size.width + horizontalPaddingPx * 2).coerceAtMost(size.width)
    val pillHeight = (textLayout.size.height + verticalPaddingPx * 2).coerceAtMost(size.height)
    val pillTopLeft = Offset((size.width - pillWidth) / 2, (size.height - pillHeight) / 2)
    val pillSize = Size(pillWidth, pillHeight)
    val cornerRadius = CornerRadius(DRAG_PILL_CORNER_RADIUS.toPx())
    val strokeWidthPx = DRAG_PILL_BORDER_WIDTH.toPx()
    val halfStroke = strokeWidthPx / 2

    drawRoundRect(
        color = containerColor,
        topLeft = pillTopLeft,
        size = pillSize,
        cornerRadius = cornerRadius,
    )
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(pillTopLeft.x + halfStroke, pillTopLeft.y + halfStroke),
        size =
            Size(
                (pillWidth - strokeWidthPx).coerceAtLeast(0f),
                (pillHeight - strokeWidthPx).coerceAtLeast(0f),
            ),
        cornerRadius = cornerRadius,
        style = Stroke(width = strokeWidthPx),
    )
    drawText(
        textLayoutResult = textLayout,
        color = contentColor,
        topLeft =
            Offset(
                pillTopLeft.x + (pillWidth - textLayout.size.width) / 2,
                pillTopLeft.y + (pillHeight - textLayout.size.height) / 2,
            ),
    )
}

private fun ExportSelection.dragGroup(item: SimpleInfo): Set<SimpleInfo>? = items.takeIf {
    it.size > 1 && item in it
}

internal fun createItemDragTransferData(
    item: SimpleInfo,
    label: String,
    activity: Activity?,
    selection: ExportSelection?,
): DragAndDropTransferData {
    selection?.dragGroup(item)?.let { group ->
        val entries = group.iterator()
        val clip = ClipData.newPlainText(label, entries.next().displayName)
        for (entry in entries) {
            clip.addItem(ClipData.Item(entry.displayName))
        }
        return DragAndDropTransferData(
            clipData = clip,
            localState = group.toList(),
            flags = View.DRAG_FLAG_GLOBAL,
        )
    }

    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM &&
            activity?.canShowMultipleWindows() == true
    ) {
        val pendingIntent = activity.createNewWindowPendingIntent(item)
        val clipItem =
            ClipData.Item.Builder()
                .setText(item.displayName)
                .setIntentSender(pendingIntent.intentSender)
                .build()
        val clipData =
            ClipData(
                label,
                arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN, ClipDescription.MIMETYPE_TEXT_INTENT),
                clipItem,
            )
        return DragAndDropTransferData(
            clipData = clipData,
            localState = item,
            flags = View.DRAG_FLAG_GLOBAL or View.DRAG_FLAG_START_INTENT_SENDER_ON_UNHANDLED_DRAG,
        )
    }

    return DragAndDropTransferData(
        clipData = ClipData.newPlainText(label, item.displayName),
        localState = item,
        flags = View.DRAG_FLAG_GLOBAL,
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CodecItemListPreview() {
    CodecInfoTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                CodecItem(
                    codec =
                        CodecSimpleInfo(
                            id = 1L,
                            codecId = "video/hevc",
                            codecName = "c2.android.hevc.encoder",
                            isAudio = false,
                            isEncoder = true,
                            isHardwareAccelereated = true,
                            hasKnownProblem = true,
                        ),
                    showHwIcon = true,
                    isTwoPane = false,
                    index = 0,
                    count = 2,
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
                CodecItem(
                    codec =
                        CodecSimpleInfo(
                            id = 2L,
                            codecId = "video/av01",
                            codecName = "c2.qti.av1.decoder.low_latency.secure",
                            isAudio = false,
                            isEncoder = false,
                            isHardwareAccelereated = true,
                            hasKnownProblem = false,
                        ),
                    showHwIcon = true,
                    isTwoPane = false,
                    index = 1,
                    count = 2,
                    searchQuery = "av1",
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CodecItemTwoPaneSelectedPreview() {
    CodecInfoTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                CodecItem(
                    codec =
                        CodecSimpleInfo(
                            id = 1L,
                            codecId = "video/hevc",
                            codecName = "c2.android.hevc.encoder",
                            isAudio = false,
                            isEncoder = true,
                            isHardwareAccelereated = true,
                            hasKnownProblem = false,
                        ),
                    showHwIcon = true,
                    isTwoPane = true,
                    isSelected = true,
                    index = 0,
                    count = 2,
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
                CodecItem(
                    codec =
                        CodecSimpleInfo(
                            id = 2L,
                            codecId = "audio/mp4a-latm",
                            codecName = "c2.android.aac.decoder",
                            isAudio = true,
                            isEncoder = false,
                            isHardwareAccelereated = false,
                            hasKnownProblem = false,
                        ),
                    showHwIcon = true,
                    isTwoPane = true,
                    isSelected = false,
                    index = 1,
                    count = 2,
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DrmItemListPreview() {
    CodecInfoTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                DrmItem(
                    drm =
                        DrmSimpleInfo(
                            id = 0L,
                            drmName = "Widevine",
                            drmUuid = UUID.randomUUID(),
                        ),
                    isTwoPane = false,
                    index = 0,
                    count = 2,
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
                DrmItem(
                    drm =
                        DrmSimpleInfo(
                            id = 1L,
                            drmName = "ClearKey",
                            drmUuid = UUID.randomUUID(),
                        ),
                    isTwoPane = true,
                    isSelected = true,
                    index = 1,
                    count = 2,
                    searchQuery = "Clear",
                    onClick = {},
                    onCopyName = {},
                    onCopyDetails = {},
                    onShare = {},
                )
            }
        }
    }
}
