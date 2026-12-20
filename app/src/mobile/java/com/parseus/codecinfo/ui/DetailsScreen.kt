package com.parseus.codecinfo.ui

import android.content.ClipData
import android.content.res.Configuration
import android.view.View
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.withCodecInfoMono
import com.parseus.codecinfo.utils.AutoResizeText
import com.parseus.codecinfo.utils.shimmerEffect

@Composable
fun DetailsScreen(
    modifier: Modifier = Modifier,
    itemName: String,
    propertyList: ObjectList<DetailsProperty>,
    knownProblems: ObjectList<KnownProblem>,
    isLoading: Boolean = false,
    hasKnownProblems: Boolean = false
) {
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val isExpandedWidth = screenWidth >= 840.dp

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var isKnownProblemsExpanded by remember { mutableStateOf(true) }
    val onExpandableHeaderClick = remember { { isKnownProblemsExpanded = !isKnownProblemsExpanded } }
    val animateProperties = knownProblems.isNotEmpty()

    val listState = rememberLazyListState()
    val gridState = rememberLazyStaggeredGridState()
    var prevExpanded by rememberSaveable { mutableStateOf(isExpandedWidth) }
    LaunchedEffect(isExpandedWidth) {
        if (prevExpanded != isExpandedWidth) {
            if (isExpandedWidth) {
                gridState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            } else {
                listState.scrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
            }
            prevExpanded = isExpandedWidth
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        CenterAlignedTopAppBar(
            title = {
                AutoResizeText(
                    text = itemName,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            windowInsets = WindowInsets(0),
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.primary
            )
        )

        if (isLoading) {
            DetailsScreenSkeleton(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                propertyList = propertyList,
                knownProblemsList = knownProblems,
                hasKnownProblems = hasKnownProblems
            )
        } else if (isExpandedWidth) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("DetailsList"),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = 0.dp, bottom = 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalItemSpacing = 12.dp
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(contentType = "header", span = StaggeredGridItemSpan.FullLine) {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = onExpandableHeaderClick
                        )
                    }
                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> "problem_${knownProblems[index].id}" },
                            contentType = { "problem" },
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
                    key = { index -> "property_${propertyList[index].id}" },
                    contentType = { "property" }
                ) { index ->
                    DetailsPropertyItem(
                        modifier = if (animateProperties) Modifier.animateItem() else Modifier,
                        property = propertyList[index]
                    )
                }
            }
        } else {
            val cacheWindow = remember { LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp) }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("DetailsList"),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = 0.dp, bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                cacheWindow = cacheWindow
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(contentType = "header") {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = onExpandableHeaderClick
                        )
                    }
                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> "problem_${knownProblems[index].id}" },
                            contentType = { "problem" }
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
                    key = { index -> "property_${propertyList[index].id}" },
                    contentType = { "property" }
                ) { index ->
                    DetailsPropertyItem(
                        modifier = if (animateProperties) Modifier.animateItem() else Modifier,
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
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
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
                AnnotatedString.fromHtml(problem.description)
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )

            if (problem.urls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
                problem.urls.forEach { url ->
                    val bulletedUrl = rememberBulletedUrl(url, linkStyles)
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
    val valueStyle = MaterialTheme.typography.bodyMedium
    val formattedValue = if (property.isMonospace) {
        null
    } else {
        rememberFormattedDetailsValue(property.value, valueStyle)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(vertical = 4.dp)
            .dragAndDropSource { _ ->
                DragAndDropTransferData(
                    clipData = ClipData.newPlainText(property.name, fullText),
                    flags = View.DRAG_FLAG_GLOBAL
                )
            }
    ) {
        if (property.name.isNotEmpty()) {
            Text(
                text = property.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        if (formattedValue != null) {
            Text(
                text = formattedValue,
                style = valueStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            Text(
                text = property.value,
                style = if (property.isMonospace) valueStyle.withCodecInfoMono() else valueStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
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

@Preview(showBackground = true)
@Composable
fun DetailsScreenSkeleton(
    modifier: Modifier = Modifier,
    propertyList: ObjectList<DetailsProperty> = emptyObjectList(),
    knownProblemsList: ObjectList<KnownProblem> = emptyObjectList(),
    hasKnownProblems: Boolean = false
) {
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val isExpandedWidth = screenWidth >= 840.dp

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(if (isExpandedWidth) 2 else 1),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = 0.dp, bottom = 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalItemSpacing = 12.dp,
        userScrollEnabled = false
    ) {
        if (knownProblemsList.isNotEmpty() || hasKnownProblems) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth(0.5f)
                        .height(24.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .shimmerEffect()
                )
            }

            val knownProblemsCount = if (knownProblemsList.isEmpty()) 1 else knownProblemsList.size

            items(
                count = knownProblemsCount,
                key = { index -> "problem_skeleton_$index" },
                span = { StaggeredGridItemSpan.FullLine }
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .padding(16.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .shimmerEffect()
                    )
                }
            }
        }

        val propertyCount = if (propertyList.isEmpty()) 12 else propertyList.size

        items(propertyCount) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(18.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .shimmerEffect()
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(16.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .shimmerEffect()
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Skeleton with Known Problems")
@Composable
private fun DetailsScreenSkeletonWithProblemsPreview() {
    CodecInfoTheme {
        DetailsScreenSkeleton(
            knownProblemsList = objectListOf(
                KnownProblem(
                    id = 1,
                    codecName = "codec",
                    description = "This is a known issue with this codec.",
                    urls = objectListOf("https://url.address")
                )
            )
        )
    }
}
