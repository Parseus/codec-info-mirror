package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.google.android.horologist.compose.layout.rememberResponsiveColumnState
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
                            onClick = onClick
                        )
                    }

                    item(key = "licenses") {
                        val onClick = remember { onLicensesClick }
                        AboutButton(
                            label = stringResource(R.string.about_licenses),
                            iconResId = R.drawable.ic_licenses,
                            onClick = onClick
                        )
                    }

                    item(key = "bug_report") {
                        val onClick = remember { onBugReportClick }
                        AboutButton(
                            label = stringResource(R.string.about_report_bugs),
                            iconResId = R.drawable.ic_report_bugs,
                            onClick = onClick
                        )
                    }

                    item(key = "codeberg") {
                        val onClick = remember { onCodebergClick }
                        AboutButton(
                            label = stringResource(R.string.about_codeberg),
                            iconResId = R.drawable.ic_codeberg,
                            onClick = onClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutButton(
    label: String,
    iconResId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        label = { Text(label) },
        icon = {
            Icon(
                painter = painterResource(iconResId),
                contentDescription = null
            )
        },
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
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
        AboutButton(
            label = "Changelog",
            iconResId = R.drawable.ic_changelog,
            onClick = {}
        )
    }
}
