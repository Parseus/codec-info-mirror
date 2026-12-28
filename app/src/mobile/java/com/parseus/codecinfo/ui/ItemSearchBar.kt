package com.parseus.codecinfo.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.LocalIsPrecisePointer
import com.parseus.codecinfo.utils.getCachedVoiceSearchAvailable
import com.parseus.codecinfo.utils.isVoiceSearchAvailable
import com.parseus.codecinfo.utils.sanitizeSearchQuery
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchSuggestionState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DRAG_TARGET_BORDER_WIDTH = 2.dp
private const val DRAG_TARGET_SCRIM_ALPHA = 0.08f

@Composable
fun ItemSearchBar(
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareDialogClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(),
    searchListState: SearchListState = rememberSearchListState(),
    isWideScreen: Boolean = false,
    showWarning: Boolean = false,
    selectedItem: SimpleInfo? = null,
    scrollBehavior: SearchBarScrollBehavior? = null,
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val coroutineScope = rememberCoroutineScope()
    val resultState by viewModel.searchResultState.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()
    val immersiveMode by
        remember(context) {
                context.settingsRepository.settingsStateFlow
                    .map { it.immersiveMode }
                    .distinctUntilChanged()
            }
            .collectAsState(
                initial =
                    remember(context) { context.settingsRepository.getSettingsSync().immersiveMode }
            )

    val shouldStartExpanded = remember(viewModel) { viewModel.isSearchExpanded }
    val searchBarState =
        rememberSearchBarState(
            initialValue =
                if (shouldStartExpanded) SearchBarValue.Expanded else SearchBarValue.Collapsed
        )
    val queryState = viewModel.queryState

    val focusManager = LocalFocusManager.current
    // Prevent the search bar from staying expanded if the system autofocuses it on fresh launch.
    LaunchedEffect(Unit) {
        if (!shouldStartExpanded) {
            focusManager.clearFocus()
            if (searchBarState.currentValue != SearchBarValue.Collapsed) {
                searchBarState.animateToCollapsed()
            }
        }
    }

    // Lazily initialize search data, expand on external query changes, and handle external expand
    // requests (ACTION_SEARCH, ACTION_PROCESS_TEXT, voice search, Ctrl+V).
    val selection = LocalExportSelection.current
    LaunchedEffect(searchBarState, queryState, viewModel, context, selection) {
        launch {
            snapshotFlow {
                val expanded = searchBarState.targetValue == SearchBarValue.Expanded
                expanded to (expanded || queryState.text.isNotEmpty())
            }
                .distinctUntilChanged()
                .collect { state ->
                    selection?.setSearchExpanded(state.first)
                    viewModel.isSearchExpanded = state.first
                    if (state.second) {
                        viewModel.initData(context)
                    }
                }
        }
        launch {
            snapshotFlow { queryState.text.toString() }
                .distinctUntilChanged()
                .drop(1)
                .collect { text ->
                    if (
                        text.isNotEmpty() && searchBarState.targetValue == SearchBarValue.Collapsed
                    ) {
                        searchBarState.animateToExpanded()
                    }
                }
        }
        launch {
            viewModel.expandRequests.collect {
                if (searchBarState.targetValue == SearchBarValue.Collapsed) {
                    searchBarState.animateToExpanded()
                }
            }
        }
    }

    // Re-apply immersive mode when collapsing the search bar.
    LaunchedEffect(searchBarState, activity, immersiveMode) {
        if (!immersiveMode) return@LaunchedEffect
        var wasExpanded = false
        snapshotFlow { searchBarState.currentValue == SearchBarValue.Expanded }
            .distinctUntilChanged()
            .collect { expanded ->
                if (expanded) {
                    wasExpanded = true
                } else if (wasExpanded) {
                    wasExpanded = false
                    activity?.window?.let { window ->
                        val insetsController =
                            WindowCompat.getInsetsController(window, window.decorView)
                        insetsController.hide(WindowInsetsCompat.Type.systemBars())
                        insetsController.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }
            }
    }

    ItemSearchBarContent(
        searchListState = searchListState,
        modifier = modifier,
        isWideScreen = isWideScreen,
        showWarning = showWarning,
        selectedItem = selectedItem,
        scrollBehavior = scrollBehavior,
        queryState = queryState,
        searchBarState = searchBarState,
        resultState = resultState,
        suggestionState = suggestionState,
        onSearch = { viewModel.addToHistory(context, it) },
        onDropQuery = { query ->
            viewModel.setSearchQuery(query)
            viewModel.addToHistory(context, query)
            viewModel.requestExpand()
        },
        onClearQuery = { viewModel.clearSearchQuery() },
        onItemClick = { item ->
            viewModel.addToHistory(context, queryState.text.toString())
            viewModel.isSearchExpanded = false
            coroutineScope.launch { searchBarState.animateToCollapsed() }
            onItemClick(item)
        },
        onRemoveHistory = { viewModel.removeFromHistory(context, it) },
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onShare = onShare,
        onSettingsClick = onSettingsClick,
        onDeviceInfoClick = onDeviceInfoClick,
        onDeviceIssuesClick = onDeviceIssuesClick,
        onVoiceSearchClick = onVoiceSearchClick,
        onShareDialogClick = onShareDialogClick,
        showFullscreenAction = showFullscreenAction,
        isFullscreenMode = isFullscreenMode,
        onToggleFullscreen = onToggleFullscreen,
    )
}

@Composable
fun ItemSearchBarContent(
    queryState: TextFieldState,
    searchBarState: SearchBarState,
    resultState: SearchResultState,
    suggestionState: SearchSuggestionState,
    onSearch: (String) -> Unit,
    onClearQuery: () -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareDialogClick: () -> Unit,
    modifier: Modifier = Modifier,
    searchListState: SearchListState = rememberSearchListState(),
    isWideScreen: Boolean = false,
    showWarning: Boolean = false,
    selectedItem: SimpleInfo? = null,
    scrollBehavior: SearchBarScrollBehavior? = null,
    onDropQuery: (String) -> Unit = {},
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()

    val historyPainter = painterResource(R.drawable.ic_search_history)
    val closePainter = painterResource(R.drawable.ic_close)

    val inputField: @Composable () -> Unit = {
        SearchInputField(
            queryState = queryState,
            searchBarState = searchBarState,
            onSearch = onSearch,
            onClearQuery = onClearQuery,
            onCollapse = { coroutineScope.launch { searchBarState.animateToCollapsed() } },
            closePainter = closePainter,
            onVoiceSearchClick = onVoiceSearchClick,
            onDropQuery = onDropQuery,
        )
    }

    val resultsContent: @Composable ColumnScope.() -> Unit = {
        SearchBarResults(
            searchListState = searchListState,
            query = queryState.text.toString(),
            suggestionState = suggestionState,
            resultState = resultState,
            selectedItem = selectedItem,
            onItemClick = onItemClick,
            onCopyName = onCopyName,
            onCopyDetails = onCopyDetails,
            onShare = onShare,
            historyPainter = historyPainter,
            onRemoveHistory = onRemoveHistory,
            onSelectHistory = { historyItem ->
                queryState.setTextAndPlaceCursorAtEnd(historyItem)
                onSearch(historyItem)
            },
            onDropQuery = onDropQuery,
        )
    }

    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val useDockedSearchBar =
        isWideScreen &&
            windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

    val appBarColors = SearchBarDefaults.appBarWithSearchColors()
    val searchBarActions: @Composable RowScope.() -> Unit = {
        if (isWideScreen) {
            GlobalActions(
                showWarning = showWarning,
                onDeviceIssuesClick = onDeviceIssuesClick,
                onDeviceInfoClick = onDeviceInfoClick,
                onSettingsClick = onSettingsClick,
                onShareDialogClick = onShareDialogClick,
                showFullscreenAction = showFullscreenAction,
                isFullscreenMode = isFullscreenMode,
                onToggleFullscreen = onToggleFullscreen,
            )
        } else {
            TooltipIconButton(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.action_settings),
                onClick = onSettingsClick,
                modifier = Modifier.testTag("SettingsButton"),
            )
            CompactOverflowActionsMenu(
                showWarning = showWarning,
                onDeviceIssuesClick = onDeviceIssuesClick,
                onDeviceInfoClick = onDeviceInfoClick,
                onShareDialogClick = onShareDialogClick,
                showFullscreenAction = showFullscreenAction,
                isFullscreenMode = isFullscreenMode,
                onToggleFullscreen = onToggleFullscreen,
            )
        }
    }

    if (scrollBehavior != null) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SearchBarTopInsetSpacer(
                scrollBehavior = scrollBehavior,
                colors = appBarColors,
            )
            AppBarWithSearch(
                state = searchBarState,
                inputField = inputField,
                modifier = modifier,
                colors = appBarColors,
                windowInsets = SearchBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
                actions = searchBarActions,
            )
        }
    } else {
        AppBarWithSearch(
            state = searchBarState,
            inputField = inputField,
            modifier = modifier,
            colors = appBarColors,
            actions = searchBarActions,
        )
    }

    val expandedSearchBarModifier = Modifier.semantics { testTagsAsResourceId = true }
    if (useDockedSearchBar) {
        ExpandedDockedSearchBarWithGap(
            state = searchBarState,
            inputField = inputField,
            modifier = expandedSearchBarModifier,
            content = resultsContent,
        )
    } else {
        ExpandedFullScreenSearchBar(
            state = searchBarState,
            inputField = inputField,
            modifier = expandedSearchBarModifier,
            content = resultsContent,
        )
    }
}

