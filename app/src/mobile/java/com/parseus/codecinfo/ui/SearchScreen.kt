package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SettingsRepository
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.SearchResultState
import java.util.UUID

@Composable
fun SearchScreen(
    state: SearchResultState,
    textMeasurer: TextMeasurer,
    onItemClick: (SimpleInfo) -> Unit,
    onCopyName: (SimpleInfo) -> Unit,
    onCopyDetails: (SimpleInfo) -> Unit,
    onShare: (SimpleInfo) -> Unit,
    showHwIcon: Boolean = true
) {
    val context = LocalContext.current
    val settings by if (LocalInspectionMode.current) {
        remember { mutableStateOf(SettingsRepository.createDefaultSettings(showHwIcon)) }
    } else {
        context.settingsRepository.settingsStateFlow.collectAsStateWithLifecycle()
    }
    val windowSize = currentWindowAdaptiveInfoV2()
    val isTwoPane = windowSize.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    val listState = rememberLazyListState()
    LaunchedEffect(state.query) {
        if (!state.isQueryEmpty) {
            listState.scrollToItem(0)
        }
    }

    val isAudioEmpty = state.audioResults.isEmpty()
    val isVideoEmpty = state.videoResults.isEmpty()
    val isDrmEmpty = state.drmResults.isEmpty()
    val areResultsEmpty = isAudioEmpty && isVideoEmpty && isDrmEmpty

    if (areResultsEmpty && !state.isQueryEmpty) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                text = stringResource(R.string.no_search_results, state.query),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("SearchList"),
            contentPadding = PaddingValues(
                top = 0.dp,
                bottom = 16.dp
            )
        ) {
            if (!isAudioEmpty) {
                item(key = "header_audio") {
                    SearchHeader(stringResource(R.string.category_audio))
                }
                items(
                    count = state.audioResults.size,
                    key = { index -> "audio_${state.audioResults[index].id}" }
                ) { index ->
                    val item = state.audioResults[index]
                    val onItemClickStable = remember(item) { { onItemClick(item) } }
                    val onCopyNameStable = remember(item) { { onCopyName(item) } }
                    val onCopyDetailsStable = remember(item) { { onCopyDetails(item) } }
                    val onShareStable = remember(item) { { onShare(item) } }
                    CodecItem(
                        modifier = Modifier.animateItem(),
                        codec = item,
                        showHwIcon = settings.showHwIcon,
                        isTwoPane = isTwoPane,
                        searchQuery = state.query,
                        textMeasurer = textMeasurer,
                        onClick = onItemClickStable,
                        onCopyName = onCopyNameStable,
                        onCopyDetails = onCopyDetailsStable,
                        onShare = onShareStable
                    )
                }
            }

            if (!isVideoEmpty) {
                item(key = "header_video") {
                    SearchHeader(stringResource(R.string.category_video))
                }
                items(
                    count = state.videoResults.size,
                    key = { index -> "video_${state.videoResults[index].id}" }
                ) { index ->
                    val item = state.videoResults[index]
                    val onItemClickStable = remember(item) { { onItemClick(item) } }
                    val onCopyNameStable = remember(item) { { onCopyName(item) } }
                    val onCopyDetailsStable = remember(item) { { onCopyDetails(item) } }
                    val onShareStable = remember(item) { { onShare(item) } }
                    CodecItem(
                        modifier = Modifier.animateItem(),
                        codec = item,
                        showHwIcon = settings.showHwIcon,
                        isTwoPane = isTwoPane,
                        searchQuery = state.query,
                        textMeasurer = textMeasurer,
                        onClick = onItemClickStable,
                        onCopyName = onCopyNameStable,
                        onCopyDetails = onCopyDetailsStable,
                        onShare = onShareStable
                    )
                }
            }

            if (!isDrmEmpty) {
                item(key = "header_drm") {
                    SearchHeader(stringResource(R.string.category_drm))
                }
                items(
                    count = state.drmResults.size,
                    key = { index -> "drm_${state.drmResults[index].id}" }
                ) { index ->
                    val item = state.drmResults[index]
                    val onItemClickStable = remember(item) { { onItemClick(item) } }
                    val onCopyNameStable = remember(item) { { onCopyName(item) } }
                    val onCopyDetailsStable = remember(item) { { onCopyDetails(item) } }
                    val onShareStable = remember(item) { { onShare(item) } }
                    DrmItem(
                        modifier = Modifier.animateItem(),
                        drm = item,
                        isTwoPane = isTwoPane,
                        searchQuery = state.query,
                        textMeasurer = textMeasurer,
                        onClick = onItemClickStable,
                        onCopyName = onCopyNameStable,
                        onCopyDetails = onCopyDetailsStable,
                        onShare = onShareStable
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchHeader(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() },
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun SearchScreenPreview() {
    CodecInfoTheme {
        Surface {
            SearchScreen(
                state = SearchResultState(
                    audioResults = objectListOf(
                        CodecSimpleInfo(
                            id = 0L,
                            codecId = "audio/mp4a-latm",
                            codecName = "OMX.google.aac.decoder",
                            isAudio = true,
                            isEncoder = false,
                            isHardwareAccelereated = false
                        )
                    ),
                    videoResults = objectListOf(
                        CodecSimpleInfo(
                            id = 1L,
                            codecId = "video/avc",
                            codecName = "c2.android.avc.decoder",
                            isAudio = false,
                            isEncoder = false,
                            isHardwareAccelereated = true
                        )
                    ),
                    drmResults = objectListOf(
                        DrmSimpleInfo(
                            id = 2L,
                            drmName = "Widevine",
                            drmUuid = UUID.randomUUID()
                        )
                    ),
                    isQueryEmpty = false,
                    query = "aac"
                ),
                textMeasurer = rememberTextMeasurer(),
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {}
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
                textMeasurer = rememberTextMeasurer(),
                onItemClick = {},
                onCopyName = {},
                onCopyDetails = {},
                onShare = {}
            )
        }
    }
}