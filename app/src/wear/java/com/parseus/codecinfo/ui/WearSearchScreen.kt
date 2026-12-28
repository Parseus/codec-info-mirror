package com.parseus.codecinfo.ui

import android.view.KeyEvent
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureAction
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicator
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicatorState
import androidx.wear.compose.material3.onehandedgesture.oneHandedGesture
import androidx.wear.compose.material3.onehandedgesture.rememberOneHandedGestureConfiguration
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.input.WearableButtons
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors
import com.parseus.codecinfo.utils.PhysicalButtonShortcutInfo
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchSuggestionState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun WearSearchScreen(
    viewModel: SearchViewModel,
    onSearchClick: () -> Unit,
    onClearQuery: () -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onHistoryClick: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    isAmbientMode: Boolean,
    modifier: Modifier = Modifier,
    searchButtonShortcut: PhysicalButtonShortcutInfo? = null,
) {
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.initData(context)
    }
    val searchResultState by viewModel.searchResultState.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()
    val showHwIcon by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.showHwIcon }
                    .distinctUntilChanged()
            }
            .collectAsState(
                initial =
                    remember(context) { context.settingsRepository.getSettingsSync().showHwIcon }
            )

    WearSearchScreenContent(
        searchResultState = searchResultState,
        suggestionState = suggestionState,
        showHwIcon = showHwIcon,
        onSearchClick = onSearchClick,
        onClearQuery = onClearQuery,
        onItemClick = onItemClick,
        onHistoryClick = onHistoryClick,
        onRemoveHistory = onRemoveHistory,
        isAmbientMode = isAmbientMode,
        modifier = modifier,
        searchButtonShortcut = searchButtonShortcut,
    )
}