@Composable
private fun SearchBarTopInsetSpacer(
    scrollBehavior: SearchBarScrollBehavior,
    colors: AppBarWithSearchColors,
) {
    val useScrolledColor by
        remember(scrollBehavior) {
            computedStateOf {
                val state = scrollBehavior.scrollState
                val limit = state.scrollOffsetLimit
                val isBarVisible = limit == 0f || state.scrollOffset > limit + 0.5f
                val overlappedFraction =
                    if (limit != 0f) {
                        1f - ((limit - state.contentOffset).coerceIn(limit, 0f) / limit)
                    } else {
                        0f
                    }
                isBarVisible && overlappedFraction > 0.01f
            }
        }
    val containerColor =
        animateColorAsState(
            targetValue =
                if (useScrolledColor) colors.scrolledAppBarContainerColor
                else colors.appBarContainerColor,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "searchBarTopInsetColor",
        )
    Spacer(
        modifier =
            Modifier.fillMaxWidth()
                .windowInsetsTopHeight(SearchBarDefaults.windowInsets)
                .drawBehind { drawRect(containerColor.value) }
    )
}

@Composable
private fun SearchBarResults(
    searchListState: SearchListState,
    query: String,
    suggestionState: SearchSuggestionState,
    resultState: SearchResultState,
    selectedItem: SimpleInfo?,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    historyPainter: Painter,
    onRemoveHistory: (String) -> Unit,
    onSelectHistory: (String) -> Unit,
    onDropQuery: (String) -> Unit = {},
) {
    val isQueryEmpty = query.isEmpty()
    var isDragHovered by remember { mutableStateOf(false) }
    val currentOnDropQuery by rememberUpdatedState(onDropQuery)
    val resultsDropTarget = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isDragHovered = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isDragHovered = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDragHovered = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragHovered = false
                val droppedQuery =
                    extractDroppedSearchQuery(event.toAndroidDragEvent().clipData) ?: return false
                currentOnDropQuery(droppedQuery)
                return true
            }
        }
    }
    val dragOverlayColor =
        animateColorAsState(
            targetValue =
                if (isDragHovered) {
                    MaterialTheme.colorScheme.primary.copy(alpha = DRAG_TARGET_SCRIM_ALPHA)
                } else {
                    Color.Transparent
                },
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "searchResultsDragOverlayColor",
        )

    AnimatedContent(
        targetState = isQueryEmpty,
        modifier =
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        ClipDescription.MIMETYPE_TEXT_PLAIN in event.mimeTypes()
                    },
                    target = resultsDropTarget,
                )
                .drawWithContent {
                    drawContent()
                    val color = dragOverlayColor.value
                    if (color.alpha > 0f) {
                        drawRect(color)
                    }
                },
        label = "SearchContent",
    ) { empty ->
        if (empty && suggestionState.historySuggestions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (!empty && resultState.query == query) {
            SearchScreen(
                searchListState = searchListState,
                state = resultState,
                selectedItem = selectedItem,
                onItemClick = onItemClick,
                onCopyName = onCopyName,
                onCopyDetails = onCopyDetails,
                onShare = onShare,
            )
        } else {
            val historyListState = rememberLazyListState()
            val hingeSplit = rememberVerticalHingeSplit()
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment =
                    if (hingeSplit != null) Alignment.TopStart else Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = historyListState,
                    modifier =
                        (if (hingeSplit != null) {
                                Modifier.width(hingeSplit.startPaneWidth).fillMaxHeight()
                            } else {
                                Modifier.widthIn(max = 840.dp).fillMaxSize()
                            })
                            .verticalInteractiveScrollbar(historyListState)
                            .focusRestorer(),
                ) {
                    if (suggestionState.historySuggestions.isNotEmpty() && empty) {
                        item(key = "history_header", contentType = "header") {
                            SuggestionHeader(stringResource(R.string.search_history))
                        }
                        items(
                            count = suggestionState.historySuggestions.size,
                            key = { "history_${suggestionState.historySuggestions[it]}" },
                            contentType = { "history" },
                        ) { index ->
                            val historyItem = suggestionState.historySuggestions[index]
                            SuggestionItem(
                                text = historyItem,
                                painter = historyPainter,
                                onRemove = { onRemoveHistory(historyItem) },
                                onClick = { onSelectHistory(historyItem) },
                            )
                        }
                        item(key = "history_divider", contentType = "divider") {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchInputField(
    queryState: TextFieldState,
    searchBarState: SearchBarState,
    onSearch: (String) -> Unit,
    onClearQuery: () -> Unit,
    onCollapse: () -> Unit,
    closePainter: Painter,
    onVoiceSearchClick: () -> Unit,
    onDropQuery: (String) -> Unit = {},
) {
    // Resolve inside SearchInputField so they bind to the Dialog/Popup window when expanded.
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isExpanded = searchBarState.targetValue == SearchBarValue.Expanded

    var isPlainTextDragActive by remember { mutableStateOf(false) }
    var isDragEntered by remember { mutableStateOf(false) }
    val currentOnDropQuery by rememberUpdatedState(onDropQuery)
    val plainTextDragTracker = remember {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                isPlainTextDragActive = true
            }

            override fun onEnded(event: DragAndDropEvent) {
                isPlainTextDragActive = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean = false
        }
    }
    val receiveContentListener = remember {
        object : ReceiveContentListener {
            override fun onDragEnter() {
                isDragEntered = true
            }

            override fun onDragExit() {
                isDragEntered = false
            }

            override fun onDragEnd() {
                isDragEntered = false
            }

            override fun onReceive(transferableContent: TransferableContent): TransferableContent? {
                isDragEntered = false
                val isPlainTextDrop =
                    transferableContent.source == TransferableContent.Source.DragAndDrop &&
                        transferableContent.hasMediaType(MediaType.PlainText)
                return if (isPlainTextDrop) {
                    extractDroppedSearchQuery(transferableContent.clipEntry.clipData)
                        ?.let(currentOnDropQuery)
                    null
                } else {
                    transferableContent
                }
            }
        }
    }
    val isDragHovered = isPlainTextDragActive && isDragEntered
    val dragBorderColor =
        animateColorAsState(
            targetValue =
                if (isDragHovered) MaterialTheme.colorScheme.primary else Color.Transparent,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "searchInputDragBorderColor",
        )
    val inputFieldShape = SearchBarDefaults.inputFieldShape
    val appName = stringResource(R.string.app_name)

    SearchBarDefaults.InputField(
        textFieldState = queryState,
        searchBarState = searchBarState,
        onSearch = {
            onSearch(it)
            focusManager.clearFocus()
            keyboardController?.hide()
        },
        modifier =
            Modifier.fillMaxWidth()
                .filterOwnProcessTextContextMenu(appName)
                // Placed before contentReceiver so MIME-type filtering controls the hover border
                // while contentReceiver intercepts drops before BasicTextField inserts raw text.
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        ClipDescription.MIMETYPE_TEXT_PLAIN in event.mimeTypes()
                    },
                    target = plainTextDragTracker,
                )
                .contentReceiver(receiveContentListener)
                .drawWithCache {
                    val outline = inputFieldShape.createOutline(size, layoutDirection, this)
                    val stroke = Stroke(width = DRAG_TARGET_BORDER_WIDTH.toPx())
                    onDrawWithContent {
                        drawContent()
                        val color = dragBorderColor.value
                        if (color.alpha > 0f) {
                            drawOutline(
                                outline = outline,
                                color = color,
                                style = stroke,
                            )
                        }
                    }
                }
                .testTag("SearchField"),
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            if (isExpanded) {
                TooltipIconButton(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onCollapse,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            }
        },
        trailingIcon = {
            if (isExpanded && queryState.text.isNotEmpty()) {
                TooltipIconButton(
                    painter = closePainter,
                    contentDescription = stringResource(R.string.action_clear),
                    onClick = onClearQuery,
                )
            } else {
                val context = LocalContext.current
                val isVoiceSearchAvailable by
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
                if (isVoiceSearchAvailable) {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_voice_search),
                        contentDescription = stringResource(R.string.action_voice_search),
                        onClick = onVoiceSearchClick,
                    )
                }
            }
        },
    )
}

