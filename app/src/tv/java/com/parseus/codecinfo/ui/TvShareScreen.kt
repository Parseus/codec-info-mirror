package com.parseus.codecinfo.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getAllInfoString
import com.parseus.codecinfo.utils.getCodecAndDrmItemListString
import com.parseus.codecinfo.utils.overscanSafePadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TvShareScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()

    TvShareScreenContent(
        onShareItemList = {
            coroutineScope.launch {
                val textToShare = withContext(Dispatchers.IO) { getCodecAndDrmItemListString(context) }
                launchShareIntent(context, textToShare, resources.getString(R.string.codec_drm_list))
                onDismiss()
            }
        },
        onShareAllInfo = {
            coroutineScope.launch {
                val textToShare = withContext(Dispatchers.IO) { getAllInfoString(context) }
                launchShareIntent(context, textToShare, resources.getString(R.string.codec_drm_all_info))
                onDismiss()
            }
        },
        onCancel = onDismiss
    )
}

@Composable
fun TvShareScreenContent(
    modifier: Modifier = Modifier,
    onShareItemList: () -> Unit,
    onShareAllInfo: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .overscanSafePadding()
    ) {
        Row(modifier = Modifier.padding(bottom = 24.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_share),
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .padding(end = 16.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.action_share),
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ShareList"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ListItem(
                    selected = false,
                    onClick = onShareItemList,
                    headlineContent = { Text(stringResource(R.string.codec_drm_list)) }
                )
            }
            item {
                ListItem(
                    selected = false,
                    onClick = onShareAllInfo,
                    headlineContent = { Text(stringResource(R.string.codec_drm_all_info)) }
                )
            }
            item {
                ListItem(
                    selected = false,
                    onClick = onCancel,
                    headlineContent = { Text(stringResource(android.R.string.cancel)) }
                )
            }
        }
    }
}

private fun launchShareIntent(context: Context, textToShare: String, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, textToShare)
        putExtra(Intent.EXTRA_TITLE, title)
    }
    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.action_share)))
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvShareScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvShareScreenContent(
                onShareItemList = {},
                onShareAllInfo = {},
                onCancel = {}
            )
        }
    }
}