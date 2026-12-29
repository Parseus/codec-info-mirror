package com.parseus.codecinfo.ui

import android.os.Build
import androidx.annotation.ArrayRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors
import com.parseus.codecinfo.ui.theme.wearSwitchButtonColors
import kotlinx.coroutines.launch

@Composable
fun WearSettingsScreen(
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    onSettingChanged: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    WearSettingsScreenContent(
        settings = settings,
        onSettingUpdate = { key, value ->
            onSettingChanged(key)
            coroutineScope.launch {
                when (value) {
                    is Boolean -> context.settingsRepository.putBoolean(key, value)
                    is String -> context.settingsRepository.putString(key, value)
                }
            }
        },
        modifier = modifier,
        isAmbientMode = isAmbientMode,
    )
}

@Composable
fun WearSettingsScreenContent(
    settings: Settings,
    onSettingUpdate: (String, Any) -> Unit,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = columnState,
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            userScrollEnabled = !isAmbientMode,
            modifier = Modifier.fillMaxSize().testTag("SettingsList"),
        ) {
            item(key = "header_display", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.settings_category_display),
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                item(key = "dynamic_theme", contentType = "switch") {
                    SwitchPreference(
                        title = stringResource(R.string.settings_dynamic_theme),
                        checked = settings.dynamicTheme,
                        onCheckedChange = { onSettingUpdate("dynamic_theme", it) },
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                    )
                }
            }

            item(key = "known_values_color_profiles", contentType = "list") {
                ListPreference(
                    title = stringResource(R.string.settings_known_values_color_profiles),
                    value = settings.knownValuesColorProfiles,
                    optionsResId = R.array.settings_show_for_known_titles,
                    valuesResId = R.array.settings_show_for_known_values,
                    onValueChange = { onSettingUpdate("known_values_color_profiles", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "known_values_profile_levels", contentType = "list") {
                ListPreference(
                    title = stringResource(R.string.settings_known_values_profile_levels),
                    value = settings.knownValuesProfileLevels,
                    optionsResId = R.array.settings_show_for_known_titles,
                    valuesResId = R.array.settings_show_for_known_values,
                    onValueChange = { onSettingUpdate("known_values_profile_levels", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "known_resolutions", contentType = "list") {
                ListPreference(
                    title = stringResource(R.string.settings_known_resolutions),
                    value = settings.knownResolutions,
                    optionsResId = R.array.settings_show_resolutions_titles,
                    valuesResId = R.array.settings_show_resolutions_values,
                    onValueChange = { onSettingUpdate("known_resolutions", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "show_hw_icon", contentType = "switch") {
                SwitchPreference(
                    title = stringResource(R.string.settings_show_hw_icon),
                    checked = settings.showHwIcon,
                    onCheckedChange = { onSettingUpdate("show_hw_icon", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "save_details_to_logcat", contentType = "switch") {
                SwitchPreference(
                    title = stringResource(R.string.settings_save_details_to_logcat),
                    checked = settings.saveDetailsToLogcat,
                    onCheckedChange = { onSettingUpdate("save_details_to_logcat", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "export_drm_identifiers", contentType = "switch") {
                SwitchPreference(
                    title = stringResource(R.string.settings_export_drm_identifiers),
                    checked = settings.exportDrmIdentifiers,
                    onCheckedChange = { onSettingUpdate("export_drm_identifiers", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "header_sorting_filtering", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.settings_category_sorting_filtering),
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            item(key = "filter_type", contentType = "list") {
                ListPreference(
                    title = stringResource(R.string.settings_filter_codec),
                    value = settings.filterType,
                    optionsResId = R.array.settings_filter_type_titles,
                    valuesResId = R.array.settings_filter_type_values,
                    onValueChange = { onSettingUpdate("filter_type", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "sort_type", contentType = "list") {
                ListPreference(
                    title = stringResource(R.string.settings_sort_codecs),
                    value = settings.sortType,
                    optionsResId = R.array.settings_sort_codecs_titles,
                    valuesResId = R.array.settings_sort_codecs_values,
                    onValueChange = { onSettingUpdate("sort_type", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                item(key = "show_aliases", contentType = "switch") {
                    SwitchPreference(
                        title = stringResource(R.string.settings_show_aliases),
                        checked = settings.showAliases,
                        onCheckedChange = { onSettingUpdate("show_aliases", it) },
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                    )
                }
            }

            item(key = "show_hw_codecs_only", contentType = "switch") {
                SwitchPreference(
                    title = stringResource(R.string.settings_show_hw_codecs_only),
                    checked = settings.showHwCodecsOnly,
                    onCheckedChange = { onSettingUpdate("show_hw_codecs_only", it) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.SwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    SwitchButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = !isAmbientMode,
        colors = wearSwitchButtonColors(isAmbientMode),
        label = { Text(title) },
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@Composable
fun TransformingLazyColumnItemScope.ListPreference(
    title: String,
    value: String,
    @ArrayRes optionsResId: Int,
    @ArrayRes valuesResId: Int,
    onValueChange: (String) -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val options = rememberZippedOptions(optionsResId, valuesResId)
    val currentLabel =
        remember(value, options) {
            options.find { it.second == value }?.first ?: value
        }

    Button(
        label = { Text(title) },
        secondaryLabel = { Text(currentLabel) },
        onClick = { showDialog = true },
        enabled = !isAmbientMode,
        colors = wearButtonColors(isAmbientMode),
        border = wearButtonBorder(isAmbientMode, enabled = !isAmbientMode),
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
    )

    Dialog(
        visible = showDialog && !isAmbientMode,
        onDismissRequest = { showDialog = false },
    ) {
        val columnState = rememberTransformingLazyColumnState()
        val dialogTransformationSpec = rememberTransformationSpec()
        ScreenScaffold(scrollState = columnState) { paddingValues ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "dialog_header", contentType = "header") {
                    ListHeader(
                        modifier =
                            Modifier.transformedHeight(this, dialogTransformationSpec)
                                .minimumVerticalContentPadding(
                                    ListHeaderDefaults.minimumTopListContentPadding
                                ),
                        transformation = SurfaceTransformation(dialogTransformationSpec),
                    ) {
                        Text(title, modifier = Modifier.semantics { heading() })
                    }
                }
                items(
                    count = options.size,
                    key = { index -> options[index].second },
                    contentType = { "option" },
                ) { index ->
                    val [label, optionValue] = options[index]
                    val isSelected = optionValue == value
                    RadioButton(
                        selected = isSelected,
                        onSelect = {
                            onValueChange(optionValue)
                            showDialog = false
                        },
                        label = { Text(label) },
                        modifier =
                            Modifier.fillMaxWidth()
                                .transformedHeight(this, dialogTransformationSpec)
                                .minimumVerticalContentPadding(
                                    ButtonDefaults.minimumVerticalListContentPadding
                                )
                                .semantics { role = Role.RadioButton },
                        transformation = SurfaceTransformation(dialogTransformationSpec),
                    )
                }
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearSettingsScreenPreview() {
    CodecInfoTheme {
        WearSettingsScreenContent(
            settings =
                Settings(
                    dynamicTheme = false,
                    knownValuesColorProfiles = "1",
                    knownValuesProfileLevels = "1",
                    knownResolutions = "0",
                    showHwIcon = true,
                    saveDetailsToLogcat = false,
                    filterType = "2",
                    sortType = "0",
                    showAliases = false,
                    showHwCodecsOnly = false,
                ),
            onSettingUpdate = { _, _ -> },
        )
    }
}

@WearPreviewDevices
@Composable
private fun SwitchPreferencePreview() {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    CodecInfoTheme {
        TransformingLazyColumn(state = columnState) {
            item {
                SwitchPreference(
                    title = "Switch Preference",
                    checked = true,
                    onCheckedChange = {},
                    transformationSpec = transformationSpec,
                )
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun ListPreferencePreview() {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    CodecInfoTheme {
        TransformingLazyColumn(state = columnState) {
            item {
                ListPreference(
                    title = "List Preference",
                    value = "1",
                    optionsResId = R.array.settings_filter_type_titles,
                    valuesResId = R.array.settings_filter_type_values,
                    onValueChange = {},
                    transformationSpec = transformationSpec,
                )
            }
        }
    }
}