@Composable
private fun CompactOverflowActionsMenu(
    showWarning: Boolean,
    onDeviceIssuesClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onShareDialogClick: () -> Unit,
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val moreLabel = stringResource(R.string.action_more_options)
    val configuration = LocalConfiguration.current
    val hasPhysicalKeyboard =
        (configuration.keyboard == Configuration.KEYBOARD_QWERTY) &&
            (configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES)
    val showKeyboardShortcuts = hasPhysicalKeyboard || LocalIsPrecisePointer.current
    val hasFullscreenItem = showFullscreenAction && onToggleFullscreen != null

    Box {
        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = {
                PlainTooltip {
                    Text(text = moreLabel)
                }
            },
            state = rememberTooltipState(isPersistent = false),
        ) {
            IconButton(
                onClick = { expanded = true },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                BadgedBox(
                    badge = {
                        if (showWarning) {
                            Badge()
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert),
                        contentDescription = moreLabel,
                    )
                }
            }
        }

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            val groupCount = if (showWarning) 2 else 1
            var groupIndex = 0

            if (showWarning) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = groupIndex++, count = groupCount)
                ) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onDeviceIssuesClick()
                        },
                        text = { Text(stringResource(R.string.action_warning)) },
                        shape = MenuDefaults.standaloneItemShape,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                    )
                }
                Spacer(Modifier.height(MenuDefaults.GroupSpacing))
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = groupIndex, count = groupCount)
            ) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onDeviceInfoClick()
                    },
                    text = { Text(stringResource(R.string.device_info)) },
                    shape = MenuDefaults.leadingItemShape,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_device_info), null) },
                    trailingContent =
                        if (showKeyboardShortcuts) {
                            { Text(stringResource(R.string.keyboard_key_ctrl_i)) }
                        } else null,
                )
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onShareDialogClick()
                    },
                    text = { Text(stringResource(R.string.action_share)) },
                    shape =
                        if (hasFullscreenItem) MenuDefaults.middleItemShape
                        else MenuDefaults.trailingItemShape,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_share), null) },
                    trailingContent =
                        if (showKeyboardShortcuts) {
                            { Text(stringResource(R.string.keyboard_key_ctrl_s)) }
                        } else null,
                )
                if (hasFullscreenItem) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onToggleFullscreen()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isFullscreenMode) R.string.action_exit_fullscreen
                                    else R.string.action_enter_fullscreen
                                )
                            )
                        },
                        shape = MenuDefaults.trailingItemShape,
                        leadingIcon = {
                            Icon(
                                painterResource(
                                    if (isFullscreenMode) R.drawable.ic_fullscreen_exit
                                    else R.drawable.ic_fullscreen
                                ),
                                null,
                            )
                        },
                        trailingContent =
                            if (showKeyboardShortcuts) {
                                { Text(stringResource(R.string.keyboard_key_f11)) }
                            } else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalActions(
    showWarning: Boolean,
    onDeviceIssuesClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShareDialogClick: (() -> Unit)? = null,
    showFullscreenAction: Boolean = false,
    isFullscreenMode: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    if (showWarning) {
        TooltipIconButton(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = stringResource(R.string.action_warning),
            onClick = onDeviceIssuesClick,
        )
    }
    TooltipIconButton(
        painter = painterResource(R.drawable.ic_device_info),
        contentDescription = stringResource(R.string.device_info),
        onClick = onDeviceInfoClick,
    )
    onShareDialogClick?.let {
        TooltipIconButton(
            painter = painterResource(R.drawable.ic_share),
            contentDescription = stringResource(R.string.action_share),
            onClick = it,
        )
    }
    if (showFullscreenAction && onToggleFullscreen != null) {
        TooltipIconButton(
            painter =
                painterResource(
                    if (isFullscreenMode) R.drawable.ic_fullscreen_exit
                    else R.drawable.ic_fullscreen
                ),
            contentDescription =
                stringResource(
                    if (isFullscreenMode) R.string.action_exit_fullscreen
                    else R.string.action_enter_fullscreen
                ),
            onClick = onToggleFullscreen,
        )
    }
    TooltipIconButton(
        painter = painterResource(R.drawable.ic_settings),
        contentDescription = stringResource(R.string.action_settings),
        onClick = onSettingsClick,
        modifier = Modifier.testTag("SettingsButton"),
    )
}

