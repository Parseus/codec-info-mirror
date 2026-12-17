package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ListHeader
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
import com.parseus.codecinfo.data.Library
import com.parseus.codecinfo.data.LicenseType
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearLicensesScreen(
    libraries: ObjectList<Library>,
    onLibraryClick: (Library) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val contentPadding = ScreenScaffoldDefaults.contentPadding
    val focusRequester = remember { FocusRequester() }

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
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
                        .testTag("LicensesList")
                ) {
                    item(key = "header") {
                        ListHeader(
                            modifier = Modifier.transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text(
                                text = stringResource(R.string.about_licenses),
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }

                    items(
                        count = libraries.size,
                        key = { libraries[it].name }
                    ) { index ->
                        val library = libraries[index]
                        LicenseItem(
                            library = library,
                            onClick = { onLibraryClick(library) },
                            transformationSpec = transformationSpec,
                            modifier = Modifier.transformedHeight(this, transformationSpec)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.LicenseItem(
    library: Library,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier
) {
    val rememberedOnClick = remember(library) { onClick }
    Button(
        label = { Text(library.name) },
        secondaryLabel = {
            Text(
                text = library.url,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        onClick = rememberedOnClick,
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec),
        transformation = SurfaceTransformation(transformationSpec)
    )
}

@WearPreviewDevices
@Composable
private fun WearLicensesScreenPreview() {
    CodecInfoTheme {
        WearLicensesScreen(
            libraries = objectListOf(
                Library("Library 1", "https://url1.com", LicenseType.APACHE2),
                Library("Library 2", "https://url2.com", LicenseType.MIT)
            ),
            onLibraryClick = {},
            onDismiss = {}
        )
    }
}

@WearPreviewDevices
@Composable
private fun LicenseItemPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                LicenseItem(
                    library = Library("Example Library", "https://example.com/library", LicenseType.APACHE2),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec()
                )
            }
        }
    }
}
