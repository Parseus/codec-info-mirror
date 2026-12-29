package com.parseus.codecinfo.ui

import androidx.activity.compose.ReportDrawnWhen
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packInts
import androidx.compose.ui.util.unpackInt1
import androidx.compose.ui.util.unpackInt2
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.placeholder
import androidx.wear.compose.material3.placeholderShimmer
import androidx.wear.compose.material3.rememberPlaceholderState
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.TrackScrollState
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun WearItemScreenContent(
    infoType: InfoType,
    codecList: ObjectList<CodecSimpleInfo>?,
    drmList: ObjectList<DrmSimpleInfo>?,
    isAmbientMode: Boolean,
    onItemClick: (SimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
    showHwIcon: Boolean = true,
    isActivePage: Boolean = true,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onVisibleItemsChanged: (List<SimpleInfo>) -> Unit = {},
) {
    val columnState = rememberTransformingLazyColumnState()
    TrackScrollState(columnState, "WearItemList")
    val currentOnScrollStateChanged by rememberUpdatedState(onScrollStateChanged)
    val currentOnVisibleItemsChanged by rememberUpdatedState(onVisibleItemsChanged)
    LaunchedEffect(columnState) {
        try {
            snapshotFlow { columnState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { currentOnScrollStateChanged(it) }
        } finally {
            currentOnScrollStateChanged(false)
        }
    }
    val activeList: ObjectList<out SimpleInfo>? =
        if (infoType == InfoType.DRM) drmList else codecList
    LaunchedEffect(columnState, isActivePage, isAmbientMode, activeList) {
        if (!isActivePage || isAmbientMode || activeList == null || activeList.isEmpty())
            return@LaunchedEffect
        snapshotFlow {
            if (columnState.isScrollInProgress) {
                -1L
            } else {
                val visible = columnState.layoutInfo.visibleItems
                if (visible.isEmpty()) -1L else packInts(visible.first().index, visible.last().index)
            }
        }
            .distinctUntilChanged()
            .collectLatest { packedRange ->
                if (packedRange == -1L) return@collectLatest
                delay(ItemsViewModel.VISIBLE_PREFETCH_DEBOUNCE)
                val startIndex = unpackInt1(packedRange).coerceAtLeast(0)
                val endIndex =
                    (unpackInt2(packedRange) + ItemsViewModel.VISIBLE_PREFETCH_LOOKAHEAD).coerceAtMost(
                        activeList.size - 1
                    )
                if (startIndex <= endIndex) {
                    val visibleItems = ArrayList<SimpleInfo>(endIndex - startIndex + 1)
                    for (i in startIndex..endIndex) {
                        visibleItems.add(activeList[i])
                    }
                    currentOnVisibleItemsChanged(visibleItems)
                }
            }
    }
    val transformationSpec = rememberTransformationSpec()

    val isLoading = if (infoType == InfoType.DRM) drmList == null else codecList == null
    ReportDrawnWhen { !isActivePage || !isLoading }

    ScreenScaffold(
        scrollState = columnState,
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        if (isLoading) {
            if (!isAmbientMode) {
                val placeholderState = rememberPlaceholderState(isVisible = true)
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(count = 4, key = { "placeholder_$it" }, contentType = { "placeholder" }) {
                        TitleCard(
                            title = {
                                Box(
                                    modifier =
                                        Modifier.fillMaxWidth(0.55f)
                                            .height(14.dp)
                                            .placeholder(placeholderState)
                                )
                            },
                            subtitle = {
                                Box(
                                    modifier =
                                        Modifier.fillMaxWidth(0.85f)
                                            .height(12.dp)
                                            .placeholder(placeholderState)
                                )
                            },
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        CardDefaults.minimumVerticalListContentPadding
                                    )
                                    .placeholderShimmer(placeholderState),
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                }
            }
        } else {
            val itemsCount =
                if (infoType == InfoType.DRM) drmList?.size ?: 0 else codecList?.size ?: 0
            if (itemsCount == 0) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (infoType == InfoType.DRM) R.string.no_drms_available
                                else R.string.no_codecs_available
                            ),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                val warningPainter =
                    if (infoType != InfoType.DRM && !isAmbientMode)
                        painterResource(R.drawable.ic_warning)
                    else null
                val hardwarePainter =
                    if (infoType != InfoType.DRM && !isAmbientMode && showHwIcon)
                        painterResource(R.drawable.ic_hardware)
                    else null
                val resources = LocalResources.current
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    modifier = Modifier.fillMaxSize().testTag("WearItemList"),
                ) {
                    if (infoType == InfoType.DRM) {
                        drmList?.let { list ->
                            items(
                                count = list.size,
                                key = { index -> list[index].id },
                                contentType = { "drm" },
                            ) { index ->
                                val item = list[index]
                                DrmItemRow(
                                    drm = item,
                                    onClick = { onItemClick(item) },
                                    transformationSpec = transformationSpec,
                                    isAmbientMode = isAmbientMode,
                                    resources = resources,
                                )
                            }
                        }
                    } else {
                        codecList?.let { list ->
                            items(
                                count = list.size,
                                key = { index -> list[index].id },
                                contentType = { "codec" },
                            ) { index ->
                                val item = list[index]
                                CodecItemRow(
                                    codec = item,
                                    onClick = { onItemClick(item) },
                                    transformationSpec = transformationSpec,
                                    isAmbientMode = isAmbientMode,
                                    showHwIcon = showHwIcon,
                                    warningPainter = warningPainter,
                                    hardwarePainter = hardwarePainter,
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
@WearPreviewFontScales
@Composable
private fun WearItemScreenCodecPreview() {
    CodecInfoTheme {
        WearItemScreenContent(
            infoType = InfoType.Audio,
            codecList =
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
            drmList = null,
            isAmbientMode = false,
            onItemClick = {},
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearItemScreenEmptyPreview() {
    CodecInfoTheme {
        WearItemScreenContent(
            infoType = InfoType.Audio,
            codecList = mutableObjectListOf(),
            drmList = null,
            isAmbientMode = false,
            onItemClick = {},
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearItemScreenDrmPreview() {
    CodecInfoTheme {
        WearItemScreenContent(
            infoType = InfoType.DRM,
            codecList = null,
            drmList =
                mutableObjectListOf(
                    DrmSimpleInfo(
                        id = 0L,
                        drmName = "Widevine",
                        drmUuid = UUID.randomUUID(),
                    )
                ),
            isAmbientMode = false,
            onItemClick = {},
        )
    }
}
