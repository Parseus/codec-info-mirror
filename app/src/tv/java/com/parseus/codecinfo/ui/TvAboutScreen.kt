package com.parseus.codecinfo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.SHOW_RATE_APP
import com.parseus.codecinfo.utils.overscanSafePadding
import com.parseus.codecinfo.viewmodels.AboutViewModel

@Composable
fun TvAboutScreen(
    onChangelogClick: () -> Unit,
    onLicensesClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onRateClick: () -> Unit,
    onBugReportClick: () -> Unit,
    onCodebergClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AboutViewModel = viewModel(),
    returnedFrom: AboutSubScreen = AboutSubScreen.Main,
) {
    val appIcon by viewModel.appIcon.collectAsStateWithLifecycle()
    val appVersion by viewModel.appVersion.collectAsStateWithLifecycle()

    Row(
        modifier = modifier.fillMaxSize().overscanSafePadding(),
        horizontalArrangement = Arrangement.spacedBy(48.dp),
    ) {
        AboutInfoSection(
            modifier = Modifier.weight(0.4f).fillMaxHeight(),
            appIcon = appIcon,
            appVersion = appVersion,
        )

        AboutActionSection(
            modifier = Modifier.weight(0.6f).fillMaxHeight(),
            returnedFrom = returnedFrom,
            onChangelogClick = onChangelogClick,
            onLicensesClick = onLicensesClick,
            onCodebergClick = onCodebergClick,
            onPrivacyPolicyClick = onPrivacyPolicyClick,
            onFeedbackClick = onFeedbackClick,
            onRateClick = onRateClick,
            onBugReportClick = onBugReportClick,
            onBackClick = onBackClick,
        )
    }
}

@Composable
private fun TvAboutListItem(
    title: String,
    iconResId: Int,
    onClick: () -> Unit,
    requestInitialFocus: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    if (requestInitialFocus) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }

    ListItem(
        selected = false,
        onClick = onClick,
        scale = ListItemScale.None,
        modifier = Modifier.focusRequester(focusRequester),
        headlineContent = {
            Text(text = title)
        },
        leadingContent = {
            Icon(
                painter = painterResource(iconResId),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
    )
}

@Composable
private fun AboutInfoSection(
    appIcon: ImageBitmap?,
    appVersion: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        appIcon?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.size(128.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        appVersion?.let {
            Text(
                text = stringResource(R.string.app_version, it),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.copyright),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutActionSection(
    returnedFrom: AboutSubScreen,
    onChangelogClick: () -> Unit,
    onLicensesClick: () -> Unit,
    onCodebergClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onRateClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onBugReportClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag("AboutList"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 32.dp),
    ) {
        // Focus is lost after switching from a subscreen, so it's moved back to the item that
        // opened it.
        item(key = "changelog") {
            TvAboutListItem(
                stringResource(R.string.about_changelog),
                R.drawable.ic_changelog,
                onChangelogClick,
                requestInitialFocus = returnedFrom == AboutSubScreen.Changelog,
            )
        }
        item(key = "licenses") {
            TvAboutListItem(
                stringResource(R.string.about_licenses),
                R.drawable.ic_licenses,
                onLicensesClick,
                requestInitialFocus = returnedFrom == AboutSubScreen.Licenses,
            )
        }
        item(key = "codeberg") {
            TvAboutListItem(
                stringResource(R.string.about_codeberg),
                R.drawable.ic_codeberg,
                onCodebergClick,
            )
        }
        item(key = "privacy_policy") {
            TvAboutListItem(
                stringResource(R.string.about_privacy_policy),
                R.drawable.ic_privacy_policy,
                onPrivacyPolicyClick,
            )
        }
        if (SHOW_RATE_APP) {
            item(key = "rate") {
                TvAboutListItem(
                    stringResource(R.string.about_rate_app),
                    R.drawable.ic_rate_app,
                    onRateClick,
                )
            }
        }
        item(key = "feedback") {
            TvAboutListItem(
                stringResource(R.string.about_send_feedback),
                R.drawable.ic_email,
                onFeedbackClick,
            )
        }
        item(key = "bugs") {
            TvAboutListItem(
                stringResource(R.string.about_report_bugs),
                R.drawable.ic_report_bugs,
                onBugReportClick,
            )
        }
        item(key = "back") {
            TvAboutListItem(stringResource(android.R.string.ok), R.drawable.ic_back, onBackClick)
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvAboutScreenPreview() {
    CodecInfoTheme {
        Surface {
            TvAboutScreen(
                onChangelogClick = {},
                onLicensesClick = {},
                onFeedbackClick = {},
                onRateClick = {},
                onBugReportClick = {},
                onCodebergClick = {},
                onPrivacyPolicyClick = {},
                onBackClick = {},
            )
        }
    }
}
