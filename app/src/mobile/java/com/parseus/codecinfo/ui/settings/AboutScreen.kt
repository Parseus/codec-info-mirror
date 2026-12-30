package com.parseus.codecinfo.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.MOBILE_LIBRARIES
import com.parseus.codecinfo.ui.FormFactorPreviews
import com.parseus.codecinfo.ui.ZoomableContent
import com.parseus.codecinfo.ui.LicenseDialog
import com.parseus.codecinfo.ui.TooltipIconButton
import com.parseus.codecinfo.ui.exitUntilCollapsedIfScrollableBehavior
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.filterOwnProcessTextContextMenu
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.verticalInteractiveScrollbar
import com.parseus.codecinfo.utils.SHOW_RATE_APP
import com.parseus.codecinfo.utils.sendFeedbackEmail
import com.parseus.codecinfo.viewmodels.AboutViewModel
import kotlinx.coroutines.launch

private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"
private const val PRIVACY_POLICY_PAGE =
    "https://codeberg.org/Parseus/codecinfo/src/branch/master/PrivacyPolicy.md"

@Composable
fun AboutScreen(
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onRateAppClick: () -> Unit,
    modifier: Modifier = Modifier,
    externalLinksViewModel: ExternalLinksViewModel = viewModel(),
    aboutViewModel: AboutViewModel = viewModel(),
) {
    val context = LocalContext.current
    val appVersion by aboutViewModel.appVersion.collectAsStateWithLifecycle()
    val appIcon by aboutViewModel.appIcon.collectAsStateWithLifecycle()
    val changelogText by aboutViewModel.changelogText.collectAsStateWithLifecycle()
    var isChangelogVisible by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var hasPrefetched by rememberSaveable { mutableStateOf(false) }

    if (!hasPrefetched) {
        LaunchedEffect(Unit) {
            externalLinksViewModel.setPrefetchedExternalLink(REPOSITORY_PAGE.toUri())
            externalLinksViewModel.setPrefetchedExternalLink(ISSUE_PAGE.toUri())
            hasPrefetched = true
        }
    }

    val contentScrollState = rememberScrollState()
    val headerScrollState = rememberScrollState()
    val scrollBehavior =
        exitUntilCollapsedIfScrollableBehavior(headerScrollState, contentScrollState)
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpandedWidth =
        adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
        )
    val verticalHinge = adaptiveInfo.windowPosture.separatingVerticalHingeBounds.firstOrNull()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width.toFloat()

    val onChangelogClick = remember { { isChangelogVisible = true } }
    val onLicensesClick = remember { { showLicensesDialog = true } }
    val onCodebergClick = remember {
        {
            externalLinksViewModel.setLaunchedExternalLink(REPOSITORY_PAGE.toUri())
        }
    }
    val onPrivacyPolicyClick = remember {
        {
            externalLinksViewModel.setLaunchedExternalLink(PRIVACY_POLICY_PAGE.toUri())
        }
    }
    val onReportBugsClick = remember {
        {
            externalLinksViewModel.setLaunchedExternalLink(ISSUE_PAGE.toUri())
        }
    }
    val onSendFeedbackClick =
        remember(context, snackbarHostState, coroutineScope) {
            {
                coroutineScope.launch {
                    context.sendFeedbackEmail(snackbarHostState)
                }
                Unit
            }
        }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.about_app)) },
                navigationIcon = {
                    TooltipIconButton(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBackClick,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val startInsetPx = with(density) { padding.calculateStartPadding(layoutDirection).toPx() }
        val endInsetPx = with(density) { padding.calculateEndPadding(layoutDirection).toPx() }
        val startPaneWidthPx =
            verticalHinge?.let { hinge ->
                if (layoutDirection == LayoutDirection.Rtl) {
                    windowWidthPx - startInsetPx - hinge.right
                } else {
                    hinge.left - startInsetPx
                }
            } ?: 0f
        val endPaneWidthPx =
            verticalHinge?.let { hinge ->
                if (layoutDirection == LayoutDirection.Rtl) {
                    hinge.left - endInsetPx
                } else {
                    windowWidthPx - endInsetPx - hinge.right
                }
            } ?: 0f
        val startPaneWidth = with(density) { startPaneWidthPx.coerceAtLeast(0f).toDp() }
        val endPaneWidth = with(density) { endPaneWidthPx.coerceAtLeast(0f).toDp() }
        val hingeGapWidth = with(density) { (verticalHinge?.width ?: 0f).coerceAtLeast(0f).toDp() }
        val useHingeSplit =
            verticalHinge != null && startPaneWidth >= 200.dp && endPaneWidth >= 200.dp

        if (useHingeSplit) {
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    modifier =
                        Modifier.width(startPaneWidth)
                            .fillMaxHeight()
                            .verticalInteractiveScrollbar(headerScrollState)
                            .verticalScroll(headerScrollState)
                            .padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        AppInfoHeader(appIcon)
                    }
                    appVersion?.let {
                        AboutVersionItem(it)
                    }
                }

                Spacer(modifier = Modifier.width(hingeGapWidth))

                Column(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .verticalInteractiveScrollbar(contentScrollState)
                            .verticalScroll(contentScrollState)
                            .focusRestorer()
                            .padding(start = 16.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                ) {
                    AboutMainActionsGroup(
                        onChangelogClick = onChangelogClick,
                        onLicensesClick = onLicensesClick,
                        onCodebergClick = onCodebergClick,
                        onPrivacyPolicyClick = onPrivacyPolicyClick,
                    )
                    AboutSupportSection(
                        onRateAppClick = onRateAppClick,
                        onReportBugsClick = onReportBugsClick,
                        onSendFeedbackClick = onSendFeedbackClick,
                    )
                }
            }
        } else if (isExpandedWidth) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier =
                        Modifier.widthIn(max = 1200.dp).fillMaxSize().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        modifier =
                            Modifier.weight(0.4f)
                                .fillMaxHeight()
                                .verticalInteractiveScrollbar(headerScrollState)
                                .verticalScroll(headerScrollState)
                                .padding(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            AppInfoHeader(appIcon)
                        }
                        appVersion?.let {
                            AboutVersionItem(it)
                        }
                    }

                    Column(
                        modifier =
                            Modifier.weight(0.6f)
                                .fillMaxHeight()
                                .verticalInteractiveScrollbar(contentScrollState)
                                .verticalScroll(contentScrollState)
                                .focusRestorer()
                                .padding(top = 8.dp, bottom = 16.dp),
                    ) {
                        AboutMainActionsGroup(
                            onChangelogClick = onChangelogClick,
                            onLicensesClick = onLicensesClick,
                            onCodebergClick = onCodebergClick,
                            onPrivacyPolicyClick = onPrivacyPolicyClick,
                        )
                        AboutSupportSection(
                            onRateAppClick = onRateAppClick,
                            onReportBugsClick = onReportBugsClick,
                            onSendFeedbackClick = onSendFeedbackClick,
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier.widthIn(max = 840.dp)
                            .fillMaxSize()
                            .verticalInteractiveScrollbar(contentScrollState)
                            .verticalScroll(contentScrollState)
                            .focusRestorer()
                            .padding(bottom = 16.dp),
                ) {
                    Card(
                        modifier =
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        AppInfoHeader(appIcon)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    appVersion?.let {
                        AboutVersionItem(
                            version = it,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    AboutMainActionsGroup(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onChangelogClick = onChangelogClick,
                        onLicensesClick = onLicensesClick,
                        onCodebergClick = onCodebergClick,
                        onPrivacyPolicyClick = onPrivacyPolicyClick,
                    )

                    AboutSupportSection(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onRateAppClick = onRateAppClick,
                        onReportBugsClick = onReportBugsClick,
                        onSendFeedbackClick = onSendFeedbackClick,
                    )
                }
            }
        }
    }

    if (isChangelogVisible) {
        ChangelogBottomSheet(
            changelogText = changelogText,
            onDismissRequest = { isChangelogVisible = false },
        )
    }

    if (showLicensesDialog) {
        LicenseDialog(
            libraries = MOBILE_LIBRARIES,
            onDismiss = { showLicensesDialog = false },
            onLinkClicked = { url ->
                externalLinksViewModel.setLaunchedExternalLink(url.toUri())
            },
        )
    }
}

