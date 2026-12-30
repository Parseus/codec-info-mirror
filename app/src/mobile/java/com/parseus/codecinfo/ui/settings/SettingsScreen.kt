package com.parseus.codecinfo.ui.settings

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Settings
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.FormFactorPreviews
import com.parseus.codecinfo.ui.TooltipIconButton
import com.parseus.codecinfo.ui.exitUntilCollapsedIfScrollableBehavior
import com.parseus.codecinfo.ui.rememberVerticalHingeSplit
import com.parseus.codecinfo.ui.rememberZippedOptions
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.verticalInteractiveScrollbar
import com.parseus.codecinfo.ui.widgets.isPinWidgetSupported
import com.parseus.codecinfo.ui.widgets.requestPinCodecInfoWidget
import com.parseus.codecinfo.utils.areWearExportNotificationsEnabled
import com.parseus.codecinfo.utils.getDefaultThemeOption
import com.parseus.codecinfo.utils.handleWearNotificationPermissionResult
import com.parseus.codecinfo.utils.hasPairedWearDevice
import com.parseus.codecinfo.utils.isBatterySaverDisallowed
import com.parseus.codecinfo.utils.isNativeMonetAvailable
import com.parseus.codecinfo.utils.openWearNotificationSettings
import com.parseus.codecinfo.utils.requestWearNotificationPermission
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onAboutClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onSettingChanged: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    val hasPairedWatch by
        produceState(initialValue = false, context) {
            value = context.hasPairedWearDevice()
        }
    var notificationRefreshTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationRefreshTick++
    }
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationRefreshTick++
            activity?.let { handleWearNotificationPermissionResult(it, granted) }
        }
    val wearNotificationsEnabled =
        remember(notificationRefreshTick, context) {
            context.areWearExportNotificationsEnabled()
        }

    val settingsRepository = context.settingsRepository
    val onSettingUpdateStable: (String, Any, Boolean) -> Unit =
        remember(
            settingsRepository,
            onSettingChanged,
            coroutineScope,
        ) {
            { key, value, triggerSideEffect ->
                coroutineScope.launch {
                    when (value) {
                        is String -> settingsRepository.putString(key, value)
                        is Boolean -> settingsRepository.putBoolean(key, value)
                    }
                    if (triggerSideEffect) {
                        onSettingChanged(key)
                    }
                }
            }
        }

    val canPinWidget = remember(context) { isPinWidgetSupported(context) }

    SettingsScreenContent(
        settings = settings,
        showAddWidget = canPinWidget,
        onAddWidgetClick = { coroutineScope.launch { requestPinCodecInfoWidget(context) } },
        showWearNotifications = hasPairedWatch,
        wearNotificationsEnabled = wearNotificationsEnabled,
        onWearNotificationsClick = {
            if (!wearNotificationsEnabled) {
                activity?.let {
                    requestWearNotificationPermission(it, notificationPermissionLauncher)
                }
            } else {
                openWearNotificationSettings(context)
            }
        },
        onBackClick = onBackClick,
        onAboutClick = onAboutClick,
        onFeedbackClick = onFeedbackClick,
        onSettingUpdate = onSettingUpdateStable,
    )
}

