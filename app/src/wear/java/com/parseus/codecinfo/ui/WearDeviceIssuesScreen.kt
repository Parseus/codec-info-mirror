package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearDeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    isAmbientMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
            if (!isBackground) {
                val columnState = rememberTransformingLazyColumnState()
                val transformationSpec = rememberTransformationSpec()
                val contentPadding = ScreenScaffoldDefaults.contentPadding

                ScreenScaffold(
                    scrollState = columnState,
                    contentPadding = contentPadding,
                    modifier = Modifier.fillMaxSize()
                ) { paddingValues ->
                    TransformingLazyColumn(
                        state = columnState,
                        contentPadding = paddingValues,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = stringResource(R.string.action_warning),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .semantics { heading() }
                            )
                        }

                        items(
                            count = deviceIssuesList.size,
                            key = { index -> "problem_${deviceIssuesList[index].id}" }
                        ) { index ->
                            KnownProblemItem(
                                problem = deviceIssuesList[index],
                                isAmbientMode = isAmbientMode,
                                transformationSpec = transformationSpec
                            )
                        }
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearDeviceIssuesScreenPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(
            deviceIssuesList = objectListOf(
                KnownProblem(
                    id = 1,
                    description = "This device has a <b>known issue</b> with some codecs.",
                    urls = objectListOf("https://google.com")
                ),
                KnownProblem(
                    id = 2,
                    description = "Another issue that might affect performance.",
                    urls = objectListOf()
                )
            ),
            isAmbientMode = false,
            onDismiss = {}
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDeviceIssuesScreenAmbientPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(
            deviceIssuesList = objectListOf(
                KnownProblem(
                    id = 1,
                    description = "This device has a <b>known issue</b> with some codecs.",
                    urls = objectListOf("https://google.com")
                )
            ),
            isAmbientMode = true,
            onDismiss = {}
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDeviceIssuesScreenEmptyPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(
            deviceIssuesList = objectListOf(),
            isAmbientMode = false,
            onDismiss = {}
        )
    }
}
