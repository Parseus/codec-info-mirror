package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearDeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    onUrlClick: (String) -> Unit = {},
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = columnState,
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            userScrollEnabled = !isAmbientMode,
            modifier = Modifier.fillMaxSize().testTag("DeviceIssuesList"),
        ) {
            item(key = "header", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.action_warning),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            items(
                count = deviceIssuesList.size,
                key = { index -> "problem_${deviceIssuesList[index].id}" },
                contentType = { "problem" },
            ) { index ->
                KnownProblemItem(
                    problem = deviceIssuesList[index],
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                    onUrlClick = onUrlClick,
                )
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearDeviceIssuesScreenPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(
            deviceIssuesList =
                objectListOf(
                    KnownProblem(
                        id = 1,
                        description = "This device has a <b>known issue</b> with some codecs.",
                        urls = objectListOf("https://google.com"),
                    ),
                    KnownProblem(
                        id = 2,
                        description = "Another issue that might affect performance.",
                        urls = objectListOf(),
                    ),
                )
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDeviceIssuesScreenAmbientPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(
            deviceIssuesList =
                objectListOf(
                    KnownProblem(
                        id = 1,
                        description = "This device has a <b>known issue</b> with some codecs.",
                        urls = objectListOf("https://google.com"),
                    )
                ),
            isAmbientMode = true,
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDeviceIssuesScreenEmptyPreview() {
    CodecInfoTheme {
        WearDeviceIssuesScreen(deviceIssuesList = objectListOf())
    }
}
