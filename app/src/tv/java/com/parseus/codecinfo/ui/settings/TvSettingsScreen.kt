package com.parseus.codecinfo.ui.settings

import android.os.Build
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.rememberZippedOptions
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding
import kotlinx.coroutines.launch

@Composable
fun TvSettingsScreen(
    onSettingChanged: (String) -> Unit,
    onKeyboardShortcutsClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    val onSettingUpdate: (String, Any) -> Unit =
        remember(
            context,
            onSettingChanged,
            coroutineScope,
        ) {
            { key, value ->
                coroutineScope.launch {
                    when (value) {
                        is String -> context.settingsRepository.putString(key, value)
                        is Boolean -> context.settingsRepository.putBoolean(key, value)
                    }
                    onSettingChanged(key)
                }
            }
        }

    TvSettingsScreenContent(
        settings = settings,
        onSettingUpdate = onSettingUpdate,
        onKeyboardShortcutsClick = onKeyboardShortcutsClick,
        onAboutClick = onAboutClick,
    )
}

@Composable
private fun TvSettingsScreenContent(
    settings: Settings,
    onSettingUpdate: (String, Any) -> Unit,
    modifier: Modifier = Modifier,
    onKeyboardShortcutsClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Text(
            text = stringResource(R.string.action_settings),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp).semantics { heading() },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().focusRestorer().testTag("SettingsList"),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            displayPreferences(settings, onSettingUpdate)
            sortingFilteringPreferences(settings, onSettingUpdate)
            helpAndFeedbackPreferences(onKeyboardShortcutsClick, onAboutClick)
        }
    }
}

private fun LazyListScope.listPreferenceItem(
    key: String,
    @StringRes titleResId: Int,
    @ArrayRes titlesResId: Int,
    @ArrayRes valuesResId: Int,
    value: String,
    onSettingUpdate: (String, Any) -> Unit,
) {
    item(key = key, contentType = "list_preference") {
        val options = rememberZippedOptions(titlesResId, valuesResId)
        ListPreference(
            title = stringResource(titleResId),
            value = value,
            options = options,
            onValueChange = { onSettingUpdate(key, it) },
        )
    }
}

private fun LazyListScope.switchPreferenceItem(
    key: String,
    @StringRes titleResId: Int,
    checked: Boolean,
    onSettingUpdate: (String, Any) -> Unit,
) {
    item(key = key, contentType = "switch_preference") {
        SwitchPreference(
            title = stringResource(titleResId),
            checked = checked,
            onCheckedChange = { onSettingUpdate(key, it) },
        )
    }
}

private fun LazyListScope.displayPreferences(
    settings: Settings,
    onSettingUpdate: (String, Any) -> Unit,
) {
    stickyHeader(key = "category_display", contentType = "category") {
        PreferenceCategory(stringResource(R.string.settings_category_display))
    }

    listPreferenceItem(
        key = "known_values_color_profiles",
        titleResId = R.string.settings_known_values_color_profiles,
        titlesResId = R.array.settings_show_for_known_titles,
        valuesResId = R.array.settings_show_for_known_values,
        value = settings.knownValuesColorProfiles,
        onSettingUpdate = onSettingUpdate,
    )
    listPreferenceItem(
        key = "known_values_profile_levels",
        titleResId = R.string.settings_known_values_profile_levels,
        titlesResId = R.array.settings_show_for_known_titles,
        valuesResId = R.array.settings_show_for_known_values,
        value = settings.knownValuesProfileLevels,
        onSettingUpdate = onSettingUpdate,
    )
    listPreferenceItem(
        key = "known_resolutions",
        titleResId = R.string.settings_known_resolutions,
        titlesResId = R.array.settings_show_resolutions_titles,
        valuesResId = R.array.settings_show_resolutions_values,
        value = settings.knownResolutions,
        onSettingUpdate = onSettingUpdate,
    )
    switchPreferenceItem(
        key = "show_hw_icon",
        titleResId = R.string.settings_show_hw_icon,
        checked = settings.showHwIcon,
        onSettingUpdate = onSettingUpdate,
    )
    switchPreferenceItem(
        key = "save_details_to_logcat",
        titleResId = R.string.settings_save_details_to_logcat,
        checked = settings.saveDetailsToLogcat,
        onSettingUpdate = onSettingUpdate,
    )
    switchPreferenceItem(
        key = "export_drm_identifiers",
        titleResId = R.string.settings_export_drm_identifiers,
        checked = settings.exportDrmIdentifiers,
        onSettingUpdate = onSettingUpdate,
    )
}

