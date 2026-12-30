package com.parseus.codecinfo.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportPayload
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.ToastCompat
import com.parseus.codecinfo.utils.buildExportFileName
import com.parseus.codecinfo.utils.buildExportPayload
import com.parseus.codecinfo.utils.buildShareIntent
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.createQrCode
import com.parseus.codecinfo.utils.createSafDocumentIntent
import com.parseus.codecinfo.utils.getScopeShortLabel
import com.parseus.codecinfo.utils.isSafCreateDocumentAvailable
import com.parseus.codecinfo.utils.isShareIntentAvailable
import com.parseus.codecinfo.utils.launchShareChooser
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.utils.writeContentToUri
import io.nayuki.qrcodegen.QrCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TvShareScreen(
    initialScope: ExportScope? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()

    val formatPref by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.exportFormat }
                    .distinctUntilChanged()
            }
            .collectAsStateWithLifecycle(
                initialValue =
                    remember(context) { context.settingsRepository.getSettingsSync().exportFormat }
            )
    val selectedFormat = ExportFormat.fromPrefValue(formatPref)

    val isSafAvailable by
        produceState(initialValue = false, context) {
            value = withContext(Dispatchers.IO) { context.isSafCreateDocumentAvailable() }
        }
    val isShareAvailable by
        produceState(initialValue = false, context, selectedFormat) {
            value =
                withContext(Dispatchers.IO) {
                    context.isShareIntentAvailable(selectedFormat.mimeType)
                }
        }

    var activeScope by
        rememberSaveable(initialScope) {
            mutableStateOf(initialScope ?: ExportScope.CodecAndDrmList)
        }
    val preparedExport by
        produceState<PreparedExport?>(initialValue = null, context, activeScope, selectedFormat) {
            value = null
            // All info is slow to gather and never fits in a QR code.
            if (activeScope != ExportScope.AllInfo) {
                val payload = buildExportPayload(context, activeScope, selectedFormat)
                val qrCode = createQrCode(payload.content)
                value = PreparedExport(activeScope, selectedFormat, payload, qrCode)
            }
        }
    val qrCode = preparedExport?.qrCode
    var showQrCode by rememberSaveable { mutableStateOf(false) }
    var pendingSafScope by rememberSaveable { mutableStateOf<ExportScope?>(null) }
    var pendingSafFormatPref by rememberSaveable { mutableStateOf<String?>(null) }

    suspend fun getOrBuildPayload(scope: ExportScope, format: ExportFormat): ExportPayload {
        val cached = preparedExport
        return if (cached != null && cached.scope == scope && cached.format == format) {
            cached.payload
        } else {
            buildExportPayload(context, scope, format)
        }
    }

    val createDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val scope = pendingSafScope
            val format = ExportFormat.fromPrefValue(pendingSafFormatPref)
            pendingSafScope = null
            pendingSafFormatPref = null

            val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
            if (uri == null || scope == null) return@rememberLauncherForActivityResult

            coroutineScope.launch {
                val payload = getOrBuildPayload(scope, format)
                val saved = writeContentToUri(context, uri, payload.content)
                val messageRes =
                    if (saved) R.string.export_saved_success else R.string.export_saved_error
                ToastCompat.makeText(context, messageRes, Toast.LENGTH_LONG).show()
                if (saved) onDismiss()
            }
        }

    val startSaveToFile: () -> Unit = save@{
        pendingSafScope = activeScope
        pendingSafFormatPref = selectedFormat.prefValue
        val fileName = buildExportFileName(activeScope, selectedFormat)
        try {
            createDocumentLauncher.launch(
                createSafDocumentIntent(fileName, selectedFormat.mimeType)
            )
        } catch (_: ActivityNotFoundException) {
            if (selectedFormat == ExportFormat.MARKDOWN) {
                try {
                    createDocumentLauncher.launch(
                        createSafDocumentIntent(fileName, ExportFormat.TXT.mimeType)
                    )
                    return@save
                } catch (_: ActivityNotFoundException) {}
            }
            pendingSafScope = null
            pendingSafFormatPref = null
            ToastCompat.makeText(context, R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
        }
    }

    val startShare: () -> Unit = {
        coroutineScope.launch {
            val payload = getOrBuildPayload(activeScope, selectedFormat)
            val shareIntent = buildShareIntent(context, payload)
            val launched =
                context.launchShareChooser(shareIntent, resources.getString(R.string.action_share))
            if (!launched) {
                ToastCompat.makeText(context, R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
            } else {
                onDismiss()
            }
        }
    }

    val startCopyToClipboard: () -> Unit = {
        coroutineScope.launch {
            val payload = getOrBuildPayload(activeScope, selectedFormat)
            context.copyToClipboard(resources.getString(R.string.app_name), payload.content)
            onDismiss()
        }
    }

    TvShareScreenContent(
        initialScope = initialScope,
        activeScope = activeScope,
        selectedFormat = selectedFormat,
        isSafAvailable = isSafAvailable,
        isShareAvailable = isShareAvailable,
        isQrCodeAvailable = qrCode != null,
        onFormatSelected = { format ->
            coroutineScope.launch {
                context.settingsRepository.setExportFormat(format.prefValue)
            }
        },
        onScopeSelected = { activeScope = it },
        onSaveToFile = startSaveToFile,
        onShare = startShare,
        onShowQrCode = { showQrCode = true },
        onCopyToClipboard = startCopyToClipboard,
        onCancel = onDismiss,
    )

    qrCode?.let { code ->
        if (showQrCode) {
            TvQrCodeDialog(
                qrCode = code,
                title = getScopeShortLabel(context, activeScope),
                onDismiss = { showQrCode = false },
            )
        }
    }
}

@Immutable
private data class PreparedExport(
    val scope: ExportScope,
    val format: ExportFormat,
    val payload: ExportPayload,
    val qrCode: QrCode?,
)

@Composable
fun TvShareScreenContent(
    modifier: Modifier = Modifier,
    initialScope: ExportScope? = null,
    activeScope: ExportScope = ExportScope.CodecAndDrmList,
    selectedFormat: ExportFormat = ExportFormat.TXT,
    isSafAvailable: Boolean = true,
    isShareAvailable: Boolean = true,
    isQrCodeAvailable: Boolean = true,
    onFormatSelected: (ExportFormat) -> Unit = {},
    onScopeSelected: (ExportScope) -> Unit = {},
    onSaveToFile: () -> Unit = {},
    onShare: () -> Unit = {},
    onShowQrCode: () -> Unit = {},
    onCopyToClipboard: () -> Unit = {},
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val headerTitle =
        if (initialScope != null) {
            getScopeShortLabel(context, initialScope)
        } else {
            stringResource(R.string.action_share)
        }

    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Row(
            modifier = Modifier.padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_share),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = headerTitle,
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        Row(
            modifier = Modifier.padding(bottom = 16.dp).selectableGroup().focusRestorer(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.export_format_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExportFormat.entries.forEach { format ->
                TvFilterChip(
                    selected = selectedFormat == format,
                    label = stringResource(format.labelResId),
                    onClick = { onFormatSelected(format) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().focusRestorer().testTag("ShareList"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (initialScope == null) {
                val scopeItems =
                    listOf(
                        ExportScope.CodecAndDrmList to R.string.codec_drm_list,
                        ExportScope.AllInfo to R.string.codec_drm_all_info,
                        ExportScope.DeviceInfo to R.string.device_info,
                    )
                items(
                    count = scopeItems.size,
                    key = { index -> "scope_$index" },
                ) { index ->
                    val (scope, labelRes) = scopeItems[index]
                    ListItem(
                        selected = activeScope == scope,
                        onClick = { onScopeSelected(scope) },
                        scale = ListItemScale.None,
                        modifier = Modifier.semantics { role = Role.RadioButton },
                        leadingContent = {
                            RadioButton(
                                selected = activeScope == scope,
                                onClick = null,
                            )
                        },
                        headlineContent = { Text(stringResource(labelRes)) },
                    )
                }

                item(key = "spacer") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (isSafAvailable) {
                item(key = "action_save") {
                    ListItem(
                        selected = false,
                        onClick = onSaveToFile,
                        scale = ListItemScale.None,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_save),
                                contentDescription = null,
                            )
                        },
                        headlineContent = { Text(stringResource(R.string.action_save_to_file)) },
                    )
                }
            }

            if (isShareAvailable) {
                item(key = "action_share") {
                    ListItem(
                        selected = false,
                        onClick = onShare,
                        scale = ListItemScale.None,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = null,
                            )
                        },
                        headlineContent = { Text(stringResource(R.string.action_share)) },
                    )
                }
            }

            if (isQrCodeAvailable) {
                item(key = "action_qr_code") {
                    ListItem(
                        selected = false,
                        onClick = onShowQrCode,
                        scale = ListItemScale.None,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_qr_code),
                                contentDescription = null,
                            )
                        },
                        headlineContent = { Text(stringResource(R.string.action_show_qr_code)) },
                    )
                }
            }

            if (!isSafAvailable && !isShareAvailable) {
                if (!isQrCodeAvailable) {
                    item(key = "no_options") {
                        Text(
                            text = stringResource(R.string.export_no_options_available),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
                        )
                    }
                }
                if (activeScope !is ExportScope.AllInfo) {
                    item(key = "action_copy") {
                        ListItem(
                            selected = false,
                            onClick = onCopyToClipboard,
                            scale = ListItemScale.None,
                            leadingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_copy),
                                    contentDescription = null,
                                )
                            },
                            headlineContent = {
                                Text(stringResource(R.string.context_menu_copy_property_value))
                            },
                        )
                    }
                }
            }

            item(key = "action_cancel") {
                ListItem(
                    selected = false,
                    onClick = onCancel,
                    scale = ListItemScale.None,
                    headlineContent = { Text(stringResource(android.R.string.cancel)) },
                )
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvShareScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvShareScreenContent(onCancel = {})
        }
    }
}
