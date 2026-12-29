package com.parseus.codecinfo.ui

import android.net.Uri
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.objectListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.withCodecInfoMono
import com.parseus.codecinfo.utils.fastMap
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.utils.shimmerEffect

@Composable
fun DetailsScreen(
    itemName: String,
    propertyList: ObjectList<DetailsProperty>,
    knownProblems: ObjectList<KnownProblem>,
    onCopyValue: (DetailsProperty) -> Unit,
    onCopyFull: (DetailsProperty) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    hasKnownProblems: Boolean = false,
    onOpenUrl: (Uri) -> Unit = {},
) {
    var isKnownProblemsExpanded by rememberSaveable { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        if (isLoading) {
            DetailsScreenSkeleton(
                propertyList = propertyList,
                knownProblemsList = knownProblems,
                hasKnownProblems = hasKnownProblems,
            )
        } else {
            DetailsHeader(itemName = itemName, onShare = onShare)

            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().focusRestorer().testTag("DetailsList"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalItemSpacing = 8.dp,
            ) {
                if (knownProblems.isNotEmpty()) {
                    item(contentType = "header", span = StaggeredGridItemSpan.FullLine) {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            onClick = { isKnownProblemsExpanded = !isKnownProblemsExpanded },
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
                                problem = knownProblems[index],
                                onOpenUrl = onOpenUrl,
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
                        property = property,
                        onCopyValue = { onCopyValue(property) },
                        onCopyFull = { onCopyFull(property) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsHeader(itemName: String, onShare: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = itemName,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onShare) {
            Icon(
                painter = painterResource(R.drawable.ic_share),
                contentDescription = stringResource(R.string.action_share),
            )
        }
    }
}

@Composable
private fun ExpandableHeader(text: String, isExpanded: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (isExpanded) 0f else 180f, label = "rotation")
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val textColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface
        else MaterialTheme.colorScheme.error

    val expandedStateDescription =
        stringResource(if (isExpanded) R.string.state_expanded else R.string.state_collapsed)

    ListItem(
        selected = false,
        onClick = onClick,
        scale = ListItemScale.None,
        modifier =
            Modifier.semantics {
                heading()
                stateDescription = expandedStateDescription
            },
        interactionSource = interactionSource,
        headlineContent = {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_arrow),
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
                tint = textColor,
            )
        },
    )
}

@Composable
private fun KnownProblemItem(
    problem: KnownProblem,
    onOpenUrl: (Uri) -> Unit = {},
) {
    val description =
        remember(problem.description) {
            AnnotatedString.fromHtml(problem.description)
        }

    if (problem.urls.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors =
                SurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            shape = MaterialTheme.shapes.medium,
        ) {
            KnownProblemCardContent(
                description = description,
                urls = problem.urls,
                onOpenUrl = onOpenUrl,
            )
        }
    } else {
        var showMenu by rememberSaveable { mutableStateOf(false) }
        val focusBorder =
            Border(
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                shape = MaterialTheme.shapes.medium,
            )

        Surface(
            modifier =
                Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics { role = Role.Button },
            scale = ClickableSurfaceScale.None,
            shape = ClickableSurfaceDefaults.shape(MaterialTheme.shapes.medium),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    pressedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            border =
                ClickableSurfaceDefaults.border(
                    focusedBorder = focusBorder,
                    pressedBorder = focusBorder,
                ),
            glow =
                ClickableSurfaceDefaults.glow(
                    focusedGlow =
                        Glow(
                            elevationColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            elevation = 8.dp,
                        )
                ),
            onClick = {
                if (problem.urls.size == 1) {
                    onOpenUrl(problem.urls[0].toUri())
                } else {
                    showMenu = true
                }
            },
        ) {
            KnownProblemCardContent(
                description = description,
                urls = problem.urls,
                onOpenUrl = onOpenUrl,
            )
        }

        if (showMenu && problem.urls.size > 1) {
            val actions =
                remember(problem.urls, onOpenUrl) {
                    problem.urls
                        .fastMap { url ->
                            MenuAction(labelString = url, icon = R.drawable.ic_external_link) {
                                onOpenUrl(url.toUri())
                            }
                        }
                        .asList()
                }
            ItemActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                actions = actions,
            )
        }
    }
}