private fun LazyListScope.sortingFilteringPreferences(
    settings: Settings,
    onSettingUpdate: (String, Any) -> Unit,
) {
    stickyHeader(key = "category_sorting_filtering", contentType = "category") {
        PreferenceCategory(stringResource(R.string.settings_category_sorting_filtering))
    }

    listPreferenceItem(
        key = "filter_type",
        titleResId = R.string.settings_filter_codec,
        titlesResId = R.array.settings_filter_type_titles,
        valuesResId = R.array.settings_filter_type_values,
        value = settings.filterType,
        onSettingUpdate = onSettingUpdate,
    )
    listPreferenceItem(
        key = "sort_type",
        titleResId = R.string.settings_sort_codecs,
        titlesResId = R.array.settings_sort_codecs_titles,
        valuesResId = R.array.settings_sort_codecs_values,
        value = settings.sortType,
        onSettingUpdate = onSettingUpdate,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        switchPreferenceItem(
            key = "show_aliases",
            titleResId = R.string.settings_show_aliases,
            checked = settings.showAliases,
            onSettingUpdate = onSettingUpdate,
        )
    }
    switchPreferenceItem(
        key = "show_hw_codecs_only",
        titleResId = R.string.settings_show_hw_codecs_only,
        checked = settings.showHwCodecsOnly,
        onSettingUpdate = onSettingUpdate,
    )
}

private fun LazyListScope.helpAndFeedbackPreferences(
    onKeyboardShortcutsClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    stickyHeader(key = "category_help_feedback", contentType = "category") {
        PreferenceCategory(stringResource(R.string.settings_category_help_feedback))
    }

    item(key = "keyboard_shortcuts", contentType = "action_preference") {
        ListItem(
            selected = false,
            onClick = onKeyboardShortcutsClick,
            scale = ListItemScale.None,
            headlineContent = { Text(stringResource(R.string.keyboard_shortcuts)) },
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard),
                    contentDescription = null,
                )
            },
        )
    }

    item(key = "about_app", contentType = "action_preference") {
        ListItem(
            selected = false,
            onClick = onAboutClick,
            scale = ListItemScale.None,
            headlineContent = { Text(stringResource(R.string.settings_about_title)) },
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_info),
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun PreferenceCategory(title: String) {
    Surface(
        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
        )
    }
}

@Composable
private fun SwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        selected = false,
        onClick = { onCheckedChange(!checked) },
        scale = ListItemScale.None,
        modifier =
            Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            },
        headlineContent = { Text(title) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        },
    )
}

@Composable
private fun ListPreference(
    title: String,
    value: String,
    options: List<Pair<String, String>>,
    onValueChange: (String) -> Unit,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val currentLabel =
        remember(value, options) {
            options.find { it.second == value }?.first ?: value
        }

    ListItem(
        selected = false,
        onClick = { showDialog = true },
        scale = ListItemScale.None,
        headlineContent = { Text(title) },
        supportingContent = { Text(currentLabel) },
    )

    if (showDialog) {
        val selectedFocusRequester = remember { FocusRequester() }
        Dialog(onDismissRequest = { showDialog = false }) {
            LaunchedEffect(Unit) {
                try {
                    selectedFocusRequester.requestFocus()
                } catch (_: IllegalStateException) {}
            }
            Surface(
                modifier = Modifier.widthIn(min = 280.dp, max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    SurfaceDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        options.forEach { option ->
                            val label = option.first
                            val optionValue = option.second
                            val isSelected = optionValue == value
                            ListItem(
                                selected = isSelected,
                                onClick = {
                                    onValueChange(optionValue)
                                    showDialog = false
                                },
                                scale = ListItemScale.None,
                                modifier =
                                    Modifier.then(
                                            if (isSelected) {
                                                Modifier.focusRequester(selectedFocusRequester)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .semantics { role = Role.RadioButton },
                                headlineContent = { Text(label) },
                                leadingContent = {
                                    RadioButton(selected = isSelected, onClick = null)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvSettingsScreenPreview() {
    val mockSettings =
        Settings(
            knownValuesColorProfiles = "1",
            knownValuesProfileLevels = "1",
            knownResolutions = "0",
            showHwIcon = true,
            saveDetailsToLogcat = false,
            filterType = "2",
            sortType = "0",
            showAliases = false,
            showHwCodecsOnly = false,
        )
    CodecInfoTheme {
        Surface {
            TvSettingsScreenContent(
                settings = mockSettings,
                onSettingUpdate = { _, _ -> },
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun PreferenceCategoryPreview() {
    CodecInfoTheme {
        Surface {
            PreferenceCategory(title = "Category Title")
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun SwitchPreferencePreview() {
    CodecInfoTheme {
        Surface {
            SwitchPreference(
                title = "Switch Preference",
                checked = true,
                onCheckedChange = {},
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ListPreferencePreview() {
    CodecInfoTheme {
        Surface {
            ListPreference(
                title = "List Preference",
                value = "1",
                options = listOf("Option 1" to "1", "Option 2" to "2"),
                onValueChange = {},
            )
        }
    }
}
