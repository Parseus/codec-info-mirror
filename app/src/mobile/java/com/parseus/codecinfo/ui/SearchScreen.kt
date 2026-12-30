package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.objectListOf
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.SearchResultState
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SearchListState internal constructor(
    val listState: LazyListState,
    val filterAudio: MutableState<Boolean>,
    val filterVideo: MutableState<Boolean>,
    val filterDrm: MutableState<Boolean>,
    val filterHwOnly: MutableState<Boolean>,
)

@Composable
fun rememberSearchListState(): SearchListState {
    val listState = rememberLazyListState()
    val filterAudio = rememberSaveable { mutableStateOf(false) }
    val filterVideo = rememberSaveable { mutableStateOf(false) }
    val filterDrm = rememberSaveable { mutableStateOf(false) }
    val filterHwOnly = rememberSaveable { mutableStateOf(false) }
    return remember(listState, filterAudio, filterVideo, filterDrm, filterHwOnly) {
        SearchListState(listState, filterAudio, filterVideo, filterDrm, filterHwOnly)
    }
}

@Composable
fun SearchScreen(
    state: SearchResultState,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    selectedItemProvider: () -> SimpleInfo? = { null },
    showHwIcon: Boolean = true,
    searchListState: SearchListState = rememberSearchListState(),
    adaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    val context = LocalContext.current
    val resolvedShowHwIcon by
        if (LocalInspectionMode.current) {
            remember(showHwIcon) { mutableStateOf(showHwIcon) }
        } else {
            remember(context) {
                    context.settingsRepository.settingsStateFlow
                        .map { it.showHwIcon }
                        .distinctUntilChanged()
                }
                .collectAsStateWithLifecycle(
                    initialValue =
                        remember(context) {
                            context.settingsRepository.getSettingsSync().showHwIcon
                        }
                )
        }
    val isTwoPane = currentPaneDirective(adaptiveInfo).hasTwoPanes
    val hingeSplit = rememberVerticalHingeSplit(adaptiveInfo = adaptiveInfo)

    val listState = searchListState.listState
    var filterAudio by searchListState.filterAudio
    var filterVideo by searchListState.filterVideo
    var filterDrm by searchListState.filterDrm
    var filterHwOnly by searchListState.filterHwOnly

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

    val isAudioEmpty = audioResults.isEmpty()
    val isVideoEmpty = videoResults.isEmpty()
    val isDrmEmpty = drmResults.isEmpty()
    val areResultsEmpty = isAudioEmpty && isVideoEmpty && isDrmEmpty
    val exportItems = remember(filteredResults) {
        audioResults.asList() + videoResults.asList() + drmResults.asList()
    }
    val selection = LocalExportSelection.current?.takeIf { it.searching }
    if (selection != null && !state.isLoading) {
        val key = "search:$filterAudio:$filterVideo:$filterDrm:$filterHwOnly:${state.query}"
        SideEffect(selection, key, exportItems) { selection.bind(key, exportItems) }
    }

    val showFilterChips = !state.isQueryEmpty && !state.isLoading && hasAnyRawResults
    val resultsList: @Composable (Modifier) -> Unit = { listModifier ->
        if (state.isLoading && areResultsEmpty) {
            val loadingDescription =
                stringResource(R.string.loading_search_results_content_description)
            Box(
                modifier = listModifier.padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator(
                    modifier = Modifier.semantics { contentDescription = loadingDescription }
                )
            }
        } else if (areResultsEmpty && !state.isQueryEmpty && !state.isLoading) {
            Box(
                modifier = listModifier.padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = stringResource(R.string.no_search_results, state.query),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            val warningPainter =
                if (!isAudioEmpty || !isVideoEmpty) painterResource(R.drawable.ic_warning)
                else null
            val hardwarePainter =
                if ((!isAudioEmpty || !isVideoEmpty) && resolvedShowHwIcon)
                    painterResource(R.drawable.ic_hardware)
                else null
            val chevronPainter =
                if (!isTwoPane) painterResource(R.drawable.ic_chevron_right) else null
            val cacheWindow = remember {
                LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp)
            }
            val resources = LocalResources.current
            val activity = LocalActivity.current
            val textMeasurer = rememberTextMeasurer(cacheSize = 0)
            val codecRowResources =
                if (!isAudioEmpty || !isVideoEmpty) rememberCodecRowResources(resources, activity)
                else null
            val drmRowResources =
                if (!isDrmEmpty) rememberDrmRowResources(resources, activity) else null
            Column(modifier = listModifier) {
                if (hingeSplit == null) {
                    ExportSelectionActions(selection, exportItems)
                }
                LazyColumn(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .verticalInteractiveScrollbar(listState)
                            .focusRestorer()
                            .testTag("SearchList"),
                    state = listState,
                    contentPadding =
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 0.dp,
                            bottom = 16.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    cacheWindow = cacheWindow,
                ) {
                    if (!isAudioEmpty) {
                        val rowRes = checkNotNull(codecRowResources)
                        item(key = "header_audio", contentType = "header") {
                            SearchHeader(stringResource(R.string.category_audio))
                        }
                        items(
                            count = audioResults.size,
                            key = { index -> "audio_${audioResults[index].id}" },
                            contentType = { "codec" },
                        ) { index ->
                            val item = audioResults[index]
                            CodecItem(
                                modifier =
                                    Modifier.animateItem()
                                        .selectForExport(selection, exportItems, item),
                                codec = item,
                                showHwIcon = resolvedShowHwIcon,
                                isTwoPane = isTwoPane,
                                index = index,
                                count = audioResults.size,
                                isSelectedProvider = {
                                    val selected = selection?.items
                                    if (
                                        !selected.isNullOrEmpty() &&
                                            selection.source === exportItems
                                    ) {
                                        item in selected
                                    } else {
                                        isTwoPane && selectedItemProvider() == item
                                    }
                                },
                                isActiveDetailProvider =
                                    if (isTwoPane) {
                                        { selectedItemProvider() == item }
                                    } else {
                                        null
                                    },
                                searchQuery = state.query,
                                warningPainter = warningPainter,
                                hardwarePainter = hardwarePainter,
                                chevronPainter = chevronPainter,
                                textMeasurer = textMeasurer,
                                resources = resources,
                                activity = activity,
                                rowResources = rowRes,
                                onClick = { onItemClick(item) },
                                onCopyName = { onCopyName(item) },
                                onCopyDetails = { onCopyDetails(item) },
                                onShare = { onShare(item) },
                            )
                        }
                    }

                    if (!isVideoEmpty) {
                        val rowRes = checkNotNull(codecRowResources)
                        item(key = "header_video", contentType = "header") {
                            SearchHeader(stringResource(R.string.category_video))
                        }
                        items(
                            count = videoResults.size,
                            key = { index -> "video_${videoResults[index].id}" },
                            contentType = { "codec" },
                        ) { index ->
                            val item = videoResults[index]
                            CodecItem(
                                modifier =
                                    Modifier.animateItem()
                                        .selectForExport(selection, exportItems, item),
                                codec = item,
                                showHwIcon = resolvedShowHwIcon,
                                isTwoPane = isTwoPane,
                                index = index,
                                count = videoResults.size,
                                isSelectedProvider = {
                                    val selected = selection?.items
                                    if (
                                        !selected.isNullOrEmpty() &&
                                            selection.source === exportItems
                                    ) {
                                        item in selected
                                    } else {
                                        isTwoPane && selectedItemProvider() == item
                                    }
                                },
                                isActiveDetailProvider =
                                    if (isTwoPane) {
                                        { selectedItemProvider() == item }
                                    } else {
                                        null
                                    },
                                searchQuery = state.query,
                                warningPainter = warningPainter,
                                hardwarePainter = hardwarePainter,
                                chevronPainter = chevronPainter,
                                textMeasurer = textMeasurer,
                                resources = resources,
                                activity = activity,
                                rowResources = rowRes,
                                onClick = { onItemClick(item) },
                                onCopyName = { onCopyName(item) },
                                onCopyDetails = { onCopyDetails(item) },
                                onShare = { onShare(item) },
                            )
                        }
                    }

                    if (!isDrmEmpty) {
                        val rowRes = checkNotNull(drmRowResources)
                        item(key = "header_drm", contentType = "header") {
                            SearchHeader(stringResource(R.string.category_drm))
                        }
                        items(
                            count = drmResults.size,
                            key = { index -> "drm_${drmResults[index].id}" },
                            contentType = { "drm" },
                        ) { index ->
                            val item = drmResults[index]
                            DrmItem(
                                modifier =
                                    Modifier.animateItem()
                                        .selectForExport(selection, exportItems, item),
                                drm = item,
                                isTwoPane = isTwoPane,
                                index = index,
                                count = drmResults.size,
                                isSelectedProvider = {
                                    val selected = selection?.items
                                    if (
                                        !selected.isNullOrEmpty() &&
                                            selection.source === exportItems
                                    ) {
                                        item in selected
                                    } else {
                                        isTwoPane && selectedItemProvider() == item
                                    }
                                },
                                isActiveDetailProvider =
                                    if (isTwoPane) {
                                        { selectedItemProvider() == item }
                                    } else {
                                        null
                                    },
                                searchQuery = state.query,
                                chevronPainter = chevronPainter,
                                textMeasurer = textMeasurer,
                                resources = resources,
                                activity = activity,
                                rowResources = rowRes,
                                onClick = { onItemClick(item) },
                                onCopyName = { onCopyName(item) },
                                onCopyDetails = { onCopyDetails(item) },
                                onShare = { onShare(item) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (hingeSplit != null) {
        val filtersScrollState = rememberScrollState()
        Row(modifier = modifier.fillMaxSize().selectAllForExport(selection)) {
            Column(
                modifier =
                    Modifier.width(hingeSplit.startPaneWidth)
                        .fillMaxHeight()
                        .verticalInteractiveScrollbar(filtersScrollState)
                        .verticalScroll(filtersScrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("SearchFiltersPane"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showFilterChips) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ExpressiveFilterChip(
                            selected = filterAudio,
                            label = stringResource(R.string.category_audio),
                            onClick = { filterAudio = !filterAudio },
                        )
                        ExpressiveFilterChip(
                            selected = filterVideo,
                            label = stringResource(R.string.category_video),
                            onClick = { filterVideo = !filterVideo },
                        )
                        ExpressiveFilterChip(
                            selected = filterDrm,
                            label = stringResource(R.string.category_drm),
                            onClick = { filterDrm = !filterDrm },
                        )
                        ExpressiveFilterChip(
                            selected = filterHwOnly,
                            label = stringResource(R.string.filter_hardware_only),
                            onClick = { filterHwOnly = !filterHwOnly },
                        )
                    }
                }
                ExportSelectionActions(selection, exportItems)
            }

            Spacer(modifier = Modifier.width(hingeSplit.hingeGapWidth))

            resultsList(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Box(
            modifier = modifier.fillMaxSize().selectAllForExport(selection),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                if (showFilterChips) {
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveFilterChip(
                            selected = filterAudio,
                            label = stringResource(R.string.category_audio),
                            onClick = { filterAudio = !filterAudio },
                        )
                        ExpressiveFilterChip(
                            selected = filterVideo,
                            label = stringResource(R.string.category_video),
                            onClick = { filterVideo = !filterVideo },
                        )
                        ExpressiveFilterChip(
                            selected = filterDrm,
                            label = stringResource(R.string.category_drm),
                            onClick = { filterDrm = !filterDrm },
                        )
                        ExpressiveFilterChip(
                            selected = filterHwOnly,
                            label = stringResource(R.string.filter_hardware_only),
                            onClick = { filterHwOnly = !filterHwOnly },
                        )
                    }
                }

                resultsList(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SearchHeader(text: String) {
    Text(
        text = text,
        modifier =
            Modifier.fillMaxWidth()
                .semantics { heading() }
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@FormFactorPreviews
@Composable
private fun SearchScreenPreview() {
    CodecInfoTheme {
        Surface {
            SearchScreen(
                state =
                    SearchResultState(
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
                        isQueryEmpty = false,
                        query = "aac",
                    ),
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun EmptySearchScreenPreview() {
    CodecInfoTheme {
        Surface {
            SearchScreen(
                state = SearchResultState(),
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {},
            )
        }
    }
}