@Composable
fun WearSearchScreenContent(
    searchResultState: SearchResultState,
    suggestionState: SearchSuggestionState,
    showHwIcon: Boolean,
    onSearchClick: () -> Unit,
    onClearQuery: () -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onHistoryClick: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    isAmbientMode: Boolean,
    modifier: Modifier = Modifier,
    searchButtonShortcut: PhysicalButtonShortcutInfo? = null,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val coroutineScope = rememberCoroutineScope()

    ScreenScaffold(
        scrollState = columnState,
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        val hasCodecResults =
            !searchResultState.isQueryEmpty &&
                (searchResultState.audioResults.isNotEmpty() ||
                    searchResultState.videoResults.isNotEmpty())
        val warningPainter =
            if (hasCodecResults && !isAmbientMode) painterResource(R.drawable.ic_warning) else null
        val hardwarePainter =
            if (hasCodecResults && !isAmbientMode && showHwIcon)
                painterResource(R.drawable.ic_hardware)
            else null
        val resources = LocalResources.current
        val removeHistoryLabel = stringResource(R.string.action_clear)
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            modifier = Modifier.fillMaxSize().testTag("SearchList"),
        ) {
            if (!isAmbientMode) {
                item(key = "search_button", contentType = "search_button") {
                    val searchLabel = stringResource(R.string.search_hint)
                    val interactionSource = remember { MutableInteractionSource() }
                    val gestureConfig =
                        rememberOneHandedGestureConfiguration(
                            action = OneHandedGestureAction.Primary,
                            gestureId = "wear_search_trigger",
                        )
                    val indicatorState = remember { OneHandedGestureClickIndicatorState() }
                    var hasShownHint by remember { mutableStateOf(false) }
                    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hasShownHint = false }

                    Button(
                        label = {
                            OneHandedGestureClickIndicator(
                                gestureConfiguration = gestureConfig,
                                state = indicatorState,
                            ) {
                                Text(searchLabel)
                            }
                        },
                        secondaryLabel =
                            searchButtonShortcut?.let { shortcut ->
                                {
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.wear_button_shortcut_hint,
                                                stringResource(shortcut.locationResId),
                                            ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                            )
                        },
                        onClick = onSearchClick,
                        interactionSource = interactionSource,
                        modifier =
                            Modifier.fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(
                                    ButtonDefaults.minimumVerticalListContentPadding
                                )
                                .oneHandedGesture(
                                    gestureConfiguration = gestureConfig,
                                    interactionSource = interactionSource,
                                    onGestureLabel = searchLabel,
                                    onGestureAvailable = {
                                        if (!hasShownHint) {
                                            hasShownHint = true
                                            coroutineScope.launch { indicatorState.showIndicator() }
                                        }
                                    },
                                    onGesture = onSearchClick,
                                ),
                        transformation = SurfaceTransformation(transformationSpec),
                    )
                }

                if (!searchResultState.isQueryEmpty) {
                    item(key = "clear_query", contentType = "clear_query") {
                        Button(
                            onClick = onClearQuery,
                            colors = ButtonDefaults.outlinedButtonColors(),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.action_clear)) },
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        ButtonDefaults.minimumVerticalListContentPadding
                                    ),
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                }
            }

            if (searchResultState.isQueryEmpty) {
                if (suggestionState.historySuggestions.isNotEmpty()) {
                    item(key = "history_header", contentType = "header") {
                        ListHeader(
                            modifier =
                                Modifier.transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        ListHeaderDefaults.minimumTopListContentPadding
                                    ),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Text(
                                text = stringResource(R.string.search_history),
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }

                    items(
                        count = suggestionState.historySuggestions.size,
                        key = { "history_${suggestionState.historySuggestions[it]}" },
                        contentType = { "history" },
                    ) { index ->
                        val suggestion = suggestionState.historySuggestions[index]
                        Button(
                            label = { Text(suggestion) },
                            icon =
                                if (!isAmbientMode) {
                                    { Icon(painterResource(R.drawable.ic_search_history), null) }
                                } else {
                                    null
                                },
                            onClick = { onHistoryClick(suggestion) },
                            enabled = !isAmbientMode,
                            colors = wearButtonColors(isAmbientMode),
                            border = wearButtonBorder(isAmbientMode, enabled = !isAmbientMode),
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .semantics {
                                        customActions =
                                            listOf(
                                                CustomAccessibilityAction(removeHistoryLabel) {
                                                    onRemoveHistory(suggestion)
                                                    true
                                                }
                                            )
                                    },
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                } else {
                    item(key = "search_hint", contentType = "message") {
                        Box(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .padding(top = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else {
                val isAudioEmpty = searchResultState.audioResults.isEmpty()
                val isVideoEmpty = searchResultState.videoResults.isEmpty()
                val isDrmEmpty = searchResultState.drmResults.isEmpty()
                val areResultsEmpty = isAudioEmpty && isVideoEmpty && isDrmEmpty

                if (areResultsEmpty && !searchResultState.isLoading) {
                    item(key = "no_results", contentType = "message") {
                        Box(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .padding(top = 16.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        R.string.no_search_results,
                                        searchResultState.query,
                                    ),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                } else {
                    if (!isAudioEmpty) {
                        item(key = "header_audio", contentType = "header") {
                            ListHeader(
                                modifier = Modifier.transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            ) {
                                Text(
                                    text = stringResource(R.string.category_audio),
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                        }
                        searchResultState.audioResults.let { list ->
                            items(
                                count = list.size,
                                key = { index -> "audio_${list[index].id}" },
                                contentType = { "codec" },
                            ) { index ->
                                CodecItemRow(
                                    codec = list[index],
                                    onClick = { onItemClick(list[index]) },
                                    transformationSpec = transformationSpec,
                                    isAmbientMode = isAmbientMode,
                                    showHwIcon = showHwIcon,
                                    searchQuery = searchResultState.query,
                                    warningPainter = warningPainter,
                                    hardwarePainter = hardwarePainter,
                                    resources = resources,
                                )
                            }
                        }
                    }
                    if (!isVideoEmpty) {
                        item(key = "header_video", contentType = "header") {
                            ListHeader(
                                modifier = Modifier.transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            ) {
                                Text(
                                    text = stringResource(R.string.category_video),
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                        }
                        searchResultState.videoResults.let { list ->
                            items(
                                count = list.size,
                                key = { index -> "video_${list[index].id}" },
                                contentType = { "codec" },
                            ) { index ->
                                CodecItemRow(
                                    codec = list[index],
                                    onClick = { onItemClick(list[index]) },
                                    transformationSpec = transformationSpec,
                                    isAmbientMode = isAmbientMode,
                                    showHwIcon = showHwIcon,
                                    searchQuery = searchResultState.query,
                                    warningPainter = warningPainter,
                                    hardwarePainter = hardwarePainter,
                                    resources = resources,
                                )
                            }
                        }
                    }
                    if (!isDrmEmpty) {
                        item(key = "header_drm", contentType = "header") {
                            ListHeader(
                                modifier = Modifier.transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            ) {
                                Text(
                                    text = stringResource(R.string.category_drm),
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                        }
                        searchResultState.drmResults.let { list ->
                            items(
                                count = list.size,
                                key = { index -> "drm_${list[index].id}" },
                                contentType = { "drm" },
                            ) { index ->
                                DrmItemRow(
                                    drm = list[index],
                                    onClick = { onItemClick(list[index]) },
                                    transformationSpec = transformationSpec,
                                    isAmbientMode = isAmbientMode,
                                    searchQuery = searchResultState.query,
                                    resources = resources,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenEmptyPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState = SearchResultState(isQueryEmpty = true),
            suggestionState = SearchSuggestionState(),
            showHwIcon = true,
            onSearchClick = {},
            onClearQuery = {},
            onItemClick = {},
            onHistoryClick = {},
            onRemoveHistory = {},
            isAmbientMode = false,
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenHistoryPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState = SearchResultState(isQueryEmpty = true),
            suggestionState =
                SearchSuggestionState(
                    historySuggestions = androidx.collection.objectListOf("h264", "vp9", "hevc")
                ),
            showHwIcon = true,
            onSearchClick = {},
            onClearQuery = {},
            onItemClick = {},
            onHistoryClick = {},
            onRemoveHistory = {},
            isAmbientMode = false,
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenResultsPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState =
                SearchResultState(
                    query = "avc",
                    isQueryEmpty = false,
                    audioResults =
                        mutableObjectListOf(
                            CodecSimpleInfo(
                                id = 0L,
                                codecId = "audio/mp4a-latm",
                                codecName = "OMX.google.aac.decoder",
                                isAudio = true,
                                isEncoder = false,
                                isHardwareAccelereated = false,
                            )
                        ),
                    drmResults =
                        mutableObjectListOf(
                            DrmSimpleInfo(
                                id = 0L,
                                drmName = "Widevine",
                                drmUuid = UUID.randomUUID(),
                            )
                        ),
                ),
            suggestionState = SearchSuggestionState(),
            showHwIcon = true,
            onSearchClick = {},
            onClearQuery = {},
            onItemClick = {},
            onHistoryClick = {},
            onRemoveHistory = {},
            isAmbientMode = false,
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenNoResultsPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState =
                SearchResultState(
                    query = "nonexistent",
                    isQueryEmpty = false,
                ),
            suggestionState = SearchSuggestionState(),
            showHwIcon = true,
            onSearchClick = {},
            onClearQuery = {},
            onItemClick = {},
            onHistoryClick = {},
            onRemoveHistory = {},
            isAmbientMode = false,
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenWithPhysicalButtonPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState = SearchResultState(isQueryEmpty = true),
            suggestionState = SearchSuggestionState(),
            showHwIcon = true,
            onSearchClick = {},
            onClearQuery = {},
            onItemClick = {},
            onHistoryClick = {},
            onRemoveHistory = {},
            isAmbientMode = false,
            searchButtonShortcut =
                PhysicalButtonShortcutInfo(
                    keyCode = KeyEvent.KEYCODE_STEM_1,
                    actionResId = R.string.action_search,
                    locationResId = R.string.wear_button_location_top_right,
                    locationZone = WearableButtons.LOCATION_NE,
                ),
        )
    }
}
