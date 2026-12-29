package com.parseus.codecinfo.ui.externalLinks

import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.tv.material3.*
import com.parseus.codecinfo.R

@Composable
fun TvFallbackWebBrowser(
    url: Uri,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var progress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<FallbackHardenedWebView?>(null) }
    var lastLoadedUrl by remember { mutableStateOf<String?>(null) }
    val targetUrl = url.toString()

    // Intercept the TV remote 'Back' button to navigate WebView history before closing.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = {
            val webView = webViewRef
            if (webView?.canGoBack() == true) {
                webView.goBack()
            } else {
                onDismissRequest()
            }
        },
    )

    Surface(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 58.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.focusRequester(focusRequester),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (isLoading) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 58.dp),
                )
            }

            AndroidView(
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 58.dp)
                        .padding(bottom = 32.dp)
                        .semantics {
                            contentDescription = targetUrl
                        },
                factory = { context ->
                    FallbackHardenedWebView(context).apply {
                        setBackgroundColor(Color.Transparent.toArgb())
                        settings.textZoom = 150 // Improved legibility for TV (10-foot UI)

                        webChromeClient =
                            object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView, newProgress: Int) {
                                    progress = newProgress / 100f
                                    if (newProgress == 100) isLoading = false
                                }
                            }

                        webViewRef = this
                        lastLoadedUrl = targetUrl
                        loadUrl(targetUrl)
                    }
                },
                update = { webView ->
                    webView.isFocusable = true
                    webView.isFocusableInTouchMode = true
                    if (lastLoadedUrl != targetUrl) {
                        lastLoadedUrl = targetUrl
                        progress = 0f
                        isLoading = true
                        webView.loadUrl(targetUrl)
                    }
                },
                onRelease = { webView ->
                    if (webViewRef === webView) {
                        webViewRef = null
                    }
                    webView.stopLoading()
                    webView.destroy()
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
