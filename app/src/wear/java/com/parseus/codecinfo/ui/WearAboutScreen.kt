package com.parseus.codecinfo.ui

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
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
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import androidx.wear.input.WearableButtons
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors
import com.parseus.codecinfo.ui.theme.wearCardBorder
import com.parseus.codecinfo.ui.theme.wearCardColors
import com.parseus.codecinfo.utils.PhysicalButtonShortcutInfo

@Composable
fun WearAboutScreen(
    appVersion: String?,
    onChangelogClick: () -> Unit,
    onLicensesClick: () -> Unit,
    onBugReportClick: () -> Unit,
    onCodebergClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    physicalButtonShortcut: PhysicalButtonShortcutInfo? = null,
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
            modifier = Modifier.fillMaxSize().testTag("AboutList"),
        ) {
            item(key = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.app_version, appVersion.orEmpty()),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            item(key = "changelog", contentType = "button") {
                AboutButton(
                    label = stringResource(R.string.about_changelog),
                    iconResId = R.drawable.ic_changelog,
                    onClick = onChangelogClick,
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "licenses", contentType = "button") {
                AboutButton(
                    label = stringResource(R.string.about_licenses),
                    iconResId = R.drawable.ic_licenses,
                    onClick = onLicensesClick,
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "bug_report", contentType = "button") {
                AboutButton(
                    label = stringResource(R.string.about_report_bugs),
                    iconResId = R.drawable.ic_report_bugs,
                    onClick = onBugReportClick,
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "codeberg", contentType = "button") {
                AboutButton(
                    label = stringResource(R.string.about_codeberg),
                    iconResId = R.drawable.ic_codeberg,
                    onClick = onCodebergClick,
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            item(key = "privacy_policy", contentType = "button") {
                AboutButton(
                    label = stringResource(R.string.about_privacy_policy),
                    iconResId = R.drawable.ic_privacy_policy,
                    onClick = onPrivacyPolicyClick,
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }

            if (physicalButtonShortcut != null) {
                item(key = "physical_buttons_header", contentType = "header") {
                    ListHeader(
                        modifier =
                            Modifier.transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(
                                    ListHeaderDefaults.minimumTopListContentPadding
                                ),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Text(
                            text = stringResource(R.string.wear_physical_buttons_header),
                            modifier = Modifier.semantics { heading() },
                            color =
                                if (isAmbientMode) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                item(key = "physical_button_stem_1", contentType = "shortcut") {
                    PhysicalButtonShortcutCard(
                        shortcut = physicalButtonShortcut,
                        transformationSpec = transformationSpec,
                        isAmbientMode = isAmbientMode,
                    )
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.AboutButton(
    label: String,
    iconResId: Int,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    Button(
        label = { Text(label) },
        icon =
            if (!isAmbientMode) {
                {
                    Icon(
                        painter = painterResource(iconResId),
                        contentDescription = null,
                    )
                }
            } else {
                null
            },
        onClick = onClick,
        enabled = !isAmbientMode,
        colors = wearButtonColors(isAmbientMode),
        border = wearButtonBorder(isAmbientMode, enabled = !isAmbientMode),
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@Composable
private fun TransformingLazyColumnItemScope.PhysicalButtonShortcutCard(
    shortcut: PhysicalButtonShortcutInfo,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    val locationLabel = stringResource(shortcut.locationResId)
    val actionLabel = stringResource(shortcut.actionResId)
    val cardContentDescription =
        stringResource(R.string.details_row_content_description, locationLabel, actionLabel)

    TitleCard(
        colors = wearCardColors(isAmbientMode),
        border = wearCardBorder(isAmbientMode),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isAmbientMode && shortcut.locationZone != WearableButtons.LOCATION_UNKNOWN) {
                    PhysicalButtonPositionIcon(locationZone = shortcut.locationZone)
                }
                Text(
                    text = locationLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        subtitle = {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                .semantics(mergeDescendants = true) { contentDescription = cardContentDescription },
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@Composable
private fun PhysicalButtonPositionIcon(
    locationZone: Int,
    modifier: Modifier = Modifier,
    bezelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    buttonColor: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier.size(INDICATOR_SIZE_DP.dp)) {
        val strokePx = INDICATOR_STROKE_DP.dp.toPx()
        val gapPx = INDICATOR_GAP_DP.dp.toPx()
        val pillWidthPx = INDICATOR_PILL_WIDTH_DP.dp.toPx()
        val pillCornerRadius = CornerRadius(pillWidthPx / 2f, pillWidthPx / 2f)

        if (locationZone in WearableButtons.LOCATION_EAST..WearableButtons.LOCATION_ESE) {
            val radius = size.minDimension * ROUND_BEZEL_RADIUS_FRACTION
            val pillHeightPx = ROUND_PILL_HEIGHT_DP.dp.toPx()
            drawCircle(
                color = bezelColor,
                radius = radius,
                style = Stroke(width = strokePx),
            )
            rotate(degrees = -locationZone * ROUND_ZONE_DEGREES_STEP) {
                drawRoundRect(
                    color = buttonColor,
                    topLeft = Offset(center.x + radius + gapPx, center.y - pillHeightPx / 2f),
                    size = Size(pillWidthPx, pillHeightPx),
                    cornerRadius = pillCornerRadius,
                )
            }
        } else if (
            locationZone in WearableButtons.LOCATION_TOP_RIGHT..WearableButtons.LOCATION_RIGHT_TOP
        ) {
            val boxSize = size.minDimension * RECT_BEZEL_SIZE_FRACTION
            val halfBox = boxSize / 2f
            val cornerRadiusPx = RECT_BEZEL_CORNER_DP.dp.toPx()
            val pillHeightPx = RECT_PILL_HEIGHT_DP.dp.toPx()
            val (rotationDegrees, edgePosition) = rectIndicatorPlacement(locationZone)
            drawRoundRect(
                color = bezelColor,
                topLeft = Offset(center.x - halfBox, center.y - halfBox),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                style = Stroke(width = strokePx),
            )
            rotate(degrees = rotationDegrees) {
                val pillTop =
                    center.y + edgePosition * (halfBox * RECT_EDGE_OFFSET_FRACTION) -
                        pillHeightPx / 2f
                drawRoundRect(
                    color = buttonColor,
                    topLeft = Offset(center.x + halfBox + gapPx, pillTop),
                    size = Size(pillWidthPx, pillHeightPx),
                    cornerRadius = pillCornerRadius,
                )
            }
        }
    }
}

private fun rectIndicatorPlacement(locationZone: Int): Pair<Float, Int> =
    when (locationZone) {
        WearableButtons.LOCATION_RIGHT_TOP -> RECT_ROTATION_RIGHT to EDGE_FIRST_THIRD
        WearableButtons.LOCATION_RIGHT_CENTER -> RECT_ROTATION_RIGHT to EDGE_CENTER
        WearableButtons.LOCATION_RIGHT_BOTTOM -> RECT_ROTATION_RIGHT to EDGE_LAST_THIRD
        WearableButtons.LOCATION_BOTTOM_RIGHT -> RECT_ROTATION_BOTTOM to EDGE_FIRST_THIRD
        WearableButtons.LOCATION_BOTTOM_CENTER -> RECT_ROTATION_BOTTOM to EDGE_CENTER
        WearableButtons.LOCATION_BOTTOM_LEFT -> RECT_ROTATION_BOTTOM to EDGE_LAST_THIRD
        WearableButtons.LOCATION_LEFT_BOTTOM -> RECT_ROTATION_LEFT to EDGE_FIRST_THIRD
        WearableButtons.LOCATION_LEFT_CENTER -> RECT_ROTATION_LEFT to EDGE_CENTER
        WearableButtons.LOCATION_LEFT_TOP -> RECT_ROTATION_LEFT to EDGE_LAST_THIRD
        WearableButtons.LOCATION_TOP_LEFT -> RECT_ROTATION_TOP to EDGE_FIRST_THIRD
        WearableButtons.LOCATION_TOP_CENTER -> RECT_ROTATION_TOP to EDGE_CENTER
        WearableButtons.LOCATION_TOP_RIGHT -> RECT_ROTATION_TOP to EDGE_LAST_THIRD
        else -> RECT_ROTATION_RIGHT to EDGE_CENTER
    }

private const val INDICATOR_SIZE_DP = 24f
private const val INDICATOR_STROKE_DP = 1.75f
private const val INDICATOR_GAP_DP = 1f
private const val INDICATOR_PILL_WIDTH_DP = 2.5f
private const val ROUND_BEZEL_RADIUS_FRACTION = 0.34f
private const val ROUND_PILL_HEIGHT_DP = 6f
private const val ROUND_ZONE_DEGREES_STEP = 22.5f
private const val RECT_BEZEL_SIZE_FRACTION = 0.66f
private const val RECT_BEZEL_CORNER_DP = 3f
private const val RECT_PILL_HEIGHT_DP = 4.5f
private const val RECT_EDGE_OFFSET_FRACTION = 0.5f
private const val RECT_ROTATION_RIGHT = 0f
private const val RECT_ROTATION_BOTTOM = 90f
private const val RECT_ROTATION_LEFT = 180f
private const val RECT_ROTATION_TOP = -90f
private const val EDGE_FIRST_THIRD = -1
private const val EDGE_CENTER = 0
private const val EDGE_LAST_THIRD = 1

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearAboutScreenPreview() {
    CodecInfoTheme {
        WearAboutScreen(
            appVersion = "1.2.3",
            onChangelogClick = {},
            onLicensesClick = {},
            onBugReportClick = {},
            onCodebergClick = {},
            onPrivacyPolicyClick = {},
        )
    }
}

@WearPreviewDevices
@Composable
private fun WearAboutScreenWithPhysicalButtonPreview() {
    CodecInfoTheme {
        WearAboutScreen(
            appVersion = "3.0.0",
            onChangelogClick = {},
            onLicensesClick = {},
            onBugReportClick = {},
            onCodebergClick = {},
            onPrivacyPolicyClick = {},
            physicalButtonShortcut =
                PhysicalButtonShortcutInfo(
                    keyCode = KeyEvent.KEYCODE_STEM_1,
                    actionResId = R.string.action_search,
                    locationResId = R.string.wear_button_location_top_right,
                    locationZone = WearableButtons.LOCATION_NE,
                ),
        )
    }
}

@WearPreviewDevices
@Composable
private fun PhysicalButtonShortcutCardRectPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                PhysicalButtonShortcutCard(
                    shortcut =
                        PhysicalButtonShortcutInfo(
                            keyCode = KeyEvent.KEYCODE_STEM_1,
                            actionResId = R.string.action_search,
                            locationResId = R.string.wear_button_location_right_top,
                            locationZone = WearableButtons.LOCATION_RIGHT_TOP,
                        ),
                    transformationSpec = rememberTransformationSpec(),
                )
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun PhysicalButtonShortcutCardAmbientPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                PhysicalButtonShortcutCard(
                    shortcut =
                        PhysicalButtonShortcutInfo(
                            keyCode = KeyEvent.KEYCODE_STEM_1,
                            actionResId = R.string.action_search,
                            locationResId = R.string.wear_button_location_top_right,
                            locationZone = WearableButtons.LOCATION_NE,
                        ),
                    transformationSpec = rememberTransformationSpec(),
                    isAmbientMode = true,
                )
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun AboutButtonPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                AboutButton(
                    label = "Changelog",
                    iconResId = R.drawable.ic_changelog,
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                )
            }
        }
    }
}
