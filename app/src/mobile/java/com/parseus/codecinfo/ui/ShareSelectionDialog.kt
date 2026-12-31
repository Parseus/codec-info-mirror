package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.utils.getScopeShortLabel

private data class ShareScopeOption(
    val scope: ExportScope,
    @param:StringRes val textResId: Int,
    @param:DrawableRes val iconResId: Int,
)

@Composable
fun ShareSelectionDialog(
    isDrmTab: Boolean,
    selectedItem: SimpleInfo?,
    selectedFormat: ExportFormat,
    isSafAvailable: Boolean,
    isPrintAvailable: Boolean,
    onFormatSelected: (ExportFormat) -> Unit,
    onActionSelected: (ExportRequest) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialScope: ExportScope? = null,
) {
    val context = LocalContext.current
    val options =
        remember(isDrmTab, selectedItem) {
            buildList {
                add(
                    ShareScopeOption(
                        scope = ExportScope.CurrentList(isDrm = isDrmTab),
                        textResId = if (isDrmTab) R.string.drm_list else R.string.codec_list,
                        iconResId = R.drawable.ic_sort,
                    )
                )
                add(
                    ShareScopeOption(
                        scope = ExportScope.AllInfo,
                        textResId = R.string.codec_drm_all_info,
                        iconResId = R.drawable.ic_info,
                    )
                )
                if (selectedItem != null) {
                    add(
                        ShareScopeOption(
                            scope = ExportScope.fromItem(selectedItem),
                            textResId =
                                if (selectedItem is DrmSimpleInfo) {
                                    R.string.drm_details_selected
                                } else {
                                    R.string.codec_details_selected
                                },
                            iconResId = R.drawable.ic_hardware,
                        )
                    )
                }
                add(
                    ShareScopeOption(
                        scope = ExportScope.DeviceInfo,
                        textResId = R.string.device_info,
                        iconResId = R.drawable.ic_device_info,
                    )
                )
            }
        }

    var activeScope by
        rememberSaveable(initialScope, isDrmTab, selectedItem) {
            mutableStateOf(
                initialScope
                    ?: selectedItem?.let { ExportScope.fromItem(it) }
                    ?: ExportScope.CurrentList(isDrm = isDrmTab)
            )
        }

    val scrollState = rememberScrollState()

    Surface(
        modifier =
            modifier
                .safeDrawingPadding()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalInteractiveScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(24.dp)
        ) {
            Text(
                text =
                    if (initialScope != null) {
                        getScopeShortLabel(context, initialScope)
                    } else {
                        stringResource(R.string.choose_share)
                    },
                style = MaterialTheme.typography.headlineSmall,
                color = AlertDialogDefaults.titleContentColor,
                modifier = Modifier.semantics { heading() },
            )

            if (initialScope == null) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    options.forEachIndexed { index, option ->
                        val optionLabel = stringResource(option.textResId)
                        val isSelected = activeScope == option.scope
                        SegmentedListItem(
                            onClick = { activeScope = option.scope },
                            shapes =
                                ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = options.size,
                                ),
                            modifier =
                                Modifier.fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                        onClick(label = optionLabel, action = null)
                                    },
                            leadingContent = {
                                Icon(
                                    painter = painterResource(option.iconResId),
                                    contentDescription = null,
                                    tint =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            },
                            colors =
                                ListItemDefaults.segmentedColors(
                                    containerColor =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                    contentColor =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                ),
                        ) {
                            Text(text = optionLabel)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.export_format_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExportFormat.entries.forEachIndexed { index, format ->
                    SegmentedButton(
                        selected = selectedFormat == format,
                        onClick = { onFormatSelected(format) },
                        shape =
                            SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ExportFormat.entries.size,
                            ),
                        label = { Text(text = stringResource(format.labelResId)) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isPrintAvailable) {
                    OutlinedButton(
                        onClick = {
                            onActionSelected(
                                ExportRequest(activeScope, selectedFormat, ExportAction.Print)
                            )
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_print),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.action_print))
                    }
                }
                if (isSafAvailable) {
                    OutlinedButton(
                        onClick = {
                            onActionSelected(
                                ExportRequest(activeScope, selectedFormat, ExportAction.SaveToFile)
                            )
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.action_save_to_file))
                    }
                }
                Button(
                    onClick = {
                        onActionSelected(
                            ExportRequest(activeScope, selectedFormat, ExportAction.Share)
                        )
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.action_share))
                }
                TextButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        }
    }
}
