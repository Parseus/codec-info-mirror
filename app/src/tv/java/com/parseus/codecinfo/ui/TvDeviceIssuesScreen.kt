package com.parseus.codecinfo.ui

import android.net.Uri
import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.fastMap
import com.parseus.codecinfo.utils.overscanSafePadding

@Composable
fun TvDeviceIssuesScreen(
    deviceIssuesList: ObjectList<KnownProblem>,
    onOpenUrl: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().overscanSafePadding()) {
        Text(
            text = stringResource(R.string.known_issue_warning),
            modifier = Modifier.padding(bottom = 16.dp).semantics { heading() },
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineMedium,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().focusRestorer().testTag("DeviceIssuesList"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(
                count = deviceIssuesList.size,
                key = { index -> deviceIssuesList[index].id },
                contentType = { "device_issue" },
            ) { index ->
                TvDeviceIssueItem(
                    knownProblem = deviceIssuesList[index],
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun TvDeviceIssueItem(
    knownProblem: KnownProblem,
    modifier: Modifier = Modifier,
    onOpenUrl: (Uri) -> Unit,
) {
    var showMenu by rememberSaveable { mutableStateOf(false) }

    val annotatedDescription =
        remember(knownProblem.description) {
            AnnotatedString.fromHtml(knownProblem.description)
        }

    val contentDesc =
        "${stringResource(R.string.known_issue_desc_header)}: ${annotatedDescription.text}"

    if (knownProblem.urls.isEmpty()) {
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()
        Surface(
            modifier =
                modifier.fillMaxWidth().focusable(interactionSource = interactionSource).semantics(
                    mergeDescendants = true
                ) {
                    contentDescription = contentDesc
                },
            shape = MaterialTheme.shapes.medium,
            colors =
                SurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            border =
                if (isFocused) {
                    Border(
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        shape = MaterialTheme.shapes.medium,
                    )
                } else {
                    Border.None
                },
        ) {
            DeviceIssueCardContent(knownProblem, annotatedDescription)
        }
    } else {
        val focusBorder =
            Border(
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                shape = MaterialTheme.shapes.medium,
            )
        Surface(
            modifier =
                modifier.fillMaxWidth().semantics {
                    contentDescription = contentDesc
                    role = Role.Button
                },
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
                if (knownProblem.urls.size == 1) {
                    onOpenUrl(knownProblem.urls[0].toUri())
                } else {
                    showMenu = true
                }
            },
        ) {
            DeviceIssueCardContent(knownProblem, annotatedDescription)
        }

        if (showMenu && knownProblem.urls.size > 1) {
            val actions =
                remember(knownProblem.urls, onOpenUrl) {
                    knownProblem.urls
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
private fun DeviceIssueCardContent(
    knownProblem: KnownProblem,
    annotatedDescription: AnnotatedString,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.known_issue_desc_header),
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )

        Text(
            text = annotatedDescription,
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )

        if (knownProblem.urls.isNotEmpty()) {
            Text(
                text = stringResource(R.string.known_issue_sources_header),
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )

            val linkStyles = rememberLinkStyles(MaterialTheme.colorScheme.primary)
            val bulletedUrls = rememberBulletedUrls(knownProblem.urls, linkStyles)
            Text(
                text = bulletedUrls,
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvDeviceIssuesScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvDeviceIssuesScreen(
                deviceIssuesList =
                    objectListOf(
                        KnownProblem(
                            id = 1,
                            description = "Sample issue with <b>HTML</b> support.",
                            urls = objectListOf("https://example.com"),
                        )
                    ),
                onOpenUrl = {},
            )
        }
    }
}