@Composable
internal fun SettingsScreenContent(
    settings: Settings,
    onBackClick: () -> Unit,
    onAboutClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onSettingUpdate: (String, Any, Boolean) -> Unit,
    showAddWidget: Boolean = false,
    onAddWidgetClick: () -> Unit = {},
    showWearNotifications: Boolean = false,
    wearNotificationsEnabled: Boolean = false,
    onWearNotificationsClick: () -> Unit = {},
    adaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    val context = LocalContext.current
    var showKeyboardShortcutsDialog by rememberSaveable { mutableStateOf(false) }
    val onKeyboardShortcutsClick = remember { { showKeyboardShortcutsDialog = true } }
    val onKeyboardShortcutsDialogDismiss = remember { { showKeyboardShortcutsDialog = false } }

    val listState = rememberLazyListState()
    val secondaryListState = rememberLazyListState()
    val scrollBehavior = exitUntilCollapsedIfScrollableBehavior(listState, secondaryListState)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.action_settings)) },
                navigationIcon = {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBackClick,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val hingeSplit =
            rememberVerticalHingeSplit(contentPadding = padding, adaptiveInfo = adaptiveInfo)

        if (hingeSplit != null) {
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier.width(hingeSplit.startPaneWidth)
                            .fillMaxHeight()
                            .verticalInteractiveScrollbar(listState)
                            .focusRestorer()
                            .testTag("SettingsList"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    displayPreferences(
                        context = context,
                        settings = settings,
                        onSettingUpdate = onSettingUpdate,
                        showAddWidget = showAddWidget,
                        onAddWidgetClick = onAddWidgetClick,
                    )
                }

                Spacer(modifier = Modifier.width(hingeSplit.hingeGapWidth))

                LazyColumn(
                    state = secondaryListState,
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .verticalInteractiveScrollbar(secondaryListState)
                            .focusRestorer()
                            .testTag("SettingsSecondaryList"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    sortingFilteringPreferences(settings, onSettingUpdate)
                    if (showWearNotifications) {
                        wearPreferences(wearNotificationsEnabled, onWearNotificationsClick)
                    }
                    helpAndFeedbackPreferences(
                        onFeedbackClick,
                        onKeyboardShortcutsClick,
                        onAboutClick,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier.widthIn(max = 840.dp)
                            .fillMaxSize()
                            .verticalInteractiveScrollbar(listState)
                            .focusRestorer()
                            .testTag("SettingsList"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    displayPreferences(
                        context = context,
                        settings = settings,
                        onSettingUpdate = onSettingUpdate,
                        showAddWidget = showAddWidget,
                        onAddWidgetClick = onAddWidgetClick,
                    )
                    sortingFilteringPreferences(settings, onSettingUpdate)
                    if (showWearNotifications) {
                        wearPreferences(wearNotificationsEnabled, onWearNotificationsClick)
                    }
                    helpAndFeedbackPreferences(
                        onFeedbackClick,
                        onKeyboardShortcutsClick,
                        onAboutClick,
                    )
                }
            }
        }

        if (showKeyboardShortcutsDialog) {
            KeyboardShortcutsDialog(onDismiss = onKeyboardShortcutsDialogDismiss)
        }
    }
}

private fun LazyListScope.displayPreferences(
    context: Context,
    settings: Settings,
    onSettingUpdate: (String, Any, Boolean) -> Unit,
    showAddWidget: Boolean = false,
    onAddWidgetClick: () -> Unit = {},
) {
    item {
        PreferenceCategory(stringResource(R.string.settings_category_display))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            var itemIndex = 0
            val itemCount =
                9 + (if (isNativeMonetAvailable()) 1 else 0) + (if (showAddWidget) 1 else 0)

            val lightThemeString = stringResource(R.string.app_theme_light)
            val darkThemeString = stringResource(R.string.app_theme_dark)
            val batterySaverString = stringResource(R.string.app_theme_battery_saver)
            val systemDefaultString = stringResource(R.string.app_theme_system_default)
            val themeOptions =
                remember(
                    lightThemeString,
                    darkThemeString,
                    batterySaverString,
                    systemDefaultString,
                    context,
                ) {
                    buildList {
                        add(lightThemeString to AppTheme.Light.value.toString())
                        add(darkThemeString to AppTheme.Dark.value.toString())
                        if (!isBatterySaverDisallowed(context)) {
                            add(batterySaverString to AppTheme.BatterySaver.value.toString())
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            add(systemDefaultString to AppTheme.SystemDefault.value.toString())
                        }
                    }
                }
            val appTheme =
                remember(settings.darkTheme, context) {
                    AppTheme.fromValue(settings.darkTheme) ?: getDefaultThemeOption(context)
                }
            val appThemeIconResId =
                remember(appTheme) {
                    when (appTheme) {
                        AppTheme.Light -> R.drawable.ic_app_theme_light
                        AppTheme.Dark -> R.drawable.ic_app_theme_dark
                        AppTheme.BatterySaver -> R.drawable.ic_app_theme_battery
                        else -> R.drawable.ic_app_theme_system
                    }
                }
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                iconResId = appThemeIconResId,
                title = stringResource(R.string.settings_app_theme),
                value = settings.darkTheme.toString(),
                options = themeOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("dark_theme", newValue, false)
                },
            )

            if (isNativeMonetAvailable()) {
                SwitchPreference(
                    index = itemIndex++,
                    count = itemCount,
                    title = stringResource(R.string.settings_dynamic_theme),
                    checked = settings.dynamicTheme,
                    onCheckedChange = { newValue ->
                        onSettingUpdate("dynamic_theme", newValue, false)
                    },
                )
            }

            SwitchPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_immersive_mode),
                checked = settings.immersiveMode,
                onCheckedChange = { newValue ->
                    onSettingUpdate("immersive_mode", newValue, true)
                },
            )

            val colorProfilesOptions =
                rememberZippedOptions(
                    R.array.settings_show_for_known_titles,
                    R.array.settings_show_for_known_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_known_values_color_profiles),
                value = settings.knownValuesColorProfiles,
                options = colorProfilesOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("known_values_color_profiles", newValue, true)
                },
            )

            val profileLevelsOptions =
                rememberZippedOptions(
                    R.array.settings_show_for_known_titles,
                    R.array.settings_show_for_known_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_known_values_profile_levels),
                value = settings.knownValuesProfileLevels,
                options = profileLevelsOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("known_values_profile_levels", newValue, true)
                },
            )

            val resolutionsOptions =
                rememberZippedOptions(
                    R.array.settings_show_resolutions_titles,
                    R.array.settings_show_resolutions_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_known_resolutions),
                value = settings.knownResolutions,
                options = resolutionsOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("known_resolutions", newValue, true)
                },
            )

            SwitchPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_show_hw_icon),
                checked = settings.showHwIcon,
                onCheckedChange = { newValue ->
                    onSettingUpdate("show_hw_icon", newValue, true)
                },
            )

            SwitchPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_save_details_to_logcat),
                checked = settings.saveDetailsToLogcat,
                onCheckedChange = { newValue ->
                    onSettingUpdate("save_details_to_logcat", newValue, true)
                },
            )

            SwitchPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_export_drm_identifiers),
                checked = settings.exportDrmIdentifiers,
                onCheckedChange = { newValue ->
                    onSettingUpdate("export_drm_identifiers", newValue, false)
                },
            )

            val externalLinksOptions =
                rememberZippedOptions(
                    R.array.settings_open_external_links_titles,
                    R.array.settings_open_external_links_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                title = stringResource(R.string.settings_open_external_links),
                value = settings.openExternalLinks,
                options = externalLinksOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("open_external_links", newValue, true)
                },
            )

            if (showAddWidget) {
                Preference(
                    index = itemIndex,
                    count = itemCount,
                    iconResId = R.drawable.ic_widgets,
                    title = stringResource(R.string.settings_add_widget),
                    subtitle = stringResource(R.string.settings_add_widget_summary),
                    onClick = onAddWidgetClick,
                )
            }
        }
    }
}