@Composable
private fun SuggestionHeader(text: String) {
    Text(
        text = text,
        modifier =
            Modifier.padding(16.dp).semantics {
                heading()
            },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SuggestionItem(
    text: String,
    painter: Painter,
    onRemove: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val removeLabel = stringResource(R.string.action_clear)
    val searchLabel = stringResource(R.string.action_search)

    ListItem(
        onClick = onClick,
        leadingContent = { Icon(painter, contentDescription = null) },
        trailingContent =
            onRemove?.let {
                {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = removeLabel,
                        onClick = it,
                    )
                }
            },
        modifier =
            Modifier.pointerHoverIcon(PointerIcon.Hand).semantics {
                onClick(label = searchLabel, action = null)
                if (onRemove != null) {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(
                                label = removeLabel,
                                action = {
                                    onRemove()
                                    true
                                },
                            )
                        )
                }
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(text)
    }
}

@Composable
fun TooltipIconButton(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tooltipText: String? = contentDescription,
    anchorPosition: TooltipAnchorPosition = TooltipAnchorPosition.Below,
    onClick: () -> Unit,
) {
    if (tooltipText != null) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchorPosition),
            tooltip = {
                PlainTooltip {
                    Text(text = tooltipText)
                }
            },
            state = rememberTooltipState(isPersistent = false),
            modifier = modifier,
        ) {
            IconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                Icon(painter = painter, contentDescription = contentDescription)
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = modifier.semantics(mergeDescendants = true) {},
        ) {
            Icon(painter = painter, contentDescription = contentDescription)
        }
    }
}

