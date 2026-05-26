package com.parseus.codecinfo.ui.fragments

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.VARIANT_LIBRARIES
import com.parseus.codecinfo.ui.LicenseDialog
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"

class AboutFragment : Fragment() {

    private val externalLinksViewModel: ExternalLinksViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    AboutScreen(
                        onCodebergClick = { goToAppsCodebergPage() },
                        onRateAppClick = { activity?.let { launchStoreIntent(it) } },
                        onReportBugsClick = { goToIssuePage() },
                        onSendFeedbackClick = { sendFeedbackEmail() },
                        externalLinksViewModel = externalLinksViewModel
                    )
                }
            }
        }
    }

    private fun goToAppsCodebergPage() {
        if (isAdded) {
            externalLinksViewModel.launchExternalLink.value = REPOSITORY_PAGE.toUri()
        }
    }

    private fun goToIssuePage() {
        if (isAdded) {
            externalLinksViewModel.launchExternalLink.value = ISSUE_PAGE.toUri()
        }
    }
}

@Composable
private fun AboutScreen(
    onCodebergClick: () -> Unit,
    onRateAppClick: () -> Unit,
    onReportBugsClick: () -> Unit,
    onSendFeedbackClick: () -> Unit,
    externalLinksViewModel: ExternalLinksViewModel
) {
    val context = LocalContext.current
    val appVersion = remember { context.getAppVersionString() }
    var isChangelogVisible by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    // Prefetch links
    LaunchedEffect(Unit) {
        externalLinksViewModel.prefetchExternalLink.value = REPOSITORY_PAGE.toUri()
        externalLinksViewModel.prefetchExternalLink.value = ISSUE_PAGE.toUri()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)) {
            Column {
                AppInfoHeader()

                appVersion?.let {
                    val versionContentDescription = stringResource(R.string.about_version_content_description, it)
                    AboutItem(
                        modifier = Modifier.semantics {
                            contentDescription = versionContentDescription
                        },
                        iconRes = R.drawable.ic_info,
                        title = stringResource(R.string.about_version_header),
                        subtitle = it,
                        onClick = null
                    )
                }

                AboutItem(
                    iconRes = R.drawable.ic_changelog,
                    title = stringResource(R.string.about_changelog),
                    onClick = { isChangelogVisible = true }
                )
                AboutItem(
                    iconRes = R.drawable.ic_licenses,
                    title = stringResource(R.string.about_licenses),
                    onClick = { showLicensesDialog = true }
                )
                AboutItem(
                    iconRes = R.drawable.ic_codeberg,
                    title = stringResource(R.string.about_codeberg),
                    onClick = onCodebergClick)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = stringResource(R.string.about_support),
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleSmall
                )

                if (SHOW_RATE_APP) {
                    AboutItem(
                        iconRes = R.drawable.ic_rate_app,
                        title = stringResource(R.string.about_rate_app),
                        onClick = onRateAppClick
                    )
                }
                AboutItem(
                    iconRes = R.drawable.ic_report_bugs,
                    title = stringResource(R.string.about_report_bugs),
                    onClick = onReportBugsClick
                )
                AboutItem(
                    iconRes = R.drawable.ic_email,
                    title = stringResource(R.string.about_send_feedback),
                    onClick = onSendFeedbackClick
                )
            }
        }
    }

    if (isChangelogVisible) {
        ChangelogBottomSheet(onDismissRequest = { isChangelogVisible = false })
    }

    if (showLicensesDialog) {
        LicenseDialog(
            libraries = VARIANT_LIBRARIES,
            onDismiss = { showLicensesDialog = false },
            onLinkClicked = { url ->
                externalLinksViewModel.launchExternalLink.value = url.toUri()
            },
            onPrefetchUrl = { url ->
                externalLinksViewModel.prefetchExternalLink.value = url.toUri()
            }
        )
    }
}

@Composable
private fun AppInfoHeader() {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val appIcon by produceState<Bitmap?>(initialValue = null) {
        if (!isPreview) {
            value = withContext(Dispatchers.IO) {
                try {
                    context.packageManager.getApplicationIcon(context.packageName).toBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(64.dp)
            )
        } else if (isPreview) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            Spacer(modifier = Modifier.size(64.dp))
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.copyright),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun AboutItem(
    modifier: Modifier = Modifier,
    iconRes: Int,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(
                if (onClick != null) Modifier.clickable(
                    enabled = enabled,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = if (enabled) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f)
        )
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ChangelogBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    val changelogText by produceState<AnnotatedString?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            try {
                val html = context.assets.open("changelog.html").source().buffer().use { it.readUtf8() }
                AnnotatedString.fromHtml(html)
            } catch (_: Exception) {
                AnnotatedString("Error loading changelog")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets.navigationBars }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.about_changelog),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                changelogText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } ?: run {
                    val progressContentDescription = stringResource(R.string.loading_changelog_content_description)
                    LoadingIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp)
                            .semantics {
                                contentDescription = progressContentDescription
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDismissRequest,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(android.R.string.ok))
            }
        }
    }
}

@Preview(showBackground = true, apiLevel = 36)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode", apiLevel = 36)
@Composable
private fun AboutScreenPreview() {
    CodecInfoTheme {
        Surface {
            AboutScreen(
                onCodebergClick = {},
                onRateAppClick = {},
                onReportBugsClick = {},
                onSendFeedbackClick = {},
                externalLinksViewModel = ExternalLinksViewModel()
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, apiLevel = 36)
@Composable
private fun AboutItemPreview() {
    CodecInfoTheme {
        AboutItem(
            iconRes = R.drawable.ic_info,
            title = "Version",
            subtitle = "3.0.0",
            onClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, apiLevel = 36)
@Composable
private fun AppInfoHeaderPreview() {
    CodecInfoTheme {
        AppInfoHeader()
    }
}