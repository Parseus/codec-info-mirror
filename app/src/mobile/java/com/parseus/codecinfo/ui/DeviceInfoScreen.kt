package com.parseus.codecinfo.ui

import android.content.ClipData
import android.os.Build
import android.view.View
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun DeviceInfoScreen(
    properties: ObjectList<DetailsProperty>,
    onShareClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val searchBarMaxWidth = dimensionResource(R.dimen.search_bar_max_width)
    val configuration = LocalConfiguration.current
    val isWideScreen = remember(configuration, searchBarMaxWidth) {
        configuration.screenWidthDp.dp > searchBarMaxWidth
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = searchBarMaxWidth)
            .heightIn(max = configuration.screenHeightDp.dp * 0.9f),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.device_info),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onShareClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = stringResource(R.string.action_share)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                items(
                    count = properties.size,
                    key = { index -> properties[index].id }
                ) { index ->
                    DeviceInfoItem(properties[index])
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = onCloseClick,
                    modifier = Modifier.fillMaxWidth(if (isWideScreen) 0.5f else 1f)
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
private fun DeviceInfoItem(property: DetailsProperty, modifier: Modifier = Modifier) {
    val fullText = remember(property) { property.toString() }
    val valueText = property.value

    SelectionContainer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .pointerHoverIcon(PointerIcon.Hand)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .dragAndDropSource { _ ->
                    DragAndDropTransferData(
                        clipData = ClipData.newPlainText(property.name, fullText),
                        flags = if (Build.VERSION.SDK_INT >= 24) View.DRAG_FLAG_GLOBAL else 0
                    )
                }
        ) {
            if (property.name.isNotEmpty()) {
                Text(
                    text = property.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceInfoScreenPreview() {
    CodecInfoTheme {
        Surface {
            DeviceInfoScreen(
                properties = objectListOf(
                    DetailsProperty(1, "Model", "Pixel 8a"),
                    DetailsProperty(2, "Manufacturer", "Google"),
                    DetailsProperty(3, "OS Version", "14")
                ),
                onShareClick = {},
                onCloseClick = {}
            )
        }
    }
}