private fun extractDroppedSearchQuery(clipData: ClipData?): String? {
    val rawText =
        if (clipData == null) {
            null
        } else {
            try {
                buildString {
                    for (i in 0 until clipData.itemCount) {
                        val text = clipData.getItemAt(i)?.text
                        if (!text.isNullOrBlank()) {
                            if (isNotEmpty()) append(' ')
                            append(text)
                        }
                    }
                }
            } catch (_: RuntimeException) {
                null
            }
        }
    return sanitizeSearchQuery(rawText)
}

@Preview(name = "Inactive state")
@Preview(name = "Inactive state - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@PreviewFontScale
@Composable
private fun PreviewItemSearchBarInactive() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState()
            ItemSearchBarContent(
                queryState = queryState,
                searchBarState = rememberSearchBarState(SearchBarValue.Collapsed),
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(),
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onItemClick = {},
                onRemoveHistory = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onSettingsClick = {},
                onDeviceInfoClick = {},
                onDeviceIssuesClick = {},
                onVoiceSearchClick = {},
                onShareDialogClick = {},
            )
        }
    }
}

@Preview(name = "Active - no history")
@Composable
private fun PreviewItemSearchBarActiveEmpty() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState()
            ItemSearchBarContent(
                queryState = queryState,
                searchBarState = rememberSearchBarState(SearchBarValue.Expanded),
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(),
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onItemClick = {},
                onRemoveHistory = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onSettingsClick = {},
                onDeviceInfoClick = {},
                onDeviceIssuesClick = {},
                onVoiceSearchClick = {},
                onShareDialogClick = {},
            )
        }
    }
}

