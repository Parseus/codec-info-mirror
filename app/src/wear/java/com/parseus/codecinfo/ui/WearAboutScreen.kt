package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearAboutScreen(
    appVersion: String?,
    onChangelogClick: () -> Unit,
    onLicensesClick: () -> Unit,
    onBugReportClick: () -> Unit,
    onCodebergClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val contentPadding = ScreenScaffoldDefaults.contentPadding
    val focusRequester = remember { FocusRequester() }

    SwipeToDismissBox(
        onDismissed = onDismiss,
        userSwipeEnabled = !isAmbientMode
    ) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(
                scrollState = columnState,
                contentPadding = contentPadding,
                scrollIndicator = { ScrollIndicator(columnState) },
                modifier = modifier
                    .fillMaxSize()
                    .hierarchicalFocusGroup(active = true)
            ) { paddingValues ->
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    modifier = Modifier
                        .fillMaxSize()
                        .requestFocusOnHierarchyActive()
                        .focusRequester(focusRequester)
                        .rotaryScrollable(RotaryScrollableDefaults.behavior(columnState), focusRequester)
                        .testTag("AboutList")
                ) {
                    item(key = "header") {
                        ListHeader(
                            modifier = Modifier.transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text(
                                text = stringResource(R.string.app_version, appVersion ?: ""),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }

                    item(key = "changelog") {
                        val onClick = remember { onChangelogClick }
                        AboutButton(
                            label = stringResource(R.string.about_changelog),
                            iconResId = R.drawable.ic_changelog,
                            onClick = onClick,
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }

                    item(key = "licenses") {
                        val onClick = remember { onLicensesClick }
                        AboutButton(
                            label = stringResource(R.string.about_licenses),
                            iconResId = R.drawable.ic_licenses,
                            onClick = onClick,
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }

                    item(key = "bug_report") {
                        val onClick = remember { onBugReportClick }
                        AboutButton(
                            label = stringResource(R.string.about_report_bugs),
                            iconResId = R.drawable.ic_report_bugs,
                            onClick = onClick,
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }

                    item(key = "codeberg") {
                        val onClick = remember { onCodebergClick }
                        AboutButton(
                            label = stringResource(R.string.about_codeberg),
                            iconResId = R.drawable.ic_codeberg,
                            onClick = onClick,
                            transformationSpec = transformationSpec,
                            isAmbientMode = isAmbientMode
                        )
                    }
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
    isAmbientMode: Boolean = false
) {
    Button(
        label = { Text(label) },
        icon = {
            if (!isAmbientMode) {
                Icon(
                    painter = painterResource(iconResId),
                    contentDescription = null
                )
            }
        },
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec),
        transformation = SurfaceTransformation(transformationSpec)
    )
}

@WearPreviewDevices
@Composable
private fun WearAboutScreenPreview() {
    CodecInfoTheme {
        WearAboutScreen(
            appVersion = "1.2.3",
            onChangelogClick = {},
            onLicensesClick = {},
            onBugReportClick = {},
            onCodebergClick = {},
            onDismiss = {}
        )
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
                    transformationSpec = rememberTransformationSpec()
                )
            }
        }
    }
}
