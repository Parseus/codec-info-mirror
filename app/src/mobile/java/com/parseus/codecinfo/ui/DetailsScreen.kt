package com.parseus.codecinfo.ui

import android.content.ClipData
import android.content.res.Configuration
import android.view.View
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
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
    hasKnownProblems: Boolean = false,
    isTwoPane: Boolean = false,
    isDrm: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onCopyName: (() -> Unit)? = null,
    onCopyDetails: (() -> Unit)? = null,
    onCopyPropertyValue: ((DetailsProperty) -> Unit)? = null,
    onCopyPropertyFull: ((DetailsProperty) -> Unit)? = null,
    onLinkClicked: ((String) -> Unit)? = null,
) {
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val isExpandedWidth = screenWidth >= 840.dp

    val listState = rememberLazyListState()
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior =
        if (isTwoPane) {
            TopAppBarDefaults.pinnedScrollBehavior()
        } else {
            exitUntilCollapsedIfScrollableBehavior(if (isExpandedWidth) gridState else listState)
        }
    var isKnownProblemsExpanded by remember { mutableStateOf(true) }
    val onExpandableHeaderClick = remember {
        { isKnownProblemsExpanded = !isKnownProblemsExpanded }
    }
    val animateProperties = knownProblems.isNotEmpty()

    var prevExpanded by rememberSaveable { mutableStateOf(isExpandedWidth) }
    LaunchedEffect(isExpandedWidth) {
        if (prevExpanded != isExpandedWidth) {
            if (isExpandedWidth) {
                gridState.scrollToItem(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                )
            } else {
                listState.scrollToItem(
                    gridState.firstVisibleItemIndex,
                    gridState.firstVisibleItemScrollOffset,
                )
            }
            prevExpanded = isExpandedWidth
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        if (isTwoPane) {
            val isScrolled by
                remember(scrollBehavior) {
                    derivedStateOf { scrollBehavior.state.overlappedFraction > 0.01f }
                }
            val dividerAlpha by
                animateFloatAsState(
                    targetValue = if (isScrolled) 1f else 0f,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "twoPaneDividerAlpha",
                )
            CenterAlignedTopAppBar(
                title = {
                    AutoResizeText(
                        text = itemName,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                },
                actions = {
                    onShareClick?.let {
                        DetailsActionsSplitButton(
                            isDrm = isDrm,
                            onShareClick = it,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                        )
                    }
                },
                windowInsets = WindowInsets(0),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                scrollBehavior = scrollBehavior,
            )
            HorizontalDivider(
                modifier = Modifier.graphicsLayer { alpha = dividerAlpha },
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        } else {
            MediumFlexibleTopAppBar(
                title = {
                    AutoResizeText(
                        text = itemName,
                        modifier = Modifier.fillMaxWidth(),
                        style = LocalTextStyle.current,
                    )
                },
                navigationIcon = {
                    onBackClick?.let {
                        TooltipIconButton(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.action_back),
                            onClick = it,
                        )
                    }
                },
                actions = {
                    onShareClick?.let {
                        DetailsActionsSplitButton(
                            isDrm = isDrm,
                            onShareClick = it,
                            onCopyName = onCopyName,
                            onCopyDetails = onCopyDetails,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        }

        if (isLoading) {
            DetailsScreenSkeleton(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                propertyList = propertyList,
                knownProblemsList = knownProblems,
                hasKnownProblems = hasKnownProblems,
            )
        } else if (isExpandedWidth) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(minSize = 320.dp),
                state = gridState,
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .verticalInteractiveScrollbar(gridState)
                        .focusRestorer()
                        .testTag("DetailsList"),
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = 16.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalItemSpacing = 12.dp,
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(contentType = "header", span = StaggeredGridItemSpan.FullLine) {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = onExpandableHeaderClick,
                        )
                    }
                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> "problem_${knownProblems[index].id}" },
                            contentType = { "problem" },
                            span = { StaggeredGridItemSpan.FullLine },
                        ) { index ->
                            KnownProblemItem(
                                modifier = Modifier.animateItem(),
                                problem = knownProblems[index],
                                onLinkClicked = onLinkClicked,
                            )
                        }
                    }
                }
                items(
                    count = propertyList.size,
                    key = { index -> "property_${propertyList[index].id}" },
                    contentType = { "property" },
                ) { index ->
                    val property = propertyList[index]
                    DetailsPropertyItem(
                        modifier = if (animateProperties) Modifier.animateItem() else Modifier,
                        property = property,
                        onCopyValue = onCopyPropertyValue?.let { { it(property) } },
                        onCopyFull = onCopyPropertyFull?.let { { it(property) } },
                    )
                }
            }
        } else {
            val cacheWindow = remember { LazyLayoutCacheWindow(ahead = 400.dp, behind = 200.dp) }
            LazyColumn(
                state = listState,
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .verticalInteractiveScrollbar(listState)
                        .focusRestorer()
                        .testTag("DetailsList"),
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                cacheWindow = cacheWindow,
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(contentType = "header") {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = onExpandableHeaderClick,
                        )
                    }
                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> "problem_${knownProblems[index].id}" },
                            contentType = { "problem" },
                        ) { index ->
                            KnownProblemItem(
                                modifier = Modifier.animateItem(),
                                problem = knownProblems[index],
                                onLinkClicked = onLinkClicked,
                            )
                        }
                    }
                }
                items(
                    count = propertyList.size,
                    key = { index -> "property_${propertyList[index].id}" },
                    contentType = { "property" },
                ) { index ->
                    val property = propertyList[index]
                    DetailsPropertyItem(
                        modifier = if (animateProperties) Modifier.animateItem() else Modifier,
                        property = property,
                        onCopyValue = onCopyPropertyValue?.let { { it(property) } },
                        onCopyFull = onCopyPropertyFull?.let { { it(property) } },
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
    onClick: () -> Unit,
) {
    val rotation by
        animateFloatAsState(
            targetValue = if (isExpanded) 0f else 180f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "rotation",
        )
    val expandedStateDescription =
        stringResource(if (isExpanded) R.string.state_expanded else R.string.state_collapsed)

    Surface(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {
                    heading()
                    role = Role.Button
                    stateDescription = expandedStateDescription
                }
                .pointerHoverIcon(PointerIcon.Hand),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_arrow),
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun DetailsActionsSplitButton(
    isDrm: Boolean,
    onShareClick: () -> Unit,
    onCopyName: (() -> Unit)?,
    onCopyDetails: (() -> Unit)?,
) {
    if (onCopyName == null && onCopyDetails == null) {
        TooltipIconButton(
            painter = painterResource(R.drawable.ic_share),
            contentDescription = stringResource(R.string.action_share),
            onClick = onShareClick,
        )
        return
    }

    var menuExpanded by remember { mutableStateOf(false) }
    val shareLabel = stringResource(R.string.action_share)
    val moreLabel = stringResource(R.string.action_more_item_actions)
    val arrowRotation by
        animateFloatAsState(
            targetValue = if (menuExpanded) 0f else 180f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "splitButtonArrowRotation",
        )
    val stateDesc =
        stringResource(if (menuExpanded) R.string.state_expanded else R.string.state_collapsed)

    Box(modifier = Modifier.padding(end = 8.dp)) {
        SplitButtonLayout(
            leadingButton = {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below
                        ),
                    tooltip = {
                        PlainTooltip { Text(shareLabel) }
                    },
                    state = rememberTooltipState(isPersistent = false),
                ) {
                    SplitButtonDefaults.TonalLeadingButton(
                        onClick = onShareClick,
                        shapes =
                            SplitButtonDefaults.leadingButtonShapesFor(
                                SplitButtonDefaults.SmallContainerHeight
                            ),
                        contentPadding =
                            SplitButtonDefaults.leadingButtonContentPaddingFor(
                                SplitButtonDefaults.SmallContainerHeight
                            ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = shareLabel,
                            modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                        )
                    }
                }
            },
            trailingButton = {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below
                        ),
                    tooltip = {
                        PlainTooltip { Text(moreLabel) }
                    },
                    state = rememberTooltipState(isPersistent = false),
                ) {
                    SplitButtonDefaults.TonalTrailingButton(
                        checked = menuExpanded,
                        onCheckedChange = { menuExpanded = it },
                        shapes =
                            SplitButtonDefaults.trailingButtonShapesFor(
                                SplitButtonDefaults.SmallContainerHeight
                            ),
                        contentPadding =
                            SplitButtonDefaults.trailingButtonContentPaddingFor(
                                SplitButtonDefaults.SmallContainerHeight
                            ),
                        modifier =
                            Modifier.semantics {
                                stateDescription = stateDesc
                                contentDescription = moreLabel
                            },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow),
                            contentDescription = null,
                            modifier =
                                Modifier.size(SplitButtonDefaults.TrailingIconSize).graphicsLayer {
                                    rotationZ = arrowRotation
                                },
                        )
                    }
                }
            },
        )

        DropdownMenuPopup(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
                if (onCopyName != null && onCopyDetails != null) {
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            onCopyName()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isDrm) R.string.context_menu_copy_drm_name
                                    else R.string.context_menu_copy_codec_name
                                )
                            )
                        },
                        shape = MenuDefaults.leadingItemShape,
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                        },
                    )
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            onCopyDetails()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isDrm) R.string.context_menu_copy_drm_details
                                    else R.string.context_menu_copy_codec_details
                                )
                            )
                        },
                        shape = MenuDefaults.trailingItemShape,
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                        },
                    )
                } else if (onCopyName != null) {
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            onCopyName()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isDrm) R.string.context_menu_copy_drm_name
                                    else R.string.context_menu_copy_codec_name
                                )
                            )
                        },
                        shape = MenuDefaults.standaloneItemShape,
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_copy), contentDescription = null)
                        },
                    )
                } else if (onCopyDetails != null) {
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            onCopyDetails()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isDrm) R.string.context_menu_copy_drm_details
                                    else R.string.context_menu_copy_codec_details
                                )
                            )
                        },
                        shape = MenuDefaults.standaloneItemShape,
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_copy_all), contentDescription = null)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun KnownProblemItem(
    modifier: Modifier = Modifier,
    problem: KnownProblem,
    onLinkClicked: ((String) -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val description =
                remember(problem.description) {
                    AnnotatedString.fromHtml(problem.description)
                }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
            )

            if (problem.urls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
                problem.urls.forEach { url ->
                    val bulletedUrl = rememberBulletedUrl(url, linkStyles, onLinkClicked)
                    Text(
                        text = bulletedUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsPropertyItem(
    modifier: Modifier = Modifier,
    property: DetailsProperty,
    onCopyValue: (() -> Unit)? = null,
    onCopyFull: (() -> Unit)? = null,
) {
    var showMenu by remember { mutableStateOf(false) }
    val hasCopyActions = onCopyValue != null && onCopyFull != null
    val fullText = remember(property) { property.toString() }
    val valueStyle = MaterialTheme.typography.bodyMedium
    val formattedValue =
        if (property.isMonospace) {
            null
        } else {
            rememberFormattedDetailsValue(property.value, valueStyle)
        }
    val showActionsLabel = stringResource(R.string.action_show_actions)
    val copyValueLabel = stringResource(R.string.context_menu_copy_property_value)
    val copyFullLabel = stringResource(R.string.context_menu_copy_property_full)

    Box(modifier = modifier) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        if (hasCopyActions) {
                            customActions =
                                listOf(
                                    CustomAccessibilityAction(copyValueLabel) {
                                        onCopyValue()
                                        true
                                    },
                                    CustomAccessibilityAction(copyFullLabel) {
                                        onCopyFull()
                                        true
                                    },
                                )
                        }
                    }
                    .then(
                        if (hasCopyActions) {
                            Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = { showMenu = true },
                                    onLongClickLabel = showActionsLabel,
                                )
                                .onSecondaryClick { showMenu = true }
                        } else {
                            Modifier
                        }
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .padding(vertical = 4.dp)
                    .dragAndDropSource { _ ->
                        DragAndDropTransferData(
                            clipData = ClipData.newPlainText(property.name, fullText),
                            flags = View.DRAG_FLAG_GLOBAL,
                        )
                    }
        ) {
            if (property.name.isNotEmpty()) {
                Text(
                    text = property.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (formattedValue != null) {
                Text(
                    text = formattedValue,
                    style = valueStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Text(
                    text = property.value,
                    style =
                        if (property.isMonospace) valueStyle.withCodecInfoMono() else valueStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        if (showMenu && hasCopyActions) {
            PropertyActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                onCopyValue = {
                    onCopyValue()
                    showMenu = false
                },
                onCopyFull = {
                    onCopyFull()
                    showMenu = false
                },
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
            propertyList =
                objectListOf(
                    DetailsProperty(1, "Alignment", "2x2"),
                    DetailsProperty(2, "Block size", "16x16"),
                    DetailsProperty(3, "Frame rate", "1-960"),
                    DetailsProperty(4, "Max instances", "32"),
                    DetailsProperty(5, "Bitrate range", "1-40000000"),
                ),
            knownProblems =
                objectListOf(
                    KnownProblem(
                        id = 1,
                        codecName = "c2.android.avc.decoder",
                        description =
                            "This codec has <b>known issues</b> and a <a href=\"https://google.com\">link</a>.",
                        urls = objectListOf("https://url.address"),
                    )
                ),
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
                onClick = { isExpanded = !isExpanded },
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
                problem =
                    KnownProblem(
                        id = 1,
                        codecName = "codec",
                        description =
                            "This is a known issue with this codec on certain devices and a <a href=\"https://google.com\">link</a>.",
                        urls = objectListOf("https://url.address"),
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
                property =
                    DetailsProperty(
                        id = 0L,
                        name = "Item name",
                        value = "Item value",
                    )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailsScreenSkeleton(
    modifier: Modifier = Modifier,
    propertyList: ObjectList<DetailsProperty> = emptyObjectList(),
    knownProblemsList: ObjectList<KnownProblem> = emptyObjectList(),
    hasKnownProblems: Boolean = false,
) {
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val isExpandedWidth = screenWidth >= 840.dp

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(if (isExpandedWidth) 2 else 1),
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 0.dp,
                bottom = 16.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalItemSpacing = 12.dp,
        userScrollEnabled = false,
    ) {
        if (knownProblemsList.isNotEmpty() || hasKnownProblems) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Box(
                    modifier =
                        Modifier.padding(vertical = 8.dp)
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
                span = { StaggeredGridItemSpan.FullLine },
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                ) {
                    Box(
                        modifier =
                            Modifier.fillMaxWidth()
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
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Box(
                    modifier =
                        Modifier.fillMaxWidth(0.4f)
                            .height(18.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .shimmerEffect()
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier =
                        Modifier.fillMaxWidth(0.7f)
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
            knownProblemsList =
                objectListOf(
                    KnownProblem(
                        id = 1,
                        codecName = "codec",
                        description = "This is a known issue with this codec.",
                        urls = objectListOf("https://url.address"),
                    )
                )
        )
    }
}