private fun LazyListScope.sortingFilteringPreferences(
    settings: Settings,
    onSettingUpdate: (String, Any, Boolean) -> Unit,
) {
    item {
        PreferenceCategory(stringResource(R.string.settings_category_sorting_filtering))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            val showAliasOption = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            var itemIndex = 0
            val itemCount = 3 + (if (showAliasOption) 1 else 0)

            val filterOptions =
                rememberZippedOptions(
                    R.array.settings_filter_type_titles,
                    R.array.settings_filter_type_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                iconResId = R.drawable.ic_filter,
                title = stringResource(R.string.settings_filter_codec),
                value = settings.filterType,
                options = filterOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("filter_type", newValue, true)
                },
            )

            val sortOptions =
                rememberZippedOptions(
                    R.array.settings_sort_codecs_titles,
                    R.array.settings_sort_codecs_values,
                )
            ListPreference(
                index = itemIndex++,
                count = itemCount,
                iconResId = R.drawable.ic_sort,
                title = stringResource(R.string.settings_sort_codecs),
                value = settings.sortType,
                options = sortOptions,
                onValueChange = { newValue ->
                    onSettingUpdate("sort_type", newValue, true)
                },
            )

            if (showAliasOption) {
                SwitchPreference(
                    index = itemIndex++,
                    count = itemCount,
                    title = stringResource(R.string.settings_show_aliases),
                    checked = settings.showAliases,
                    onCheckedChange = { newValue ->
                        onSettingUpdate("show_aliases", newValue, true)
                    },
                )
            }

            SwitchPreference(
                index = itemIndex,
                count = itemCount,
                title = stringResource(R.string.settings_show_hw_codecs_only),
                checked = settings.showHwCodecsOnly,
                onCheckedChange = { newValue ->
                    onSettingUpdate("show_hw_codecs_only", newValue, true)
                },
            )
        }
    }
}

private fun LazyListScope.wearPreferences(
    notificationsEnabled: Boolean,
    onNotificationsClick: () -> Unit,
) {
    item {
        PreferenceCategory(stringResource(R.string.settings_category_wear))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            Preference(
                index = 0,
                count = 1,
                iconResId = R.drawable.ic_notifications,
                title = stringResource(R.string.settings_wear_export_notifications),
                subtitle =
                    stringResource(
                        if (notificationsEnabled) {
                            R.string.settings_wear_export_notifications_enabled
                        } else {
                            R.string.settings_wear_export_notifications_disabled
                        }
                    ),
                onClick = onNotificationsClick,
            )
        }
    }
}

