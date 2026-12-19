package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun DeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    modifier: Modifier = Modifier,
    isWideScreen: Boolean = false,
    onCloseClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 6.dp
    ) {
        Column {
            LazyColumn(
                modifier = modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(
                    count = deviceIssuesList.size,
                    key = { index -> deviceIssuesList[index].id },
                    contentType = { "device_issue" }
                ) { index ->
                    DeviceIssueItem(knownProblem = deviceIssuesList[index])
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
private fun DeviceIssueItem(
    knownProblem: KnownProblem,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.known_issue_desc_header),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        val annotatedDescription = remember(knownProblem.description) {
            AnnotatedString.fromHtml(knownProblem.description)
        }
        Text(
            text = annotatedDescription,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = stringResource(R.string.known_issue_sources_header),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )

        val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
        val bulletedUrls = rememberBulletedUrls(knownProblem.urls, linkStyles)
        Text(
            text = bulletedUrls,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Preview(showBackground = true, device = "spec:width=1280dp,height=800dp,dpi=240", name = "Tablet")
@Composable
private fun DeviceIssuesScreenPreview() {
    CodecInfoTheme {
        Surface {
            DeviceIssuesScreen(
                deviceIssuesList = objectListOf(
                    KnownProblem(
                        id = 1,
                        description = "This is a <b>known issue</b> with this codec on certain devices.",
                        urls = objectListOf("https://issue-tracker.com/1", "https://github.com/project/issues/2")
                    ),
                    KnownProblem(
                        id = 2,
                        description = "Another issue involving <i>color space</i> conversion.",
                        urls = objectListOf("https://issue-tracker.com/3")
                    )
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
                knownProblem = KnownProblem(
                    id = 1,
                    description = "This is a <u>sample</u> description with <b>HTML</b> support and a <a href=\"https://google.com\">link</a>.",
                    urls = objectListOf("https://example.com/1", "https://example.com/2")
                )
            )
        }
    }
}
