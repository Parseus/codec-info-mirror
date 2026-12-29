package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Library
import com.parseus.codecinfo.data.LicenseType
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors

@Composable
fun WearLicensesScreen(
    libraries: ObjectList<Library>,
    onLibraryClick: (Library) -> Unit,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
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
            userScrollEnabled = !isAmbientMode,
            modifier = Modifier.fillMaxSize().testTag("LicensesList"),
        ) {
            item(key = "header", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.about_licenses),
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            items(
                count = libraries.size,
                key = { libraries[it].name },
                contentType = { "license" },
            ) { index ->
                val library = libraries[index]
                LicenseItem(
                    library = library,
                    onClick = { onLibraryClick(library) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.LicenseItem(
    library: Library,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    Button(
        label = { Text(library.name) },
        secondaryLabel = {
            Text(
                text = library.url,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearLicensesScreenPreview() {
    CodecInfoTheme {
        WearLicensesScreen(
            libraries =
                objectListOf(
                    Library("Library 1", "https://url1.com", LicenseType.APACHE2),
                    Library("Library 2", "https://url2.com", LicenseType.MIT),
                ),
            onLibraryClick = {},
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
                    library =
                        Library(
                            "Example Library",
                            "https://example.com/library",
                            LicenseType.APACHE2,
                        ),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                )
            }
        }
    }
}
