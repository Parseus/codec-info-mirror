package com.parseus.codecinfo.ui.externalLinks

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.window.core.layout.WindowSizeClass
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.TooltipIconButton
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun FallbackWebBrowserDialog(
    url: Uri,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLargeDialog =
        currentWindowAdaptiveInfoV2()
            .windowSizeClass
            .isAtLeastBreakpoint(
                WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
                WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
            )

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier =
            modifier.then(
                if (isLargeDialog) {
                    Modifier.safeDrawingPadding()
                        .padding(24.dp)
                        .widthIn(max = 960.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.9f)
                } else {
                    Modifier.fillMaxSize()
                }
            ),
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = if (isLargeDialog) AlertDialogDefaults.shape else RectangleShape,
            color = MaterialTheme.colorScheme.surface,
        ) {
            var webViewRef by remember { mutableStateOf<FallbackHardenedWebView?>(null) }
            var canGoBack by remember { mutableStateOf(false) }
            var lastLoadedUrl by remember { mutableStateOf<String?>(null) }
            val targetUrl = url.toString()

            BackHandler(enabled = canGoBack) {
                webViewRef?.let { webView ->
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        canGoBack = false
                    }
                }
            }

            Column {
                TopAppBar(
                    title = {
                        Text(targetUrl, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        TooltipIconButton(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.action_close),
                            onClick = onDismissRequest,
                        )
                    },
                    windowInsets =
                        if (isLargeDialog) WindowInsets(0) else TopAppBarDefaults.windowInsets,
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                )
                AndroidView(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .then(
                                if (isLargeDialog) {
                                    Modifier
                                } else {
                                    Modifier.windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                        )
                                    )
                                }
                            ),
                    factory = { context ->
                        FallbackHardenedWebView(context).apply {
                            onNavigationStateChanged = { canGoBack = it }
                            webViewRef = this
                            lastLoadedUrl = targetUrl
                            loadUrl(targetUrl)
                        }
                    },
                    update = { webView ->
                        if (lastLoadedUrl != targetUrl) {
                            lastLoadedUrl = targetUrl
                            webView.loadUrl(targetUrl)
                        }
                    },
                    onRelease = { webView ->
                        webView.onNavigationStateChanged = null
                        if (webViewRef === webView) {
                            webViewRef = null
                        }
                        canGoBack = false
                        webView.stopLoading()
                        webView.destroy()
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FallbackWebBrowserDialogPreview() {
    CodecInfoTheme {
        FallbackWebBrowserDialog(
            url = "https://developer.android.com".toUri(),
            onDismissRequest = {},
        )
    }
}