private fun LazyListScope.helpAndFeedbackPreferences(
    onFeedbackClick: () -> Unit,
    onKeyboardShortcutsClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    item {
        PreferenceCategory(stringResource(R.string.settings_category_help_feedback))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            var itemIndex = 0
            val itemCount = 3

            Preference(
                index = itemIndex++,
                count = itemCount,
                iconResId = R.drawable.ic_email,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_summary),
                onClick = onFeedbackClick,
            )

            Preference(
                index = itemIndex++,
                count = itemCount,
                iconResId = R.drawable.ic_keyboard,
                title = stringResource(R.string.keyboard_shortcuts),
                onClick = onKeyboardShortcutsClick,
            )

            Preference(
                index = itemIndex,
                count = itemCount,
                iconResId = R.drawable.ic_info,
                title = stringResource(R.string.settings_about_title),
                onClick = onAboutClick,
            )
        }
    }
}

@Composable
fun PreferenceIcon(
    @DrawableRes iconResId: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier =
            modifier.size(40.dp).background(containerColor, MaterialShapes.Cookie7Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = contentColor,
        )
    }
}

@Composable
private fun PreferenceCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Preference(
    index: Int,
    count: Int,
    title: String,
    @DrawableRes iconResId: Int? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
        content = { Text(title) },
        supportingContent = subtitle?.let { { Text(text = it) } },
        leadingContent = iconResId?.let { { PreferenceIcon(it) } },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
    )
}

@Composable
private fun SwitchPreference(
    index: Int,
    count: Int,
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    @DrawableRes iconResId: Int? = null,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier =
            modifier
                .pointerHoverIcon(PointerIcon.Hand)
                .semantics {
                    role = Role.Switch
                    toggleableState = ToggleableState(checked)
                },
        content = { Text(title) },
        supportingContent = subtitle?.let { { Text(text = it) } },
        leadingContent = iconResId?.let { { PreferenceIcon(it) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent =
                    if (checked) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
            )
        },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
    )
}

@Composable
private fun ListPreference(
    index: Int,
    count: Int,
    title: String,
    value: String,
    options: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    @DrawableRes iconResId: Int? = null,
    onValueChange: (String) -> Unit,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val currentLabel =
        remember(value, options) {
            options.find { it.second == value }?.first ?: value
        }

    SegmentedListItem(
        onClick = { showDialog = true },
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = modifier.pointerHoverIcon(PointerIcon.Hand),
        content = { Text(text = title) },
        supportingContent = { Text(text = currentLabel) },
        leadingContent = iconResId?.let { { PreferenceIcon(it) } },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
    )

    if (showDialog) {
        val dialogScrollState = rememberScrollState()
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                Column(
                    modifier =
                        Modifier.selectableGroup()
                            .verticalInteractiveScrollbar(dialogScrollState)
                            .verticalScroll(dialogScrollState)
                ) {
                    options.forEach { [label, optionValue] ->
                        val isSelected = optionValue == value
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        onValueChange(optionValue)
                                        showDialog = false
                                    },
                                    role = Role.RadioButton,
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@FormFactorPreviews
@Composable
private fun SettingsScreenPreview() {
    val mockSettings =
        Settings(
            darkTheme = 3,
            dynamicTheme = false,
            dynamicThemeWallpaperSource = "1",
            immersiveMode = true,
            knownValuesColorProfiles = "1",
            knownValuesProfileLevels = "1",
            knownResolutions = "0",
            showHwIcon = true,
            saveDetailsToLogcat = false,
            openExternalLinks = "0",
            filterType = "2",
            sortType = "0",
            showAliases = false,
            showHwCodecsOnly = false,
        )
    CodecInfoTheme {
        SettingsScreenContent(
            settings = mockSettings,
            onBackClick = {},
            onAboutClick = {},
            onFeedbackClick = {},
            onSettingUpdate = { _, _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreferenceCategoryPreview() {
    CodecInfoTheme {
        PreferenceCategory(title = "Category Title")
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreferencePreview() {
    CodecInfoTheme {
        Preference(
            index = 0,
            count = 1,
            iconResId = R.drawable.ic_info,
            title = "Preference Title",
            subtitle = "Preference Subtitle",
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchPreferencePreview() {
    CodecInfoTheme {
        SwitchPreference(
            index = 0,
            count = 1,
            title = "Switch Preference",
            checked = true,
            onCheckedChange = {},
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListPreferencePreview() {
    CodecInfoTheme {
        ListPreference(
            index = 0,
            count = 1,
            title = "List Preference",
            value = "1",
            options = listOf("Option 1" to "1", "Option 2" to "2"),
            onValueChange = {},
        )
    }
}