@Preview(name = "Active - with history")
@Composable
private fun PreviewItemSearchBarWithHistory() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState()
            ItemSearchBarContent(
                queryState = queryState,
                searchBarState = rememberSearchBarState(SearchBarValue.Expanded),
                resultState = SearchResultState(),
                suggestionState =
                    SearchSuggestionState(historySuggestions = objectListOf("h264", "vp9", "hevc")),
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onItemClick = {},
                onRemoveHistory = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onSettingsClick = {},
                onDeviceInfoClick = {},
                onDeviceIssuesClick = {},
                onVoiceSearchClick = {},
                onShareDialogClick = {},
            )
        }
    }
}

@Preview(name = "Active - with results")
@Composable
private fun PreviewItemSearchBarWithResults() {
    CodecInfoTheme {
        Surface {
            val queryState = rememberTextFieldState("av1")
            ItemSearchBarContent(
                queryState = queryState,
                searchBarState = rememberSearchBarState(SearchBarValue.Expanded),
                resultState =
                    SearchResultState(
                        query = "av1",
                        isQueryEmpty = false,
                        audioResults = emptyObjectList(),
                        videoResults =
                            objectListOf(
                                CodecSimpleInfo(
                                    id = 0L,
                                    codecId = "video/av01",
                                    codecName = "c2.android.av1.decoder",
                                    isAudio = false,
                                    isEncoder = false,
                                    isHardwareAccelereated = false,
                                )
                            ),
                        drmResults = emptyObjectList(),
                    ),
                suggestionState = SearchSuggestionState(),
                onSearch = {},
                onClearQuery = { queryState.clearText() },
                onItemClick = {},
                onRemoveHistory = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
                onSettingsClick = {},
                onDeviceInfoClick = {},
                onDeviceIssuesClick = {},
                onVoiceSearchClick = {},
                onShareDialogClick = {},
            )
        }
    }
}
