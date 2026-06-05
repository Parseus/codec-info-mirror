package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.google.android.horologist.compose.layout.rememberResponsiveColumnState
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
    val columnState = rememberResponsiveColumnState()

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(
                scrollState = columnState.state
            ) {
                ScalingLazyColumn(
                    columnState = columnState,
                    modifier = modifier.fillMaxSize()
                ) {
                    item(key = "header") {
                        ListHeader {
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
                            onClick = { onLibraryClick(library) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseItem(
    library: Library,
    onClick: () -> Unit,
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
        modifier = modifier.fillMaxWidth()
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
        LicenseItem(
            library = Library("Example Library", "https://example.com/library", LicenseType.APACHE2),
            onClick = {}
        )
    }
}
