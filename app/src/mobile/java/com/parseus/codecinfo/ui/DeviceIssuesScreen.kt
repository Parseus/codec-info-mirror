package com.parseus.codecinfo.ui

import android.content.res.Configuration
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun DeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(
            count = deviceIssuesList.size,
            key = { index -> deviceIssuesList[index].id }
        ) { index ->
            DeviceIssueItem(knownProblem = deviceIssuesList[index])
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
            val spanned = HtmlCompat.fromHtml(knownProblem.description, HtmlCompat.FROM_HTML_MODE_LEGACY)
            spanned.toAnnotatedString()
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

        val linkStyles = TextLinkStyles(
            style = SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline
            )
        )

        val bulletedUrls = remember(knownProblem.urls, linkStyles) {
            val builder = buildAnnotatedString {
                knownProblem.urls.forEach { url ->
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("\u2022 ")
                    }
                    withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
                        append(url)
                    }
                    append("\n")
                }
            }
            if (builder.isNotEmpty()) {
                builder.subSequence(0, builder.length - 1) as AnnotatedString
            } else {
                builder
            }
        }
        Text(
            text = bulletedUrls,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private fun Spanned.toAnnotatedString(): AnnotatedString {
    return buildAnnotatedString {
        append(this@toAnnotatedString.toString())
        getSpans(0, length, Any::class.java).forEach { span ->
            val start = getSpanStart(span)
            val end = getSpanEnd(span)
            when (span) {
                is StyleSpan -> when (span.style) {
                    android.graphics.Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                    android.graphics.Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                    android.graphics.Typeface.BOLD_ITALIC -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), start, end)
                }
                is UnderlineSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                is URLSpan -> addLink(
                    url = LinkAnnotation.Url(
                        url = span.url,
                        styles = TextLinkStyles(style = SpanStyle(color = Color.Blue, textDecoration = TextDecoration.Underline))
                    ),
                    start = start,
                    end = end
                )
            }
        }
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
