package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.fastAny
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchSuggestionState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.utils.getActivity
import com.parseus.codecinfo.utils.isVoiceSearchAvailable

@Composable
fun ItemSearchBar(
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(),
    isWideScreen: Boolean = false,
    textMeasurer: TextMeasurer,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareDialogClick: () -> Unit
) {
    val context = LocalContext.current
    val resultState by viewModel.searchResultState.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    // This prevents the search bar from staying expanded
    // if the system autofocuses it on a fresh launch
    LaunchedEffect(Unit) {
        focusManager.clearFocus()
        active = false
    }

    LaunchedEffect(query) {
        viewModel.setSearchQuery(query)
    }

    val view = LocalView.current
    val settings by context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(active) {
        if (!active && settings.immersiveMode) {
            val window = context.getActivity()?.window ?: (view.context.getActivity())?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }

    val onQueryChangeStable: (String) -> Unit = remember { { query = it } }
    val onActiveChangeStable: (Boolean) -> Unit = remember { { active = it } }
    val onSearchStable: (String) -> Unit = remember(context, viewModel) { {
        viewModel.addToHistory(context, it)
    } }
    val onItemClickStable: (SimpleInfo) -> Unit = remember(context, query, viewModel, onItemClick) { { item ->
        viewModel.addToHistory(context, query)
        onItemClick(item)
    } }
    val onRemoveHistoryStable: (String) -> Unit = remember(context, viewModel) { {
        viewModel.removeFromHistory(context, it)
    } }

    ItemSearchBarContent(
        modifier = modifier,
        isWideScreen = isWideScreen,
        textMeasurer = textMeasurer,
        query = query,
        onQueryChange = onQueryChangeStable,
        active = active,
        onActiveChange = onActiveChangeStable,
        resultState = resultState,
        suggestionState = suggestionState,
        onSearch = onSearchStable,
        onItemClick = onItemClickStable,
        onRemoveHistory = onRemoveHistoryStable,
        onCopyName = onCopyName,
        onCopyDetails = onCopyDetails,
        onShare = onShare,
        onSettingsClick = onSettingsClick,
        onDeviceInfoClick = onDeviceInfoClick,
        onDeviceIssuesClick = onDeviceIssuesClick,
        onVoiceSearchClick = onVoiceSearchClick,
        onShareDialogClick = onShareDialogClick
    )
}

@Composable
fun ItemSearchBarContent(
    modifier: Modifier = Modifier,
    isWideScreen: Boolean = false,
    textMeasurer: TextMeasurer,
    query: String,
    onQueryChange: (String) -> Unit,
    active: Boolean,
    onActiveChange: (Boolean) -> Unit,
    resultState: SearchResultState,
    suggestionState: SearchSuggestionState,
    onSearch: (String) -> Unit,
    onItemClick: (SimpleInfo) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onDeviceIssuesClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onShareDialogClick: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val historyPainter = painterResource(R.drawable.ic_search_history)
    val closePainter = painterResource(R.drawable.ic_close)

    val showWarning by remember {
        mutableStateOf(DEVICE_PROBLEMS_DB.fastAny { it.isAffected(context, null) })
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .focusable(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (isWideScreen) {
            DockedSearchBar(
                modifier = modifier.fillMaxWidth(),
                inputField = {
                    SearchInputField(
                        isWideScreen = isWideScreen,
                        query = query,
                        onQueryChange = onQueryChange,
                        onSearch = onSearch,
                        focusManager = focusManager,
                        keyboardController = keyboardController,
                        active = active,
                        onActiveChange = onActiveChange,
                        closePainter = closePainter,
                        onVoiceSearchClick = onVoiceSearchClick,
                        showWarning = showWarning,
                        onDeviceIssuesClick = onDeviceIssuesClick,
                        onDeviceInfoClick = onDeviceInfoClick,
                        onSettingsClick = onSettingsClick,
                        onShareDialogClick = onShareDialogClick
                    )
                },
                expanded = active,
                onExpandedChange = onActiveChange,
                content = {
                    SearchBarResults(
                        query = query,
                        suggestionState = suggestionState,
                        resultState = resultState,
                        textMeasurer = textMeasurer,
                        onItemClick = onItemClick,
                        onCopyName = onCopyName,
                        onCopyDetails = onCopyDetails,
                        onShare = onShare,
                        historyPainter = historyPainter,
                        onRemoveHistory = onRemoveHistory,
                        onQueryChange = onQueryChange,
                        onSearch = onSearch
                    )
                }
            )
        } else {
            SearchBar(
                modifier = Modifier.fillMaxWidth(),
                inputField = {
                    SearchInputField(
                        isWideScreen = isWideScreen,
                        query = query,
                        onQueryChange = onQueryChange,
                        onSearch = onSearch,
                        focusManager = focusManager,
                        keyboardController = keyboardController,
                        active = active,
                        onActiveChange = onActiveChange,
                        closePainter = closePainter,
                        onVoiceSearchClick = onVoiceSearchClick,
                        showWarning = showWarning,
                        onDeviceIssuesClick = onDeviceIssuesClick,
                        onDeviceInfoClick = onDeviceInfoClick,
                        onSettingsClick = onSettingsClick,
                        onShareDialogClick = onShareDialogClick
                    )
                },
                expanded = active,
                onExpandedChange = onActiveChange,
                content = {
                    SearchBarResults(
                        query = query,
                        suggestionState = suggestionState,
                        resultState = resultState,
                        textMeasurer = textMeasurer,
                        onItemClick = onItemClick,
                        onCopyName = onCopyName,
                        onCopyDetails = onCopyDetails,
                        onShare = onShare,
                        historyPainter = historyPainter,
                        onRemoveHistory = onRemoveHistory,
                        onQueryChange = onQueryChange,
                        onSearch = onSearch
                    )
                }
            )
        }
    }
}

@Composable
private fun SearchBarResults(
    query: String,
    suggestionState: SearchSuggestionState,
    resultState: SearchResultState,
    textMeasurer: TextMeasurer,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    historyPainter: Painter,
    onRemoveHistory: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit
) {
    val isQueryEmpty = remember(query) { query.isEmpty() }

    AnimatedContent(
        targetState = isQueryEmpty,
        label = "SearchContent"
    ) { empty ->
        if (empty && suggestionState.historySuggestions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (!empty && resultState.query == query) {
            SearchScreen(
                state = resultState,
                textMeasurer = textMeasurer,
                onItemClick = onItemClick,
                onCopyName = onCopyName,
                onCopyDetails = onCopyDetails,
                onShare = onShare
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (suggestionState.historySuggestions.isNotEmpty() && empty) {
                    item { SuggestionHeader(stringResource(R.string.search_history)) }
                    items(
                        count = suggestionState.historySuggestions.size,
                        key = { "history_${suggestionState.historySuggestions[it]}" }
                    ) { index ->
                        val historyItem = suggestionState.historySuggestions[index]
                        SuggestionItem(
                            text = historyItem,
                            painter = historyPainter,
                            onRemove = { onRemoveHistory(historyItem) },
                            onClick = { onQueryChange(historyItem); onSearch(historyItem) }
                        )
                    }
                    item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SearchInputField(
    isWideScreen: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?,
    active: Boolean,
    onActiveChange: (Boolean) -> Unit,
    closePainter: Painter,
    onVoiceSearchClick: () -> Unit,
    showWarning: Boolean,
    onDeviceIssuesClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShareDialogClick: () -> Unit
) {
    SearchBarDefaults.InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = {
            onSearch(it)
            focusManager.clearFocus()
            keyboardController?.hide()
        },
        expanded = active,
        onExpandedChange = onActiveChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("SearchField"),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = {
            TooltipIconButton(
                painter = painterResource(if (active) R.drawable.ic_back else R.drawable.ic_search),
                contentDescription = stringResource(if (active) R.string.action_back else R.string.action_search)
            ) {
                if (active) onActiveChange(false)
            }
        },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (active && query.isNotEmpty()) {
                    TooltipIconButton(
                        painter = closePainter,
                        contentDescription = stringResource(R.string.action_clear)
                    ) {
                        onQueryChange("")
                    }
                } else {
                    val context = LocalContext.current
                    val isVoiceSearchAvailable = rememberSaveable(context) {
                        context.isVoiceSearchAvailable()
                    }
                    if (isVoiceSearchAvailable) {
                        TooltipIconButton(
                            painter = painterResource(R.drawable.ic_voice_search),
                            contentDescription = stringResource(R.string.action_voice_search),
                            onClick = onVoiceSearchClick
                        )
                    }
                    if (!isWideScreen) {
                        GlobalActions(showWarning, onDeviceIssuesClick, onDeviceInfoClick, onSettingsClick, onShareDialogClick)
                    }
                }
            }
        },
    )
}

@Composable
fun GlobalActions(
    showWarning: Boolean,
    onDeviceIssuesClick: () -> Unit,
    onDeviceInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShareDialogClick: (() -> Unit)? = null
) {
    if (showWarning) {
        TooltipIconButton(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = stringResource(R.string.action_warning),
            onClick = onDeviceIssuesClick
        )
    }
    TooltipIconButton(
        painter = painterResource(R.drawable.ic_device_info),
        contentDescription = stringResource(R.string.device_info),
        onClick = onDeviceInfoClick
    )
    onShareDialogClick?.let {
        TooltipIconButton(
            painter = painterResource(R.drawable.ic_share),
            contentDescription = stringResource(R.string.action_share),
            onClick = it
        )
    }
    TooltipIconButton(
        painter = painterResource(R.drawable.ic_settings),
        contentDescription = stringResource(R.string.action_settings),
        onClick = onSettingsClick,
        modifier = Modifier.testTag("SettingsButton")
    )
}

@Composable
private fun SuggestionHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(16.dp)
            .semantics {
                heading()
            },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SuggestionItem(
    text: String,
    painter: Painter,
    onRemove: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val removeLabel = stringResource(R.string.action_clear)

    ListItem(
        headlineContent = { Text(text) },
        leadingContent = { Icon(painter, contentDescription = null) },
        trailingContent = onRemove?.let {
            {
                IconButton(onClick = it) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = removeLabel)
                }
            }
        },
        modifier = Modifier
            .clickable(
                onClickLabel = stringResource(R.string.action_search),
                onClick = onClick
            )
            .semantics {
                if (onRemove != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(
                            label = removeLabel,
                            action = { onRemove(); true }
                        )
                    )
                }
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun TooltipIconButton(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tooltipText: String? = contentDescription,
    onClick: () -> Unit,
) {
    if (tooltipText != null) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above
            ),
            tooltip = {
                PlainTooltip {
                    Text(text = tooltipText)
                }
            },
            state = rememberTooltipState(isPersistent = false)
        ) {
            IconButton(
                onClick = onClick,
                modifier = modifier.semantics(mergeDescendants = true) {}
            ) {
                Icon(painter = painter, contentDescription = contentDescription)
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier.semantics(mergeDescendants = true) {}
        ) {
            Icon(painter = painter, contentDescription = contentDescription)
        }
    }
}


@Preview(name = "Inactive state")
@Preview(name = "Inactive state - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewItemSearchBarInactive() {
    CodecInfoTheme {
        Surface {
            ItemSearchBarContent(
                query = "", onQueryChange = {}, active = false, onActiveChange = {},
                textMeasurer = rememberTextMeasurer(),
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(),
                onSearch = {}, onItemClick = {}, onRemoveHistory = {},
                onCopyName = {}, onCopyDetails = {}, onShare = {},
                onSettingsClick = {}, onDeviceInfoClick = {}, onDeviceIssuesClick = {},
                onVoiceSearchClick = {}, onShareDialogClick = {}
            )
        }
    }
}

@Preview(name = "Active - no history")
@Composable
private fun PreviewItemSearchBarActiveEmpty() {
    CodecInfoTheme {
        Surface {
            ItemSearchBarContent(
                query = "", onQueryChange = {}, active = true, onActiveChange = {},
                textMeasurer = rememberTextMeasurer(),
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(),
                onSearch = {}, onItemClick = {}, onRemoveHistory = {},
                onCopyName = {}, onCopyDetails = {}, onShare = {},
                onSettingsClick = {}, onDeviceInfoClick = {}, onDeviceIssuesClick = {},
                onVoiceSearchClick = {}, onShareDialogClick = {}
            )
        }
    }
}

@Preview(name = "Active - with history")
@Composable
private fun PreviewItemSearchBarWithHistory() {
    CodecInfoTheme {
        Surface {
            ItemSearchBarContent(
                query = "", onQueryChange = {}, active = true, onActiveChange = {},
                textMeasurer = rememberTextMeasurer(),
                resultState = SearchResultState(),
                suggestionState = SearchSuggestionState(
                    historySuggestions = objectListOf("h264", "vp9", "hevc")
                ),
                onSearch = {}, onItemClick = {}, onRemoveHistory = {},
                onCopyName = {}, onCopyDetails = {}, onShare = {},
                onSettingsClick = {}, onDeviceInfoClick = {}, onDeviceIssuesClick = {},
                onVoiceSearchClick = {}, onShareDialogClick = {}
            )
        }
    }
}

@Preview(name = "Active - with results")
@Composable
private fun PreviewItemSearchBarWithResults() {
    CodecInfoTheme {
        Surface {
            ItemSearchBarContent(
                query = "av1", onQueryChange = {}, active = true, onActiveChange = {},
                resultState = SearchResultState(
                    query = "av1",
                    isQueryEmpty = false,
                    audioResults = emptyObjectList(),
                    videoResults = objectListOf(
                        CodecSimpleInfo(
                            id = 0L,
                            codecId = "video/av01",
                            codecName = "c2.android.av1.decoder",
                            isAudio = false,
                            isEncoder = false,
                            isHardwareAccelereated = false
                        )
                    ),
                    drmResults = emptyObjectList()
                ),
                suggestionState = SearchSuggestionState(),
                textMeasurer = rememberTextMeasurer(),
                onSearch = {}, onItemClick = {}, onRemoveHistory = {},
                onCopyName = {}, onCopyDetails = {}, onShare = {},
                onSettingsClick = {}, onDeviceInfoClick = {}, onDeviceIssuesClick = {},
                onVoiceSearchClick = {}, onShareDialogClick = {}
            )
        }
    }
}
