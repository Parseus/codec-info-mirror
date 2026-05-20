package com.parseus.codecinfo.ui

import android.content.ClipData
import android.content.res.Configuration
import android.os.Build
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import android.view.View
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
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
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailsScreen(
    modifier: Modifier = Modifier,
    itemName: String,
    propertyList: ObjectList<DetailsProperty>,
    knownProblems: ObjectList<KnownProblem>,
    isLoading: Boolean = false
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val isExpandedWidth = remember(screenWidth) { screenWidth >= 840.dp }
    val isLargeWidth = remember(screenWidth) { screenWidth >= 1200.dp  }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var isKnownProblemsExpanded by remember { mutableStateOf(true) }

    // To be applied a horizontal margin on Large+ screens to keep content readable
    val screenPadding = remember(screenWidth, isLargeWidth) {
        if (isLargeWidth) (screenWidth - 1000.dp) / 2 else 0.dp
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = itemName,
                        modifier = Modifier.padding(start = screenPadding),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                windowInsets = WindowInsets(),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(if (isExpandedWidth) 2 else 1),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp + screenPadding, end = 16.dp + screenPadding,
                    top = 0.dp, bottom = 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalItemSpacing = 12.dp
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = { isKnownProblemsExpanded = !isKnownProblemsExpanded }
                        )
                    }
                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> knownProblems[index].id },
                            span = { StaggeredGridItemSpan.FullLine }
                        ) { index ->
                            KnownProblemItem(
                                modifier = Modifier.animateItem(),
                                problem = knownProblems[index]
                            )
                        }
                    }
                }
                items(
                    count = propertyList.size,
                    key = { index -> propertyList[index].id }
                ) { index ->
                    DetailsPropertyItem(
                        modifier = Modifier.animateItem(),
                        property = propertyList[index]
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableHeader(
    text: String,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(if (isExpanded) 0f else 180f, label = "rotation")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(R.drawable.ic_arrow),
                contentDescription = null,
                modifier = Modifier.rotate(rotation),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun KnownProblemItem(modifier: Modifier = Modifier, problem: KnownProblem) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val description = remember(problem.description) {
                val spanned = HtmlCompat.fromHtml(problem.description, HtmlCompat.FROM_HTML_MODE_LEGACY)
                spanned.toAnnotatedString()
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )

            if (problem.urls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val linkStyles = TextLinkStyles(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline
                    )
                )
                problem.urls.forEach { url ->
                    val bulletedUrl = remember(url, linkStyles) {
                        buildAnnotatedString {
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("\u2022 ")
                            }
                            withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
                                append(url)
                            }
                        }
                    }
                    Text(
                        text = bulletedUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsPropertyItem(modifier: Modifier = Modifier, property: DetailsProperty) {
    val fullText = remember(property) { property.toString() }

    SelectionContainer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .pointerHoverIcon(PointerIcon.Hand)
                .padding(vertical = 4.dp)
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
                text = property.value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
private fun DetailsScreenPreview() {
    CodecInfoTheme {
        DetailsScreen(
            itemName = "c2.android.avc.decoder",
            propertyList = objectListOf(
                DetailsProperty(1, "Alignment", "2x2"),
                DetailsProperty(2, "Block size", "16x16"),
                DetailsProperty(3, "Frame rate", "1-960"),
                DetailsProperty(4, "Max instances", "32"),
                DetailsProperty(5, "Bitrate range", "1-40000000")
            ),
            knownProblems = objectListOf(
                KnownProblem(
                    id = 1,
                    codecName = "c2.android.avc.decoder",
                    description = "This codec has <b>known issues</b> and a <a href=\"https://google.com\">link</a>.",
                    urls = objectListOf("https://url.address")
                )
            )
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ExpandableHeaderPreview() {
    CodecInfoTheme {
        Surface {
            var isExpanded by remember { mutableStateOf(true) }
            ExpandableHeader(
                text = "Known Issues",
                isExpanded = isExpanded,
                onClick = { isExpanded = !isExpanded }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun KnownProblemItemPreview() {
    CodecInfoTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            KnownProblemItem(
                problem = KnownProblem(
                    id = 1,
                    codecName = "codec",
                    description = "This is a known issue with this codec on certain devices and a <a href=\"https://google.com\">link</a>.",
                    urls = objectListOf("https://url.address")
                )
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DetailsPropertyItemPreview() {
    CodecInfoTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            DetailsPropertyItem(
                property = DetailsProperty(
                    id = 0L,
                    name = "Item name",
                    value = "Item value"
                )
            )
        }
    }
}
