package com.parseus.codecinfo.ui

import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID

@Composable
fun WearSearchScreen(
    viewModel: SearchViewModel,
    onSearchClick: () -> Unit,
    onItemClick: (Any) -> Unit,
    isAmbientMode: Boolean,
    modifier: Modifier = Modifier
) {
    val searchResultState by viewModel.searchResultState.collectAsStateWithLifecycle()

    WearSearchScreenContent(
        searchResultState = searchResultState,
        onSearchClick = onSearchClick,
        onItemClick = onItemClick,
        isAmbientMode = isAmbientMode,
        modifier = modifier
    )
}

@Composable
fun WearSearchScreenContent(
    searchResultState: SearchResultState,
    onSearchClick: () -> Unit,
    onItemClick: (Any) -> Unit,
    isAmbientMode: Boolean,
    modifier: Modifier = Modifier
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val contentPadding = ScreenScaffoldDefaults.contentPadding

    ScreenScaffold(
        scrollState = columnState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            modifier = Modifier.fillMaxSize()
        ) {
            if (!isAmbientMode) {
                item {
                    Button(
                        label = { Text(stringResource(R.string.search_hint)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null
                            )
                        },
                        onClick = onSearchClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec),
                        transformation = SurfaceTransformation(transformationSpec)
                    )
                }
            }

            if (searchResultState.isQueryEmpty) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .padding(top = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                searchResultState.audioResults.let { list ->
                    items(
                        count = list.size,
                        key = { index -> "audio_${list[index].id}" },
                        contentType = { "codec" }
                    ) { index ->
                        CodecItemRow(
                            codec = list[index],
                            onClick = { onItemClick(list[index]) },
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }
                }
                searchResultState.videoResults.let { list ->
                    items(
                        count = list.size,
                        key = { index -> "video_${list[index].id}" },
                        contentType = { "codec" }
                    ) { index ->
                        CodecItemRow(
                            codec = list[index],
                            onClick = { onItemClick(list[index]) },
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }
                }
                searchResultState.drmResults.let { list ->
                    items(
                        count = list.size,
                        key = { index -> "drm_${list[index].id}" },
                        contentType = { "drm" }
                    ) { index ->
                        DrmItemRow(
                            drm = list[index],
                            onClick = { onItemClick(list[index]) },
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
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
            onSearchClick = {},
            onItemClick = {},
            isAmbientMode = false
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenAmbientPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState = SearchResultState(isQueryEmpty = true),
            onSearchClick = {},
            onItemClick = {},
            isAmbientMode = true
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearSearchScreenResultsPreview() {
    CodecInfoTheme {
        WearSearchScreenContent(
            searchResultState = SearchResultState(
                isQueryEmpty = false,
                audioResults = mutableObjectListOf(
                    CodecSimpleInfo(
                        id = 0L,
                        codecId = "audio/mp4a-latm",
                        codecName = "OMX.google.aac.decoder",
                        isAudio = true,
                        isEncoder = false,
                        isHardwareAccelereated = false
                    )
                ),
                drmResults = mutableObjectListOf(
                    DrmSimpleInfo(
                        id = 0L,
                        drmName = "Widevine",
                        drmUuid = UUID.randomUUID()
                    )
                )
            ),
            onSearchClick = {},
            onItemClick = {},
            isAmbientMode = false
        )
    }
}
