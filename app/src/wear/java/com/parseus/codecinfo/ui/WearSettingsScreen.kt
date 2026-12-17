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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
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
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import kotlinx.coroutines.launch

@Composable
fun WearSettingsScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    WearSettingsScreenContent(
        settings = settings,
        onSettingUpdate = { key, value ->
            coroutineScope.launch {
                when (value) {
                    is Boolean -> context.settingsRepository.putBoolean(key, value)
                    is String -> context.settingsRepository.putString(key, value)
                }
            }
        },
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
fun WearSettingsScreenContent(
    settings: Settings,
    onSettingUpdate: (String, Any) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val contentPadding = ScreenScaffoldDefaults.contentPadding
    val focusRequester = remember { FocusRequester() }

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(
                scrollState = columnState,
                contentPadding = contentPadding,
                scrollIndicator = { ScrollIndicator(columnState) },
                modifier = modifier
                    .fillMaxSize()
                    .hierarchicalFocusGroup(active = true)
            ) { paddingValues ->
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    modifier = Modifier
                        .fillMaxSize()
                        .requestFocusOnHierarchyActive()
                        .focusRequester(focusRequester)
                        .rotaryScrollable(RotaryScrollableDefaults.behavior(columnState), focusRequester)
                        .testTag("SettingsList")
                ) {
                    item {
                        ListHeader(
                            modifier = Modifier.transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_category_display),
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= 35) {
                        item {
                            SwitchPreference(
                                title = stringResource(R.string.settings_dynamic_theme),
                                checked = settings.dynamicTheme,
                                onCheckedChange = { onSettingUpdate("dynamic_theme", it) },
                                transformationSpec = transformationSpec
                            )
                        }
                    }

                    item {
                        ListPreference(
                            title = stringResource(R.string.settings_known_values_color_profiles),
                            value = settings.knownValuesColorProfiles,
                            optionsResId = R.array.settings_show_for_known_titles,
                            valuesResId = R.array.settings_show_for_known_values,
                            onValueChange = { onSettingUpdate("known_values_color_profiles", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        ListPreference(
                            title = stringResource(R.string.settings_known_values_profile_levels),
                            value = settings.knownValuesProfileLevels,
                            optionsResId = R.array.settings_show_for_known_titles,
                            valuesResId = R.array.settings_show_for_known_values,
                            onValueChange = { onSettingUpdate("known_values_profile_levels", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        ListPreference(
                            title = stringResource(R.string.settings_known_resolutions),
                            value = settings.knownResolutions,
                            optionsResId = R.array.settings_show_resolutions_titles,
                            valuesResId = R.array.settings_show_resolutions_values,
                            onValueChange = { onSettingUpdate("known_resolutions", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        SwitchPreference(
                            title = stringResource(R.string.settings_show_hw_icon),
                            checked = settings.showHwIcon,
                            onCheckedChange = { onSettingUpdate("show_hw_icon", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        SwitchPreference(
                            title = stringResource(R.string.settings_save_details_to_logcat),
                            checked = settings.saveDetailsToLogcat,
                            onCheckedChange = { onSettingUpdate("save_details_to_logcat", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        ListHeader(
                            modifier = Modifier.transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_category_sorting_filtering),
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }

                    item {
                        ListPreference(
                            title = stringResource(R.string.settings_filter_codec),
                            value = settings.filterType,
                            optionsResId = R.array.settings_filter_type_titles,
                            valuesResId = R.array.settings_filter_type_values,
                            onValueChange = { onSettingUpdate("filter_type", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    item {
                        ListPreference(
                            title = stringResource(R.string.settings_sort_codecs),
                            value = settings.sortType,
                            optionsResId = R.array.settings_sort_codecs_titles,
                            valuesResId = R.array.settings_sort_codecs_values,
                            onValueChange = { onSettingUpdate("sort_type", it) },
                            transformationSpec = transformationSpec
                        )
                    }

                    if (Build.VERSION.SDK_INT >= 29) {
                        item {
                            SwitchPreference(
                                title = stringResource(R.string.settings_show_aliases),
                                checked = settings.showAliases,
                                onCheckedChange = { onSettingUpdate("show_aliases", it) },
                                transformationSpec = transformationSpec
                            )
                        }
                    }

                    item {
                        SwitchPreference(
                            title = stringResource(R.string.settings_show_hw_codecs_only),
                            checked = settings.showHwCodecsOnly,
                            onCheckedChange = { onSettingUpdate("show_hw_codecs_only", it) },
                            transformationSpec = transformationSpec
                        )
                    }
                }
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
    modifier: Modifier = Modifier
) {
    CheckboxButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        label = { Text(title) },
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .semantics { role = Role.Switch },
        transformation = SurfaceTransformation(transformationSpec)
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
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val resources = LocalResources.current
    val options = remember(resources, optionsResId, valuesResId) {
        resources.getStringArray(optionsResId).zip(resources.getStringArray(valuesResId))
    }
    val currentLabel = remember(value, options) {
        options.find { it.second == value }?.first ?: value
    }

    Button(
        label = { Text(title) },
        secondaryLabel = { Text(currentLabel) },
        onClick = { showDialog = true },
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec),
        transformation = SurfaceTransformation(transformationSpec)
    )

    Dialog(
        visible = showDialog,
        onDismissRequest = { showDialog = false }
    ) {
        val columnState = rememberTransformingLazyColumnState()
        ScreenScaffold(scrollState = columnState) { paddingValues ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    ListHeader {
                        Text(title, modifier = Modifier.semantics { heading() })
                    }
                }
                items(options.size) { index ->
                    val (label, optionValue) = options[index]
                    val isSelected = optionValue == value
                    RadioButton(
                        selected = isSelected,
                        onSelect = {
                            onValueChange(optionValue)
                            showDialog = false
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton }
                    )
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearSettingsScreenPreview() {
    CodecInfoTheme {
        WearSettingsScreenContent(
            settings = Settings(
                dynamicTheme = false,
                knownValuesColorProfiles = "1",
                knownValuesProfileLevels = "1",
                knownResolutions = "0",
                showHwIcon = true,
                saveDetailsToLogcat = false,
                filterType = "2",
                sortType = "0",
                showAliases = false,
                showHwCodecsOnly = false
            ),
            onSettingUpdate = { _, _ -> },
            onDismiss = {}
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
                    transformationSpec = transformationSpec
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
                    transformationSpec = transformationSpec
                )
            }
        }
    }
}
