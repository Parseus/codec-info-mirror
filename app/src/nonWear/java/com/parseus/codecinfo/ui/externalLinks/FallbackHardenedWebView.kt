package com.parseus.codecinfo.ui.externalLinks

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Parcel
import android.os.Parcelable
import android.util.AttributeSet
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.parseus.codecinfo.utils.HARDENED_FEATURE_POLICY
import com.parseus.codecinfo.utils.hasRealActivityHandler
import com.parseus.codecinfo.utils.isHttpWebUri
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

@SuppressLint("SetJavaScriptEnabled")
class FallbackHardenedWebView : HardenedWebView {

    constructor(context: Context) : super(context)

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    constructor(
        context: Context,
        attrs: AttributeSet?,
        defStyleAttr: Int,
    ) : super(context, attrs, defStyleAttr)

    var allowedHosts: List<String> = DEFAULT_ALLOWED_HOSTS
    var onNavigationStateChanged: ((Boolean) -> Unit)? = null

    // WebSettings should only be accessed on the UI thread, while requests are intercepted on a
    // background one.
    private val userAgent: String

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        settings.run {
            javaScriptEnabled = true

            builtInZoomControls = true
            displayZoomControls = false
        }
        userAgent = settings.userAgentString
        webViewClient = HardenedUrlLoadingWebClient()
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state is SavedState) {
            super.onRestoreInstanceState(state.superState)
            allowedHosts = state.allowedHosts
        } else {
            super.onRestoreInstanceState(state)
        }
    }

    override fun onSaveInstanceState(): Parcelable? {
        return super.onSaveInstanceState()?.let {
            SavedState(it).also { state -> state.allowedHosts = allowedHosts }
        }
    }

    private fun isAllowed(uri: Uri): Boolean {
        if (uri.scheme != "https") return false
        val host = uri.host ?: return false
        // Mirrors includeSubdomains="true" from the network security config.
        return allowedHosts.any { host.equals(it, true) || host.endsWith(".$it", true) }
    }

    private fun openExternally(context: Context, uri: Uri) {
        if (!isHttpWebUri(uri)) return
        val intent =
            Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (!context.hasRealActivityHandler(intent)) return
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {}
    }

    private inner class HardenedUrlLoadingWebClient : WebViewClient() {

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            super.doUpdateVisitedHistory(view, url, isReload)
            onNavigationStateChanged?.invoke(view.canGoBack())
        }

        override fun onPageFinished(view: WebView, url: String?) {
            super.onPageFinished(view, url)
            onNavigationStateChanged?.invoke(view.canGoBack())
        }

        // Called for link clicks and server-side redirects of the main frame.
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (isAllowed(request.url)) {
                return false
            }

            Log.w(TAG, "Blocked navigation: ${request.url}")
            // Only hand off user-initiated navigations, so scripts and redirects can't launch other
            // apps.
            if (request.hasGesture() && !request.isRedirect) {
                openExternally(view.context, request.url)
            }
            return true
        }

        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? {
            // Subresources are loaded normally; only the documents shown to the user are
            // restricted.
            if (!request.isForMainFrame) {
                return null
            }

            if (!isAllowed(request.url)) {
                Log.w(TAG, "Blocked request: ${request.url}")
                return blockedResponse()
            }

            if ("GET" != request.method) {
                return null
            }

            return fetchWithHardenedHeaders(request)
        }
    }

    private fun blockedResponse() =
        WebResourceResponse(
            "text/plain",
            "utf-8",
            403,
            "Forbidden",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0)),
        )

    /**
     * Fetches an HTML document of an allowed host and adds restrictive headers to the response.
     * Anything else (redirects, errors, non-HTML content) is left for WebView to load by returning
     * null, so redirects still go through [HardenedUrlLoadingWebClient.shouldOverrideUrlLoading].
     */
    private fun fetchWithHardenedHeaders(request: WebResourceRequest): WebResourceResponse? {
        val connection =
            try {
                URL(request.url.toString()).openConnection() as HttpURLConnection
            } catch (_: Exception) {
                return null
            }

        return try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            request.requestHeaders.forEach { (name, value) ->
                // Let HttpURLConnection negotiate compression, so it can transparently decode the
                // body.
                if (!name.equals("Accept-Encoding", true)) {
                    connection.setRequestProperty(name, value)
                }
            }
            connection.setRequestProperty("User-Agent", userAgent)

            val statusCode = connection.responseCode
            val contentType = connection.contentType
            if (
                statusCode !in 200..299 ||
                    contentType == null ||
                    !contentType.startsWith("text/html", true)
            ) {
                connection.disconnect()
                return null
            }

            val charset =
                contentType
                    .split(';')
                    .map { it.trim() }
                    .firstOrNull { it.startsWith("charset=", true) }
                    ?.substringAfter('=')
                    ?.trim('"') ?: "utf-8"

            val responseHeaders = buildMap {
                connection.headerFields.forEach { (name, values) ->
                    if (name != null && name.lowercase() !in EXCLUDED_RESPONSE_HEADERS) {
                        put(name, values.joinToString(", "))
                    }
                }
                put("Permissions-Policy", HARDENED_FEATURE_POLICY)
                put("X-Content-Type-Options", "nosniff")
            }

            WebResourceResponse(
                "text/html",
                charset,
                statusCode,
                connection.responseMessage?.takeIf { it.isNotBlank() } ?: "OK",
                responseHeaders,
                connection.inputStream,
            )
        } catch (_: Exception) {
            connection.disconnect()
            null
        }
    }

    private class SavedState : BaseSavedState {
        var allowedHosts: List<String> = DEFAULT_ALLOWED_HOSTS

        constructor(source: Parcel) : super(source) {
            allowedHosts = source.createStringArrayList() ?: emptyList()
        }

        constructor(superState: Parcelable) : super(superState)

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeStringList(allowedHosts)
        }

        companion object {
            @JvmField
            val CREATOR =
                object : Parcelable.Creator<SavedState> {
                    override fun createFromParcel(source: Parcel): SavedState {
                        return SavedState(source)
                    }

                    override fun newArray(size: Int): Array<SavedState?> {
                        return arrayOfNulls(size)
                    }
                }
        }
    }

    private companion object {
        const val TAG = "HardenedWebView"
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000

        val DEFAULT_ALLOWED_HOSTS =
            listOf(
                "developer.android.com",
                "github.com",
                "codeberg.org",
                "nayuki.io",
                "issues.chromium.org",
                "android.googlesource.com",
                "apache.org",
                "openfontlicense.org",
            )

        // Body-related headers no longer match the decoded stream, and cookies are disabled anyway.
        val EXCLUDED_RESPONSE_HEADERS =
            setOf(
                "content-type",
                "content-length",
                "content-encoding",
                "transfer-encoding",
                "connection",
                "set-cookie",
            )
    }
}
