package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun ItemScreen(
    modifier: Modifier = Modifier,
    infoType: InfoType,
    codecList: ObjectList<CodecSimpleInfo>? = null,
    drmList: ObjectList<DrmSimpleInfo>? = null,
    onItemClick: (Any) -> Unit,
    onCopyName: (Any) -> Unit,
    onCopyDetails: (Any) -> Unit,
    onShare: (Any) -> Unit,
    isLoading: Boolean = false
) {
    val context = LocalContext.current
    val showHwIcon by remember(context) {
        context.settingsRepository.settingsStateFlow
            .map { it.showHwIcon }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)

    if (isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            LoadingIndicator()
        }
    } else {
        val itemsCount = if (infoType == InfoType.DRM) drmList?.size ?: 0 else codecList?.size ?: 0
        if (itemsCount == 0) {
            Box(
                modifier = modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(if (infoType == InfoType.DRM) R.string.no_drms_available else R.string.no_codecs_available),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 58.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (infoType == InfoType.DRM) {
                    drmList?.let { list ->
                        items(
                            count = list.size,
                            key = { index -> list[index].id },
                            contentType = { "drm" }
                        ) { index ->
                            TvDrmItem(
                                drm = list[index],
                                onClick = onItemClick,
                                onCopyName = onCopyName,
                                onCopyDetails = onCopyDetails,
                                onShare = onShare
                            )
                        }
                    }
                } else {
                    codecList?.let { list ->
                        items(
                            count = list.size,
                            key = { index -> list[index].id },
                            contentType = { "codec" }
                        ) { index ->
                            TvCodecItem(
                                codec = list[index],
                                showHwIcon = showHwIcon,
                                onClick = onItemClick,
                                onCopyName = onCopyName,
                                onCopyDetails = onCopyDetails,
                                onShare = onShare
                            )
                        }
                    }
                }
            }
        }
    }
}