@Composable
private fun AppInfoHeader(appIcon: ImageBitmap?) {
    val isPreview = LocalInspectionMode.current

    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        } else if (isPreview) {
            Icon(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        } else {
            Spacer(modifier = Modifier.size(64.dp))
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            Text(
                text = stringResource(R.string.copyright),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun AboutVersionItem(
    version: String,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(0, 1),
        modifier = modifier,
        supportingContent = { Text(text = version) },
        leadingContent = {
            PreferenceIcon(R.drawable.ic_info)
        },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
    ) {
        Text(text = stringResource(R.string.about_version_header))
    }
}

@Composable
private fun AboutMainActionsGroup(
    onChangelogClick: () -> Unit,
    onLicensesClick: () -> Unit,
    onCodebergClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        var itemIndex = 0
        val itemCount = 4

        AboutItem(
            index = itemIndex++,
            count = itemCount,
            iconResId = R.drawable.ic_changelog,
            title = stringResource(R.string.about_changelog),
            onClick = onChangelogClick,
        )

        AboutItem(
            index = itemIndex++,
            count = itemCount,
            iconResId = R.drawable.ic_licenses,
            title = stringResource(R.string.about_licenses),
            onClick = onLicensesClick,
        )

        AboutItem(
            index = itemIndex++,
            count = itemCount,
            iconResId = R.drawable.ic_codeberg,
            title = stringResource(R.string.about_codeberg),
            onClick = onCodebergClick,
        )

        AboutItem(
            index = itemIndex,
            count = itemCount,
            iconResId = R.drawable.ic_privacy_policy,
            title = stringResource(R.string.about_privacy_policy),
            onClick = onPrivacyPolicyClick,
        )
    }
}

@Composable
private fun AboutSupportSection(
    onRateAppClick: () -> Unit,
    onReportBugsClick: () -> Unit,
    onSendFeedbackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.about_support),
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
        )

        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            var itemIndex = 0
            val itemCount = 2 + (if (SHOW_RATE_APP) 1 else 0)

            if (SHOW_RATE_APP) {
                AboutItem(
                    index = itemIndex++,
                    count = itemCount,
                    iconResId = R.drawable.ic_rate_app,
                    title = stringResource(R.string.about_rate_app),
                    onClick = onRateAppClick,
                )
            }
            AboutItem(
                index = itemIndex++,
                count = itemCount,
                iconResId = R.drawable.ic_report_bugs,
                title = stringResource(R.string.about_report_bugs),
                onClick = onReportBugsClick,
            )
            AboutItem(
                index = itemIndex,
                count = itemCount,
                iconResId = R.drawable.ic_email,
                title = stringResource(R.string.about_send_feedback),
                onClick = onSendFeedbackClick,
            )
        }
    }
}

