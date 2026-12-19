package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Library
import com.parseus.codecinfo.data.VARIANT_LIBRARIES
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding

@Composable
fun TvLicensesScreen(
    modifier: Modifier = Modifier,
    libraries: ObjectList<Library> = VARIANT_LIBRARIES,
    onLibraryClick: (Library) -> Unit
) {
    // Focus is lost after switching from the About screen.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .overscanSafePadding()
    ) {
        Text(
            text = stringResource(R.string.about_licenses),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(bottom = 24.dp)
                .semantics { heading() }
        )

        LazyColumn(
            modifier = Modifier
                .focusRequester(focusRequester)
                .testTag("LicensesList"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(
                count = libraries.size,
                key = { index -> libraries[index].name }
            ) { index ->
                val library = libraries[index]
                TvLicenseListItem(
                    library = library,
                    onClick = { onLibraryClick(library) }
                )
            }
        }
    }
}

@Composable
private fun TvLicenseListItem(
    library: Library,
    onClick: () -> Unit
) {
    ListItem(
        selected = false,
        onClick = onClick,
        headlineContent = {
            Text(text = library.name)
        },
        supportingContent = {
            Text(
                text = library.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_external_link),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    )
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvLicensesScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvLicensesScreen(onLibraryClick = {})
        }
    }
}