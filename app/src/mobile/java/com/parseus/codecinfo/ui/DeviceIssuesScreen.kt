package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun DeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    modifier: Modifier = Modifier,
    isSidePane: Boolean = false,
    onCloseClick: () -> Unit = {},
    onLinkClicked: ((String) -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val appName = stringResource(R.string.app_name)

    Surface(
        modifier =
            if (isSidePane) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.fillMaxWidth().wrapContentHeight()
                }
                .filterOwnProcessTextContextMenu(appName),
        color =
            if (isSidePane) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                AlertDialogDefaults.containerColor
            },
        shape = if (isSidePane) RectangleShape else AlertDialogDefaults.shape,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(
                            start = 24.dp,
                            end = if (isSidePane) 12.dp else 24.dp,
                            top = 16.dp,
                            bottom = if (isSidePane) 12.dp else 16.dp,
                        ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.known_issue_warning),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (isSidePane) {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onCloseClick,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ZoomableContent { zoomModifier ->
                LazyColumn(
                    state = listState,
                    modifier =
                        modifier.then(zoomModifier)
                            .fillMaxWidth()
                            .weight(1f, fill = isSidePane)
                            .verticalInteractiveScrollbar(listState)
                            .focusRestorer(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    items(
                        count = deviceIssuesList.size,
                        key = { index -> deviceIssuesList[index].id },
                        contentType = { "device_issue" },
                    ) { index ->
                        DeviceIssueItem(
                            knownProblem = deviceIssuesList[index],
                            onLinkClicked = onLinkClicked,
                        )
                    }
                }
            }

            if (!isSidePane) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Box(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    TextButton(
                        onClick = onCloseClick,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceIssueItem(
    knownProblem: KnownProblem,
    modifier: Modifier = Modifier,
    onLinkClicked: ((String) -> Unit)? = null,
) {
    SelectionContainer(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.known_issue_desc_header),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )

            val annotatedDescription =
                remember(knownProblem.description) {
                    AnnotatedString.fromHtml(knownProblem.description)
                }
            Text(
                text = annotatedDescription,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )

            Text(
                text = stringResource(R.string.known_issue_sources_header),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.padding(top = 8.dp),
            )

            val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                knownProblem.urls.forEach { url ->
                    val bulletedUrl = rememberBulletedUrl(url, linkStyles, onLinkClicked)
                    Text(
                        text = bulletedUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@PreviewScreenSizes
@Composable
private fun DeviceIssuesScreenPreview() {
    CodecInfoTheme {
        Surface {
            DeviceIssuesScreen(
                deviceIssuesList =
                    objectListOf(
                        KnownProblem(
                            id = 1,
                            description =
                                "This is a <b>known issue</b> with this codec on certain devices.",
                            urls =
                                objectListOf(
                                    "https://issue-tracker.com/1",
                                    "https://github.com/project/issues/2",
                                ),
                        ),
                        KnownProblem(
                            id = 2,
                            description = "Another issue involving <i>color space</i> conversion.",
                            urls = objectListOf("https://issue-tracker.com/3"),
                        ),
                    )
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DeviceIssueItemPreview() {
    CodecInfoTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            DeviceIssueItem(
                knownProblem =
                    KnownProblem(
                        id = 1,
                        description =
                            "This is a <u>sample</u> description with <b>HTML</b> support and a <a href=\"https://google.com\">link</a>.",
                        urls = objectListOf("https://example.com/1", "https://example.com/2"),
                    )
            )
        }
    }
}
