package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.objectListOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.*
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getCachedVoiceSearchAvailable
import com.parseus.codecinfo.utils.getHighlightedText
import com.parseus.codecinfo.utils.isVoiceSearchAvailable
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchSuggestionState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Composable
fun TvSearchScreen(
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onVoiceSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(),
    initialQuery: String? = null,
) {
    val context = LocalContext.current
    val resultState by viewModel.searchResultState.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()
    val showHwIcon by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.showHwIcon }
                    .distinctUntilChanged()
            }
            .collectAsStateWithLifecycle(
                initialValue =
                    remember(context) { context.settingsRepository.getSettingsSync().showHwIcon }
            )

    val queryState = viewModel.queryState

    LaunchedEffect(Unit) {
        viewModel.initData(context)
        if (!initialQuery.isNullOrEmpty()) {
            viewModel.setSearchQuery(initialQuery)
        }
    }

    TvSearchScreenContent(
        modifier = modifier,
        queryState = queryState,
        resultState = resultState,
        suggestionState = suggestionState,
        showHwIcon = showHwIcon,
        onItemClick = onItemClick,
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onShare = onShare,
        onVoiceSearchClick = onVoiceSearchClick,
        onSearch = { viewModel.addToHistory(context, it) },
        onClearQuery = { viewModel.clearSearchQuery() },
        onRemoveHistory = { viewModel.removeFromHistory(context, it) },
    )
}

@Composable
private fun TvSearchScreenContent(
    queryState: TextFieldState,
    resultState: SearchResultState,
    suggestionState: SearchSuggestionState,
    showHwIcon: Boolean,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSearch: (String) -> Unit,
    onClearQuery: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        TvSearchInput(
            queryState = queryState,
            onVoiceSearchClick = onVoiceSearchClick,
            onSearch = onSearch,
            onClearClick = onClearQuery,
        )

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = queryState.text.isEmpty(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            label = "SearchContent",
        ) { isQueryEmpty ->
            if (isQueryEmpty && suggestionState.historySuggestions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (isQueryEmpty) {
                TvSearchHistory(
                    suggestions = suggestionState.historySuggestions,
                    onSuggestionClick = {
                        queryState.setTextAndPlaceCursorAtEnd(it)
                        onSearch(it)
                    },
                    onRemoveHistory = onRemoveHistory,
                )
            } else {
                TvSearchResults(
                    state = resultState,
                    showHwIcon = showHwIcon,
                    onItemClick = onItemClick,
                    onCopyName = onCopyName,
                    onCopyDetails = onCopyDetails,
                    onShare = onShare,
                )
            }
        }
    }
}

@Composable
private fun TvSearchInput(
    queryState: TextFieldState,
    onVoiceSearchClick: () -> Unit,
    onSearch: (String) -> Unit,
    onClearClick: () -> Unit,
) {
    val context = LocalContext.current
    val isVoiceAvailable by
        if (LocalInspectionMode.current) {
            remember { mutableStateOf(true) }
        } else {
            produceState(
                initialValue = getCachedVoiceSearchAvailable() ?: false,
                context,
            ) {
                if (getCachedVoiceSearchAvailable() == null) {
                    value =
                        withContext(Dispatchers.IO) {
                            context.applicationContext.isVoiceSearchAvailable()
                        }
                }
            }
        }
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasRequestedInitialFocus by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasRequestedInitialFocus && queryState.text.isEmpty()) {
            focusRequester.requestFocus()
        }
        hasRequestedInitialFocus = true
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        var isFieldFocused by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            colors =
                SurfaceDefaults.colors(
                    containerColor =
                        if (isFieldFocused) MaterialTheme.colorScheme.surfaceVariant
                        else Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            border =
                Border(
                    border =
                        BorderStroke(
                            width = if (isFieldFocused) 2.dp else 1.dp,
                            color =
                                if (isFieldFocused) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                        ),
                    shape = MaterialTheme.shapes.small,
                ),
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint =
                        if (isFieldFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
                BasicTextField(
                    state = queryState,
                    modifier =
                        Modifier.weight(1f)
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFieldFocused = it.isFocused }
                            .testTag("SearchField"),
                    textStyle =
                        MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = {
                        onSearch(queryState.text.toString())
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    decorator = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (queryState.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (queryState.text.isNotEmpty()) {
                    IconButton(onClick = onClearClick) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            stringResource(R.string.action_clear),
                        )
                    }
                }
            }
        }

        if (isVoiceAvailable) {
            Button(
                onClick = onVoiceSearchClick,
                modifier = Modifier.semantics { role = Role.Button },
            ) {
                Icon(
                    painterResource(R.drawable.ic_voice_search),
                    stringResource(R.string.action_voice_search),
                )
            }
        }
    }
}

