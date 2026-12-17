package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ChangelogEntry
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearChangelogScreen(
    changelogEntries: ObjectList<ChangelogEntry>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val contentPadding = ScreenScaffoldDefaults.contentPadding
    val focusRequester = remember { FocusRequester() }

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(
                scrollState = columnState,
                contentPadding = contentPadding,
                scrollIndicator = { ScrollIndicator(columnState) },
                modifier = modifier
                    .fillMaxSize()
                    .hierarchicalFocusGroup(active = true)
            ) { paddingValues ->
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    modifier = Modifier
                        .fillMaxSize()
                        .requestFocusOnHierarchyActive()
                        .focusRequester(focusRequester)
                        .rotaryScrollable(RotaryScrollableDefaults.behavior(columnState), focusRequester)
                        .testTag("ChangelogList")
                ) {
                    for (i in 0 until changelogEntries.size) {
                        val entry = changelogEntries[i]
                        item(key = entry.version) {
                            ListHeader(
                                modifier = Modifier.transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec)
                            ) {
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
                            ChangelogChangeItem(
                                change = entry.changes[index],
                                transformationSpec = transformationSpec
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.ChangelogChangeItem(
    change: String,
    transformationSpec: TransformationSpec
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .semantics(mergeDescendants = true) {}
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
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                ChangelogChangeItem(
                    change = "This is a sample change description for preview purposes.",
                    transformationSpec = rememberTransformationSpec()
                )
            }
        }
    }
}
