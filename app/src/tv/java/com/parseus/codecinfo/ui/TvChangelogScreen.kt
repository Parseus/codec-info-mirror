package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.*
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ChangelogEntry
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.viewmodels.AboutViewModel

@Composable
fun TvChangelogScreen(
    modifier: Modifier = Modifier,
    viewModel: AboutViewModel = viewModel(),
) {
    val entries by viewModel.changelogEntries.collectAsStateWithLifecycle()
    TvChangelogScreenContent(entries = entries, modifier = modifier)
}

@Composable
private fun TvChangelogScreenContent(
    entries: ObjectList<ChangelogEntry>,
    modifier: Modifier = Modifier,
) {
    // Focus is lost after switching from the About screen. The entries can be loaded later.
    val focusRequester = remember { FocusRequester() }
    val hasEntries = entries.isNotEmpty()
    LaunchedEffect(hasEntries) {
        if (hasEntries) focusRequester.requestFocus()
    }

    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Text(
            text = stringResource(R.string.about_changelog),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp).semantics { heading() },
        )

        LazyColumn(
            modifier =
                Modifier.fillMaxSize().focusRequester(focusRequester).testTag("ChangelogList"),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            entries.forEach { entry ->
                stickyHeader(
                    key = "${entry.version}_header",
                    contentType = "version_header",
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()
                    Surface(
                        colors =
                            SurfaceDefaults.colors(
                                containerColor =
                                    if (isFocused) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.surface
                            ),
                        modifier =
                            Modifier.fillMaxWidth()
                                .focusable(interactionSource = interactionSource),
                    ) {
                        Text(
                            text = stringResource(R.string.app_version, entry.version),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier =
                                Modifier.padding(top = 16.dp, bottom = 8.dp).semantics {
                                    heading()
                                },
                        )
                    }
                }

                items(
                    count = entry.changes.size,
                    key = { index -> "${entry.version}_change_$index" },
                    contentType = { "change" },
                ) { index ->
                    ChangelogItem(change = entry.changes[index])
                }

                item {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ChangelogItem(change: String) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Surface(
        colors =
            SurfaceDefaults.colors(
                containerColor =
                    if (isFocused) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    else Color.Transparent
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth().focusable(interactionSource = interactionSource),
    ) {
        Row(
            modifier =
                Modifier.padding(start = 24.dp, top = 4.dp, bottom = 4.dp, end = 16.dp).semantics(
                    mergeDescendants = true
                ) {}
        ) {
            Text(
                text = "• ",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = change,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvChangelogScreenPreview() {
    val sampleEntries =
        mutableObjectListOf(
            ChangelogEntry(
                version = "3.0.0",
                changes =
                    mutableObjectListOf(
                        "Complete UI rewrite with Jetpack Compose",
                        "Added support for new codec properties",
                        "Improved TV navigation experience",
                    ),
            ),
            ChangelogEntry(
                version = "2.9.0",
                changes =
                    mutableObjectListOf(
                        "Added listing AV1 profile levels",
                        "Bug fixes and performance improvements",
                    ),
            ),
        )

    CodecInfoTheme {
        Surface {
            TvChangelogScreenContent(entries = sampleEntries)
        }
    }
}