@Composable
private fun TvSearchHistory(
    suggestions: ObjectList<String>,
    onSuggestionClick: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
) {
    val removeLabel = stringResource(R.string.action_remove_from_history)

    LazyColumn(modifier = Modifier.fillMaxSize().focusRestorer()) {
        item(key = "history_header", contentType = "header") {
            Text(
                text = stringResource(R.string.search_history),
                modifier = Modifier.padding(16.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(
            count = suggestions.size,
            key = { index -> suggestions[index] },
            contentType = { "history" },
        ) { index ->
            val suggestion = suggestions[index]
            ListItem(
                selected = false,
                onClick = { onSuggestionClick(suggestion) },
                scale = ListItemScale.None,
                headlineContent = { Text(suggestion) },
                modifier =
                    Modifier.semantics {
                        role = Role.Button
                        customActions =
                            listOf(
                                CustomAccessibilityAction(removeLabel) {
                                    onRemoveHistory(suggestion)
                                    true
                                }
                            )
                    },
                leadingContent = { Icon(painterResource(R.drawable.ic_search_history), null) },
                trailingContent = {
                    IconButton(onClick = { onRemoveHistory(suggestion) }) {
                        Icon(painterResource(R.drawable.ic_close), removeLabel)
                    }
                },
            )
        }
    }
}

@Composable
private fun TvSearchResults(
    state: SearchResultState,
    showHwIcon: Boolean,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    var filterAudio by rememberSaveable { mutableStateOf(false) }
    var filterVideo by rememberSaveable { mutableStateOf(false) }
    var filterDrm by rememberSaveable { mutableStateOf(false) }
    var filterHwOnly by rememberSaveable { mutableStateOf(false) }

    val hasAnyRawResults =
        state.audioResults.isNotEmpty() ||
            state.videoResults.isNotEmpty() ||
            state.drmResults.isNotEmpty()
    val filteredResults =
        remember(state, filterAudio, filterVideo, filterDrm, filterHwOnly) {
            val hasCategoryFilter = filterAudio || filterVideo || filterDrm
            val audio =
                if (!hasCategoryFilter || filterAudio) {
                    if (filterHwOnly) {
                        mutableObjectListOf<CodecSimpleInfo>().apply {
                            state.audioResults.forEach { if (it.isHardwareAccelereated) add(it) }
                        }
                    } else {
                        state.audioResults
                    }
                } else {
                    emptyObjectList()
                }
            val video =
                if (!hasCategoryFilter || filterVideo) {
                    if (filterHwOnly) {
                        mutableObjectListOf<CodecSimpleInfo>().apply {
                            state.videoResults.forEach { if (it.isHardwareAccelereated) add(it) }
                        }
                    } else {
                        state.videoResults
                    }
                } else {
                    emptyObjectList()
                }
            val drm =
                if ((!hasCategoryFilter || filterDrm) && !filterHwOnly) {
                    state.drmResults
                } else {
                    emptyObjectList()
                }
            Triple(audio, video, drm)
        }
    val audioResults = filteredResults.first
    val videoResults = filteredResults.second
    val drmResults = filteredResults.third

    Column(modifier = Modifier.fillMaxSize()) {
        if (!state.isLoading && hasAnyRawResults) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TvFilterChip(
                    selected = filterAudio,
                    label = stringResource(R.string.category_audio),
                    onClick = { filterAudio = !filterAudio },
                )
                TvFilterChip(
                    selected = filterVideo,
                    label = stringResource(R.string.category_video),
                    onClick = { filterVideo = !filterVideo },
                )
                TvFilterChip(
                    selected = filterDrm,
                    label = stringResource(R.string.category_drm),
                    onClick = { filterDrm = !filterDrm },
                )
                TvFilterChip(
                    selected = filterHwOnly,
                    label = stringResource(R.string.filter_hardware_only),
                    onClick = { filterHwOnly = !filterHwOnly },
                )
            }
        }

        if (state.isLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (audioResults.isEmpty() && videoResults.isEmpty() && drmResults.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = stringResource(R.string.no_search_results, state.query),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 32.dp),
                )
            }
        } else {
            val hasCodecs = audioResults.isNotEmpty() || videoResults.isNotEmpty()
            val warningPainter = if (hasCodecs) painterResource(R.drawable.ic_warning) else null
            val hardwarePainter =
                if (hasCodecs && showHwIcon) painterResource(R.drawable.ic_hardware) else null
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer().testTag("SearchList")
            ) {
                if (audioResults.isNotEmpty()) {
                    stickyHeader(key = "header_audio", contentType = "header") {
                        TvSearchHeader(stringResource(R.string.category_audio))
                    }
                    items(
                        count = audioResults.size,
                        key = { index -> "audio_${audioResults[index].id}" },
                        contentType = { "codec" },
                    ) { index ->
                        val item = audioResults[index]
                        val highlightedId =
                            remember(item.id, state.query, highlightColor) {
                                getHighlightedText(item.codecId, state.query, highlightColor)
                            }
                        val highlightedName =
                            remember(item.id, state.query, highlightColor) {
                                getHighlightedText(item.codecName, state.query, highlightColor)
                            }
                        TvCodecItem(
                            modifier = Modifier.animateItem(),
                            codec = item,
                            showHwIcon = showHwIcon,
                            highlightedId = highlightedId,
                            highlightedName = highlightedName,
                            warningPainter = warningPainter,
                            hardwarePainter = hardwarePainter,
                            onClick = onItemClick,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                            onShare = onShare,
                        )
                    }
                }

                if (videoResults.isNotEmpty()) {
                    stickyHeader(key = "header_video", contentType = "header") {
                        TvSearchHeader(stringResource(R.string.category_video))
                    }
                    items(
                        count = videoResults.size,
                        key = { index -> "video_${videoResults[index].id}" },
                        contentType = { "codec" },
                    ) { index ->
                        val item = videoResults[index]
                        val highlightedId =
                            remember(item.id, state.query, highlightColor) {
                                getHighlightedText(item.codecId, state.query, highlightColor)
                            }
                        val highlightedName =
                            remember(item.id, state.query, highlightColor) {
                                getHighlightedText(item.codecName, state.query, highlightColor)
                            }
                        TvCodecItem(
                            modifier = Modifier.animateItem(),
                            codec = item,
                            showHwIcon = showHwIcon,
                            highlightedId = highlightedId,
                            highlightedName = highlightedName,
                            warningPainter = warningPainter,
                            hardwarePainter = hardwarePainter,
                            onClick = onItemClick,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                            onShare = onShare,
                        )
                    }
                }

                if (drmResults.isNotEmpty()) {
                    stickyHeader(key = "header_drm", contentType = "header") {
                        TvSearchHeader(stringResource(R.string.category_drm))
                    }
                    items(
                        count = drmResults.size,
                        key = { index -> "drm_${drmResults[index].id}" },
                        contentType = { "drm" },
                    ) { index ->
                        val item = drmResults[index]
                        val highlightedName =
                            remember(item.id, state.query, highlightColor) {
                                getHighlightedText(item.drmName, state.query, highlightColor)
                            }
                        TvDrmItem(
                            modifier = Modifier.animateItem(),
                            drm = item,
                            highlightedName = highlightedName,
                            onClick = onItemClick,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                            onShare = onShare,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSearchHeader(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvSearchEmptyPreview() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState()
            TvSearchScreenContent(
                queryState = queryState,
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(),
                showHwIcon = true,
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onVoiceSearchClick = {},
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onRemoveHistory = {},
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvSearchHistoryPreview() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState()
            TvSearchScreenContent(
                queryState = queryState,
                resultState = SearchResultState(),
                suggestionState =
                    SearchSuggestionState(historySuggestions = objectListOf("h264", "vp9", "hevc")),
                showHwIcon = true,
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onVoiceSearchClick = {},
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onRemoveHistory = {},
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvSearchResultsPreview() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState("avc")
            TvSearchScreenContent(
                queryState = queryState,
                resultState =
                    SearchResultState(
                        query = "avc",
                        isQueryEmpty = false,
                        audioResults =
                            objectListOf(
                                CodecSimpleInfo(
                                    id = 0L,
                                    codecId = "audio/mp4a-latm",
                                    codecName = "OMX.google.aac.decoder",
                                    isAudio = true,
                                    isEncoder = false,
                                    isHardwareAccelereated = false,
                                )
                            ),
                        videoResults =
                            objectListOf(
                                CodecSimpleInfo(
                                    id = 1L,
                                    codecId = "video/avc",
                                    codecName = "c2.android.avc.decoder",
                                    isAudio = false,
                                    isEncoder = false,
                                    isHardwareAccelereated = true,
                                )
                            ),
                        drmResults =
                            objectListOf(
                                DrmSimpleInfo(
                                    id = 2L,
                                    drmName = "Widevine",
                                    drmUuid = UUID.randomUUID(),
                                )
                            ),
                    ),
                suggestionState = SearchSuggestionState(),
                showHwIcon = true,
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onVoiceSearchClick = {},
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onRemoveHistory = {},
            )
        }
    }
}
