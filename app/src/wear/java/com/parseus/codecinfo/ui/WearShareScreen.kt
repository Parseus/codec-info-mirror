package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors

@Composable
fun WearShareScreen(
    scope: ExportScope?,
    selectedFormat: ExportFormat,
    isPhoneExportAvailable: Boolean,
    isShareAvailable: Boolean,
    isAmbientMode: Boolean,
    onCycleFormat: () -> Unit,
    onScopeSelected: (ExportScope) -> Unit,
    onActionSelected: (ExportScope, ExportAction) -> Unit,
    modifier: Modifier = Modifier,
    isExporting: Boolean = false,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val actionsEnabled = !isAmbientMode && !isExporting

    ScreenScaffold(scrollState = columnState) { paddingValues ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            userScrollEnabled = !isAmbientMode,
            modifier = modifier.fillMaxSize().testTag("ShareList"),
        ) {
            item(key = "header", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (scope == null) R.string.action_share
                                else R.string.wear_export_choose_action
                            ),
                        modifier = Modifier.semantics { heading() },
                        color =
                            if (isAmbientMode) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item(key = "format_selector", contentType = "format") {
                val formatLabel = stringResource(selectedFormat.labelResId)
                Button(
                    onClick = onCycleFormat,
                    enabled = actionsEnabled,
                    colors = ButtonDefaults.outlinedButtonColors(),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = actionsEnabled),
                    modifier =
                        Modifier.fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ButtonDefaults.minimumVerticalListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = {
                        Text(stringResource(R.string.wear_export_format_button, formatLabel))
                    },
                )
            }

            if (scope == null) {
                item(key = "scope_codec_list", contentType = "action") {
                    MoreActionButton(
                        action =
                            MoreAction(
                                ID_SHARE_CODEC_LIST,
                                R.string.codec_list,
                                R.drawable.ic_share,
                            ),
                        onClick = { onScopeSelected(ExportScope.CurrentList(isDrm = false)) },
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                        enabled = !isExporting,
                    )
                }
                item(key = "scope_drm_list", contentType = "action") {
                    MoreActionButton(
                        action =
                            MoreAction(
                                ID_SHARE_DRM_LIST,
                                R.string.drm_list,
                                R.drawable.ic_share,
                            ),
                        onClick = { onScopeSelected(ExportScope.CurrentList(isDrm = true)) },
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                        enabled = !isExporting,
                    )
                }
                item(key = "scope_all_info", contentType = "action") {
                    MoreActionButton(
                        action =
                            MoreAction(
                                ID_SHARE_ALL_INFO,
                                R.string.codec_drm_all_info,
                                R.drawable.ic_share,
                            ),
                        onClick = { onScopeSelected(ExportScope.AllInfo) },
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                        enabled = !isExporting,
                    )
                }
            } else {
                if (isPhoneExportAvailable) {
                    item(key = "action_send_to_phone", contentType = "action") {
                        Button(
                            onClick = { onActionSelected(scope, ExportAction.SendToPhone) },
                            enabled = actionsEnabled,
                            colors = wearButtonColors(isAmbientMode),
                            border = wearButtonBorder(isAmbientMode, enabled = actionsEnabled),
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        ButtonDefaults.minimumVerticalListContentPadding
                                    ),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon =
                                if (!isAmbientMode) {
                                    {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_send_to_phone),
                                            contentDescription = null,
                                        )
                                    }
                                } else {
                                    null
                                },
                            label = {
                                Text(stringResource(R.string.action_send_to_phone))
                            },
                        )
                    }
                }
                if (isShareAvailable || !isPhoneExportAvailable) {
                    item(key = "action_share_local", contentType = "action") {
                        MoreActionButton(
                            action =
                                MoreAction(
                                    ID_SHARE_LOCAL,
                                    R.string.action_share,
                                    R.drawable.ic_share,
                                ),
                            onClick = { onActionSelected(scope, ExportAction.Share) },
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode,
                            enabled = !isExporting,
                        )
                    }
                }
            }
        }
    }
}

private const val ID_SHARE_CODEC_LIST = 1
private const val ID_SHARE_DRM_LIST = 2
private const val ID_SHARE_ALL_INFO = 3
private const val ID_SHARE_LOCAL = 4

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearShareScreenPreview() {
    CodecInfoTheme {
        WearShareScreen(
            scope = null,
            selectedFormat = ExportFormat.TXT,
            isPhoneExportAvailable = true,
            isShareAvailable = true,
            isAmbientMode = false,
            onCycleFormat = {},
            onScopeSelected = {},
            onActionSelected = { _, _ -> },
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearShareScreenAmbientPreview() {
    CodecInfoTheme {
        WearShareScreen(
            scope = ExportScope.AllInfo,
            selectedFormat = ExportFormat.JSON,
            isPhoneExportAvailable = true,
            isShareAvailable = true,
            isAmbientMode = true,
            onCycleFormat = {},
            onScopeSelected = {},
            onActionSelected = { _, _ -> },
        )
    }
}