@Composable
private fun AboutItem(
    index: Int,
    count: Int,
    iconResId: Int,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)?,
) {
    SegmentedListItem(
        onClick = onClick ?: {},
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = if (onClick != null) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
        content = { Text(title) },
        supportingContent = subtitle?.let { { Text(text = it) } },
        leadingContent = {
            PreferenceIcon(iconResId)
        },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
    )
}

@Composable
private fun ChangelogBottomSheet(
    changelogText: AnnotatedString?,
    onDismissRequest: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val changelogScrollState = rememberScrollState()
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Expanded,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.about_changelog),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(vertical = 16.dp).semantics { heading() },
            )

            ZoomableContent { zoomModifier ->
                Box(
                    modifier =
                        zoomModifier.weight(1f, fill = false)
                            .verticalInteractiveScrollbar(changelogScrollState)
                            .verticalScroll(changelogScrollState)
                ) {
                    changelogText?.let { text ->
                        val appName = stringResource(R.string.app_name)
                        SelectionContainer(
                            modifier = Modifier.filterOwnProcessTextContextMenu(appName)
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                        ?: run {
                            val progressContentDescription =
                                stringResource(R.string.loading_changelog_content_description)
                            LoadingIndicator(
                                modifier =
                                    Modifier.align(Alignment.Center).padding(32.dp).semantics {
                                        contentDescription = progressContentDescription
                                    }
                            )
                        }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        sheetState.hide()
                        onDismissRequest()
                    }
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(android.R.string.ok))
            }
        }
    }
}

@Preview(showBackground = true, apiLevel = 36)
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Dark Mode",
    apiLevel = 36,
)
@FormFactorPreviews
@Composable
private fun AboutScreenPreview() {
    CodecInfoTheme {
        Surface {
            AboutScreen(
                snackbarHostState = SnackbarHostState(),
                onBackClick = {},
                onRateAppClick = {},
                externalLinksViewModel = viewModel<ExternalLinksViewModel>(),
                aboutViewModel = viewModel<AboutViewModel>(),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, apiLevel = 36)
@Composable
private fun AboutItemPreview() {
    CodecInfoTheme {
        AboutItem(
            index = 0,
            count = 1,
            iconResId = R.drawable.ic_launcher_foreground,
            title = "Version",
            subtitle = "3.0.0",
            onClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, apiLevel = 36)
@Composable
private fun AppInfoHeaderPreview() {
    CodecInfoTheme {
        AppInfoHeader(null)
    }
}