@Composable
private fun KnownProblemCardContent(
    description: AnnotatedString,
    urls: ObjectList<String>,
    onOpenUrl: (Uri) -> Unit,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (urls.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
            val onLinkClick = remember(onOpenUrl) { { url: String -> onOpenUrl(url.toUri()) } }
            urls.forEach { url ->
                val bulletedUrl = rememberBulletedUrl(url, linkStyles, onLinkClick)
                Text(
                    text = bulletedUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailsPropertyItem(
    property: DetailsProperty,
    onCopyValue: () -> Unit,
    onCopyFull: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val headlineColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface
        else MaterialTheme.colorScheme.secondary
    val supportingColor =
        if (isFocused) MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.onSurfaceVariant
    val valueStyle = MaterialTheme.typography.bodyMedium
    val formattedValue =
        if (property.isMonospace) {
            null
        } else {
            rememberFormattedDetailsValue(property.value, valueStyle)
        }

    val resources = LocalResources.current
    val contentDesc =
        remember(property, resources) {
            if (property.name.isNotEmpty()) {
                resources.getString(
                    R.string.details_row_content_description,
                    property.name,
                    property.value,
                )
            } else {
                property.value
            }
        }

    Box(
        modifier =
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                role = Role.Button
            }
    ) {
        ListItem(
            selected = false,
            onClick = { showMenu = true },
            onLongClick = { showMenu = true },
            scale = ListItemScale.None,
            interactionSource = interactionSource,
            headlineContent = {
                if (property.name.isNotEmpty()) {
                    Text(
                        text = property.name,
                        color = headlineColor,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            },
            supportingContent = {
                if (formattedValue != null) {
                    Text(
                        text = formattedValue,
                        color = supportingColor,
                        style = valueStyle,
                    )
                } else {
                    Text(
                        text = property.value,
                        color = supportingColor,
                        style =
                            if (property.isMonospace) valueStyle.withCodecInfoMono()
                            else valueStyle,
                    )
                }
            },
        )

        if (showMenu) {
            val actions =
                remember(onCopyValue, onCopyFull) {
                    listOf(
                        MenuAction(
                            label = R.string.context_menu_copy_property_value,
                            icon = R.drawable.ic_copy,
                            onClick = onCopyValue,
                        ),
                        MenuAction(
                            label = R.string.context_menu_copy_property_full,
                            icon = R.drawable.ic_copy_all,
                            onClick = onCopyFull,
                        ),
                    )
                }
            ItemActionMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                actions = actions,
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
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
            onCopyValue = {},
            onCopyFull = {},
            onShare = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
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

@Preview(device = "id:tv_1080p")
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

@Preview(device = "id:tv_1080p")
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
                    ),
                onCopyValue = {},
                onCopyFull = {},
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun DetailsScreenSkeleton(
    modifier: Modifier = Modifier,
    propertyList: ObjectList<DetailsProperty> = emptyObjectList(),
    knownProblemsList: ObjectList<KnownProblem> = emptyObjectList(),
    hasKnownProblems: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.weight(1f)
                        .height(36.dp)
                        .padding(end = 64.dp)
                        .clip(MaterialTheme.shapes.small)
                        .shimmerEffect()
            )
            Box(
                modifier =
                    Modifier.size(40.dp).clip(MaterialTheme.shapes.extraLarge).shimmerEffect()
            )
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = false,
        ) {
            if (knownProblemsList.isNotEmpty() || hasKnownProblems) {
                item {
                    Box(
                        modifier =
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth(0.5f)
                                .height(24.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                    )
                }

                val knownProblemsCount =
                    if (knownProblemsList.isEmpty()) 1 else knownProblemsList.size

                items(
                    count = knownProblemsCount,
                    key = { index -> "problem_skeleton_$index" },
                ) {
                    Surface(
                        modifier =
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        colors =
                            ClickableSurfaceDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                pressedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        shape = ClickableSurfaceDefaults.shape(MaterialTheme.shapes.medium),
                        onClick = {},
                    ) {
                        Box(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .height(60.dp)
                                    .padding(16.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .shimmerEffect()
                        )
                    }
                }
            }

            val propertyCount = if (propertyList.isEmpty()) 12 else propertyList.size

            items(propertyCount) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier =
                            Modifier.fillMaxWidth(0.25f)
                                .height(18.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier =
                            Modifier.fillMaxWidth(0.5f)
                                .height(22.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerEffect()
                    )
                }
            }
        }
    }
}

@Preview(device = "id:tv_1080p", name = "Skeleton with Known Problems")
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
