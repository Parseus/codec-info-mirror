package com.parseus.codecinfo.ui

import android.content.res.Resources
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.collection.objectListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonDefaults
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureAction
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicator
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicatorState
import androidx.wear.compose.material3.onehandedgesture.oneHandedGesture
import androidx.wear.compose.material3.onehandedgesture.rememberOneHandedGestureConfiguration
import androidx.wear.compose.material3.placeholder
import androidx.wear.compose.material3.placeholderShimmer
import androidx.wear.compose.material3.rememberPlaceholderState
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearCardBorder
import com.parseus.codecinfo.ui.theme.wearCardColors
import kotlinx.coroutines.launch

@Composable
fun WearDetailsScreen(
    itemName: String,
    propertyList: ObjectList<DetailsProperty>,
    knownProblems: ObjectList<KnownProblem>,
    isLoading: Boolean,
    isAmbientMode: Boolean,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    onUrlClick: (String) -> Unit = {},
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val coroutineScope = rememberCoroutineScope()

    ScreenScaffold(
        scrollState = columnState,
        edgeButton = {
            if (!isAmbientMode && !isLoading) {
                val shareLabel = stringResource(R.string.action_share)
                val interactionSource = remember { MutableInteractionSource() }
                val gestureConfig =
                    rememberOneHandedGestureConfiguration(
                        action = OneHandedGestureAction.Primary,
                        gestureId = "wear_details_share",
                    )
                val indicatorState = remember { OneHandedGestureClickIndicatorState() }
                var hasShownHint by remember { mutableStateOf(false) }
                LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hasShownHint = false }

                EdgeButton(
                    onClick = onShareClick,
                    interactionSource = interactionSource,
                    modifier =
                        Modifier.scrollable(
                                columnState,
                                orientation = Orientation.Vertical,
                                reverseDirection = true,
                                overscrollEffect = rememberOverscrollEffect(),
                            )
                            .oneHandedGesture(
                                gestureConfiguration = gestureConfig,
                                interactionSource = interactionSource,
                                onGestureLabel = shareLabel,
                                onGestureAvailable = {
                                    if (!hasShownHint) {
                                        hasShownHint = true
                                        coroutineScope.launch { indicatorState.showIndicator() }
                                    }
                                },
                                onGesture = onShareClick,
                            ),
                ) {
                    OneHandedGestureClickIndicator(
                        gestureConfiguration = gestureConfig,
                        state = indicatorState,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = shareLabel,
                            modifier =
                                Modifier.size(
                                    EdgeButtonDefaults.iconSizeFor(EdgeButtonSize.Medium)
                                ),
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize().testTag("DetailsScreen"),
    ) { paddingValues ->
        if (isLoading) {
            if (!isAmbientMode) {
                val placeholderState = rememberPlaceholderState(isVisible = true)
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "title_placeholder", contentType = "title_placeholder") {
                        ListHeader(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        ListHeaderDefaults.minimumTopListContentPadding
                                    )
                                    .placeholderShimmer(placeholderState),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Box(
                                modifier =
                                    Modifier.fillMaxWidth(0.6f)
                                        .height(18.dp)
                                        .placeholder(placeholderState)
                            )
                        }
                    }
                    items(count = 4, key = { "placeholder_$it" }, contentType = { "placeholder" }) {
                        TitleCard(
                            title = {
                                Box(
                                    modifier =
                                        Modifier.fillMaxWidth(0.55f)
                                            .height(14.dp)
                                            .placeholder(placeholderState)
                                )
                            },
                            subtitle = {
                                Box(
                                    modifier =
                                        Modifier.fillMaxWidth(0.85f)
                                            .height(12.dp)
                                            .placeholder(placeholderState)
                                )
                            },
                            modifier =
                                Modifier.fillMaxWidth()
                                    .transformedHeight(this, transformationSpec)
                                    .minimumVerticalContentPadding(
                                        CardDefaults.minimumVerticalListContentPadding
                                    )
                                    .placeholderShimmer(placeholderState),
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                }
            }
        } else {
            var isKnownProblemsExpanded by rememberSaveable { mutableStateOf(true) }
            val resources = LocalResources.current

            TransformingLazyColumn(
                state = columnState,
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize().testTag("DetailsList"),
            ) {
                item(key = "title", contentType = "title") {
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
                            text = itemName,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }

                if (knownProblems.isNotEmpty()) {
                    item(key = "problems_header", contentType = "header") {
                        ExpandableHeader(
                            text = stringResource(R.string.known_issue_warning),
                            isExpanded = isKnownProblemsExpanded,
                            isAmbientMode = isAmbientMode,
                            onClick = {
                                if (!isAmbientMode) {
                                    isKnownProblemsExpanded = !isKnownProblemsExpanded
                                }
                            },
                            transformationSpec = transformationSpec,
                        )
                    }

                    if (isKnownProblemsExpanded) {
                        items(
                            count = knownProblems.size,
                            key = { index -> "problem_${knownProblems[index].id}" },
                            contentType = { "problem" },
                        ) { index ->
                            KnownProblemItem(
                                problem = knownProblems[index],
                                transformationSpec = transformationSpec,
                                isAmbientMode = isAmbientMode,
                                onUrlClick = onUrlClick,
                            )
                        }
                    }
                }

                items(
                    count = propertyList.size,
                    key = { index -> "property_${propertyList[index].id}" },
                    contentType = { "property" },
                ) { index ->
                    DetailsPropertyItem(
                        property = propertyList[index],
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                        resources = resources,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.ExpandableHeader(
    text: String,
    isExpanded: Boolean,
    isAmbientMode: Boolean,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
) {
    val rotation by
        animateFloatAsState(
            targetValue = if (isExpanded) 0f else 180f,
            label = "rotation",
        )

    val stateDescription =
        stringResource(if (isExpanded) R.string.state_expanded else R.string.state_collapsed)

    TitleCard(
        onClick = onClick,
        enabled = !isAmbientMode,
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color =
                    if (isAmbientMode) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
        },
        modifier =
            Modifier.fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                .semantics {
                    heading()
                    this.stateDescription = stateDescription
                },
        transformation = SurfaceTransformation(transformationSpec),
    ) {
        if (!isAmbientMode) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow),
                contentDescription = null,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = rotation },
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.KnownProblemItem(
    problem: KnownProblem,
    transformationSpec: TransformationSpec,
    isAmbientMode: Boolean = false,
    onUrlClick: (String) -> Unit = {},
) {
    val description =
        remember(problem.description) {
            AnnotatedString.fromHtml(problem.description)
        }

    TitleCard(
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
            )
        },
        modifier =
            Modifier.fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
    ) {
        if (problem.urls.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                problem.urls.forEach { url ->
                    CompactButton(
                        onClick = { onUrlClick(url) },
                        enabled = !isAmbientMode,
                        colors = ButtonDefaults.outlinedButtonColors(),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = !isAmbientMode),
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                text = url,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.DetailsPropertyItem(
    property: DetailsProperty,
    transformationSpec: TransformationSpec,
    isAmbientMode: Boolean = false,
    resources: Resources = LocalResources.current,
) {
    val contentDescription =
        remember(property, resources) {
            resources.getString(
                R.string.details_row_content_description,
                property.name,
                property.value,
            )
        }
    val valueStyle = MaterialTheme.typography.bodyMedium
    val formattedValue =
        if (property.isMonospace) {
            null
        } else {
            rememberFormattedDetailsValue(property.value, valueStyle)
        }

    TitleCard(
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            if (property.name.isNotEmpty()) {
                Text(
                    text = property.name,
                    style = MaterialTheme.typography.titleSmall,
                    color =
                        if (isAmbientMode) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        subtitle = {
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
                        if (property.isMonospace) valueStyle.copy(fontFamily = FontFamily.Monospace)
                        else valueStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        modifier =
            Modifier.fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                .clearAndSetSemantics {
                    this.contentDescription = contentDescription
                },
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@WearPreviewDevices
@Composable
private fun WearDeviceInfoScreenPreview() {
    CodecInfoTheme {
        WearDetailsScreen(
            itemName = stringResource(R.string.device_info),
            propertyList =
                objectListOf(
                    DetailsProperty(1, "Manufacturer", "Google"),
                    DetailsProperty(2, "Model", "Pixel Watch 3"),
                ),
            knownProblems = emptyObjectList(),
            isLoading = false,
            isAmbientMode = false,
            onShareClick = {},
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearDetailsScreenPreview() {
    CodecInfoTheme {
        WearDetailsScreen(
            itemName = "c2.android.amrnb.decoder",
            propertyList =
                mutableObjectListOf(
                    DetailsProperty(1, "Alignment", "2x2"),
                    DetailsProperty(2, "Block size", "16x16"),
                    DetailsProperty(3, "Frame rate", "1-960"),
                ),
            knownProblems =
                mutableObjectListOf(
                    KnownProblem(
                        id = 1,
                        codecName = "c2.android.amrnb.decoder",
                        description = "This codec has <b>known issues</b>.",
                        urls = mutableObjectListOf("https://google.com"),
                    )
                ),
            isLoading = false,
            isAmbientMode = false,
            onShareClick = {},
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDetailsScreenLoadingPreview() {
    CodecInfoTheme {
        WearDetailsScreen(
            itemName = "Loading...",
            propertyList = mutableObjectListOf(),
            knownProblems = mutableObjectListOf(),
            isLoading = true,
            isAmbientMode = false,
            onShareClick = {},
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearDetailsScreenAmbientPreview() {
    CodecInfoTheme {
        WearDetailsScreen(
            itemName = "c2.android.amrnb.decoder",
            propertyList =
                mutableObjectListOf(
                    DetailsProperty(
                        id = 1,
                        name = "Alignment",
                        value = "2x2",
                    )
                ),
            knownProblems = mutableObjectListOf(),
            isLoading = false,
            isAmbientMode = true,
            onShareClick = {},
        )
    }
}
