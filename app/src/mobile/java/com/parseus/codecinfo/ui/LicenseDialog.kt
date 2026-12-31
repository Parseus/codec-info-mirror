package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.Library
import com.parseus.codecinfo.data.LicenseType
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.withCodecInfoMono
import com.parseus.codecinfo.utils.toAnnotatedString

@Composable
fun LicenseDialog(
    libraries: ObjectList<Library>,
    onDismiss: () -> Unit,
    onLinkClicked: (String) -> Unit,
) {
    val groupedLibraries =
        remember(libraries) {
            libraries
                .asList()
                .groupBy { it.license }
                .map { (license, libs) ->
                    LicenseGroup(license, libs)
                }
        }

    val listState = rememberLazyListState()
    val appName = stringResource(R.string.app_name)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.about_licenses),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            ZoomableContent { zoomModifier ->
                LazyColumn(
                    state = listState,
                    modifier =
                        zoomModifier
                            .fillMaxWidth()
                            .filterOwnProcessTextContextMenu(appName)
                            .verticalInteractiveScrollbar(listState),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(
                        items = groupedLibraries,
                        key = { it.licenseType.name },
                        contentType = { "license_group" },
                    ) { group ->
                        LicenseGroupItem(
                            group = group,
                            onLinkClicked = onLinkClicked,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        modifier =
            Modifier.safeDrawingPadding()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    )
}

@Composable
private fun LicenseGroupItem(group: LicenseGroup, onLinkClicked: (String) -> Unit) {
    SelectionContainer {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.about_license_notice_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )

            val colorPrimary = MaterialTheme.colorScheme.primary
            val linkStyles =
                remember(colorPrimary) {
                    TextLinkStyles(
                        style =
                            SpanStyle(
                                color = colorPrimary,
                                textDecoration = TextDecoration.Underline,
                            )
                    )
                }

            Column(
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                group.libraries.forEach { library ->
                    val libraryName =
                        remember(library, linkStyles, onLinkClicked) {
                            buildAnnotatedString {
                                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append("\u2022 ")
                                }
                                withLink(
                                    LinkAnnotation.Url(
                                        url = library.url,
                                        styles = linkStyles,
                                        linkInteractionListener = { onLinkClicked(library.url) },
                                    )
                                ) {
                                    append(library.name)
                                }
                            }
                        }
                    Text(
                        text = libraryName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }

            val licenseText =
                remember(group.licenseType) {
                    group.licenseType.getSpannable().toAnnotatedString(linkStyles, onLinkClicked)
                }
            val licenseBlockShape = MaterialTheme.shapes.medium
            Text(
                text = licenseText,
                modifier =
                    Modifier.fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = licenseBlockShape,
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = licenseBlockShape,
                        )
                        .padding(12.dp),
                style = MaterialTheme.typography.bodySmall.withCodecInfoMono(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Immutable
private data class LicenseGroup(val licenseType: LicenseType, val libraries: List<Library>)

@Preview(showBackground = true)
@Composable
private fun LicenseDialogPreview() {
    CodecInfoTheme {
        LicenseDialog(
            libraries =
                objectListOf(
                    Library(
                        "Android Jetpack",
                        "https://developer.android.com/jetpack",
                        LicenseType.APACHE2,
                    ),
                    Library("Kotlin", "https://github.com/JetBrains/kotlin", LicenseType.APACHE2),
                ),
            onDismiss = {},
            onLinkClicked = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun LicenseGroupItemPreview() {
    CodecInfoTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            LicenseGroupItem(
                group =
                    LicenseGroup(
                        licenseType = LicenseType.APACHE2,
                        libraries =
                            listOf(
                                Library(
                                    "Android Jetpack",
                                    "https://developer.android.com/jetpack",
                                    LicenseType.APACHE2,
                                )
                            ),
                    ),
                onLinkClicked = {},
            )
        }
    }
}
