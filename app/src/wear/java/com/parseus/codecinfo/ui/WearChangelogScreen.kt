package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.google.android.horologist.compose.layout.rememberResponsiveColumnState
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ChangelogEntry
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearChangelogScreen(
    changelogEntries: ObjectList<ChangelogEntry>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columnState = rememberResponsiveColumnState(
        contentPadding = { PaddingValues(horizontal = 8.dp, vertical = 32.dp) }
    )

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(scrollState = columnState.state) {
                ScalingLazyColumn(
                    columnState = columnState,
                    modifier = modifier.fillMaxSize()
                ) {
                    for (i in 0 until changelogEntries.size) {
                        val entry = changelogEntries[i]
                        item(key = entry.version) {
                            ListHeader {
                                Text(
                                    text = stringResource(R.string.app_version, entry.version),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.semantics { heading() }
                                )
                            }
                        }

                        items(
                            count = entry.changes.size,
                            key = { index -> "${entry.version}_$index" }
                        ) { index ->
                            ChangelogChangeItem(change = entry.changes[index])
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogChangeItem(change: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
    ) {
        Text(
            text = "• ",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = change,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearChangelogScreenPreview() {
    val sampleEntries = mutableObjectListOf(
        ChangelogEntry(
            version = "3.0.0",
            changes = mutableObjectListOf(
                "Complete UI rewrite with Jetpack Compose",
                "Added support for new codec properties",
                "Improved Wear OS navigation experience"
            )
        ),
        ChangelogEntry(
            version = "2.9.0",
            changes = mutableObjectListOf(
                "Added listing AV1 profile levels",
                "Bug fixes and performance improvements"
            )
        )
    )

    CodecInfoTheme {
        WearChangelogScreen(
            changelogEntries = sampleEntries,
            onDismiss = {}
        )
    }
}

@WearPreviewDevices
@Composable
private fun ChangelogChangeItemPreview() {
    CodecInfoTheme {
        ChangelogChangeItem(change = "This is a sample change description for preview purposes.")
    }
}
