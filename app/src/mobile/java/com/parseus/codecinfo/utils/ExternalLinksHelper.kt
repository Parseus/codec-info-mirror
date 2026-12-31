package com.parseus.codecinfo.utils

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Browser
import androidx.activity.ComponentActivity
import androidx.annotation.ColorInt
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.browser.customtabs.ExperimentalPrefetch
import androidx.browser.customtabs.PrefetchOptions
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.WindowMetricsCalculator
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExternalLinksHelper(context: Context, lifecycle: Lifecycle) : DefaultLifecycleObserver {

    private val appContext = context.applicationContext

    private enum class OpenInMethod(val value: Int) {
        CustomTabs(0),
        ExternalBrowser(1),
        WebView(2);

        companion object {
            fun from(value: Int?) = entries.firstOrNull { it.value == value } ?: CustomTabs
        }
    }

    private var customTabsClient: CustomTabsClient? = null
    private var customTabsConnection: CustomTabsServiceConnection? = null
    private var customTabsSession: CustomTabsSession? = null
    private var pendingSession: CustomTabsSession.PendingSession? = null
    private var customTabsBindJob: Job? = null
    private var activeOwner: LifecycleOwner? = null
    private val pendingPrefetchUris = ArrayDeque<Uri>()
    @Volatile private var cachedPackageName: String? = null
    @Volatile private var hasResolvedPackageName = false
    @Volatile private var isEphemeralBrowsingSupported = false

    private val session: CustomTabsSession?
        get() {
            if (customTabsClient == null) {
                customTabsSession = null
            } else if (customTabsSession == null) {
                customTabsSession = customTabsClient?.newSession(null)
            }
            return customTabsSession
        }

    init {
        lifecycle.addObserver(this)
    }

    private fun getPackageNameToUse(context: Context): String? {
        CustomTabsClient.getPackageName(context, null)?.let {
            return it
        }

        val activityIntent =
            Intent(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                data = Uri.fromParts("https", "", null)
            }

        val fallbackPackages =
            context.packageManager
                .queryIntentActivities(activityIntent)
                .sortedByDescending { it.preferredOrder }
                .map { it.activityInfo.packageName }
                .distinct()

        return CustomTabsClient.getPackageName(context, fallbackPackages, true)
    }

    override fun onStop(owner: LifecycleOwner) {
        activeOwner = null
        pendingPrefetchUris.clear()
        customTabsBindJob?.cancel()
        customTabsBindJob = null
        customTabsConnection?.let {
            try {
                appContext.unbindService(it)
            } catch (_: Exception) {}
            customTabsClient = null
            customTabsConnection = null
            customTabsSession = null
            pendingSession = null
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        activeOwner = owner
    }

    private fun isCustomTabsEnabled(): Boolean {
        val openInMethod =
            appContext.settingsRepository.getSettingsSync().openExternalLinks.toIntOrNull()
        return openInMethod == null || openInMethod == OpenInMethod.CustomTabs.value
    }

    private fun ensureBound() {
        val owner = activeOwner ?: return
        if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        if (!isCustomTabsEnabled()) return
        if (
            customTabsClient != null ||
                customTabsConnection != null ||
                customTabsBindJob?.isActive == true
        )
            return

        customTabsBindJob =
            owner.lifecycleScope.launch {
                val packageName =
                    if (hasResolvedPackageName) {
                        cachedPackageName
                    } else {
                        withContext(Dispatchers.IO) {
                                getPackageNameToUse(appContext)?.also { resolvedPackage ->
                                    isEphemeralBrowsingSupported =
                                        CustomTabsClient.isEphemeralBrowsingSupported(
                                            appContext,
                                            resolvedPackage,
                                        )
                                }
                            }
                            .also {
                                cachedPackageName = it
                                hasResolvedPackageName = true
                            }
                    } ?: return@launch

                if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch

                val connection =
                    object : CustomTabsServiceConnection() {
                        override fun onCustomTabsServiceConnected(
                            name: ComponentName,
                            client: CustomTabsClient,
                        ) {
                            customTabsClient = client.also { it.warmup(0L) }
                            pendingSession?.let { pending ->
                                customTabsSession = client.attachSession(pending)
                                pendingSession = null
                            }
                            while (pendingPrefetchUris.isNotEmpty()) {
                                performPrefetch(pendingPrefetchUris.removeFirst())
                            }
                        }

                        override fun onServiceDisconnected(name: ComponentName) {
                            customTabsClient = null
                            customTabsSession = null
                        }
                    }
                customTabsConnection = connection
                if (!CustomTabsClient.bindCustomTabsService(appContext, packageName, connection)) {
                    customTabsConnection = null
                }
            }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        activeOwner = null
        pendingPrefetchUris.clear()
        owner.lifecycle.removeObserver(this)
    }

    fun prefetchUrl(uri: Uri) {
        if (!isCustomTabsEnabled()) return
        if (session != null) {
            performPrefetch(uri)
        } else {
            if (uri !in pendingPrefetchUris) {
                if (pendingPrefetchUris.size >= MAX_PENDING_PREFETCH_URIS) {
                    pendingPrefetchUris.removeFirst()
                }
                pendingPrefetchUris.addLast(uri)
            }
            ensureBound()
        }
    }

    @OptIn(ExperimentalPrefetch::class)
    private fun performPrefetch(uri: Uri) {
        val currentSession = session ?: return
        val options = PrefetchOptions.Builder().setRequiresAnonymousIpWhenCrossOrigin(true).build()
        currentSession.prefetch(uri, options)
        currentSession.mayLaunchUrl(uri, null, null)
    }

    fun launchInBrowser(
        context: Context,
        uri: Uri,
        snackbarHostState: SnackbarHostState,
        @ColorInt toolbarColor: Int,
        isDarkTheme: Boolean,
        onLaunchFallbackWebBrowserDialog: (Uri) -> Unit,
    ) {
        val nativeAppLaunched =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                launchNativeApi30(context, uri)
            } else {
                launchNative(context, uri)
            }

        if (!nativeAppLaunched) {
            val settings = appContext.settingsRepository.getSettingsSync()
            var openInMethod = OpenInMethod.from(settings.openExternalLinks.toIntOrNull())
            if (
                openInMethod == OpenInMethod.WebView &&
                    uri.toString().contains("developer.android.com")
            ) {
                // Android documentation doesn't load in WebView for some reason, so load it
                // externally.
                openInMethod = OpenInMethod.ExternalBrowser
            }
            when (openInMethod) {
                OpenInMethod.CustomTabs -> {
                    val customTabOpened =
                        launchInCustomTabs(
                            context,
                            uri,
                            toolbarColor,
                            isDarkTheme,
                        )
                    if (!customTabOpened) {
                        showErrorSnackbar(context, snackbarHostState)
                    }
                }
                OpenInMethod.ExternalBrowser -> {
                    try {
                        val intent =
                            CustomTabsIntent.setAlwaysUseBrowserUI(Intent(Intent.ACTION_VIEW, uri))
                                .apply {
                                    addFlags(externalAppIntentFlags)
                                    applyAdjacentIfMultiWindow(context, includeNewTask = true)
                                }
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        showErrorSnackbar(context, snackbarHostState)
                    }
                }
                OpenInMethod.WebView -> {
                    if (context.packageManager.hasSystemFeature("android.software.webview")) {
                        onLaunchFallbackWebBrowserDialog(uri)
                    } else {
                        showErrorSnackbar(context, snackbarHostState)
                    }
                }
            }
        }
    }

    private fun showErrorSnackbar(context: Context, snackbarHostState: SnackbarHostState) {
        (context.getActivity() as? ComponentActivity)?.lifecycleScope?.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.no_apps_for_action))
        }
    }

    // androidx.browser 1.10.0 incorrectly annotates setActivitySideSheetRoundedCornersPosition
    // with @ActivitySideSheetDecorationType instead of @ActivitySideSheetRoundedCornersPosition.
    @SuppressLint("WrongConstant")
    private fun launchInCustomTabs(
        context: Context,
        uri: Uri,
        @ColorInt toolbarColor: Int,
        isDarkTheme: Boolean,
    ): Boolean {
        val colorSchemeParams =
            CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .setNavigationBarColor(toolbarColor)
                .build()
        val colorScheme =
            if (isDarkTheme) {
                CustomTabsIntent.COLOR_SCHEME_DARK
            } else {
                CustomTabsIntent.COLOR_SCHEME_LIGHT
            }

        val windowBounds =
            WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(context).bounds
        val initialHeightPx = (windowBounds.height() * 0.7f).toInt().coerceAtLeast(1)
        val initialWidthPx = (windowBounds.width() * 0.4f).toInt().coerceAtLeast(1)

        val currentSession = session
        val builder =
            if (currentSession != null) {
                CustomTabsIntent.Builder(currentSession)
            } else {
                ensureBound()
                val newPending =
                    pendingSession
                        ?: CustomTabsClient.newPendingSession(
                                appContext,
                                null,
                                CUSTOM_TABS_SESSION_ID,
                            )
                            .also { pendingSession = it }
                CustomTabsIntent.Builder().setPendingSession(newPending)
            }

        val customTabsIntent =
            builder
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .setOpenInBrowserButtonState(CustomTabsIntent.OPEN_IN_BROWSER_STATE_ON)
                .setSendToExternalDefaultHandlerEnabled(true)
                .setToolbarCornerRadiusDp(16) // max value allowed by the API
                .setColorScheme(colorScheme)
                .setDefaultColorSchemeParams(colorSchemeParams)
                .setInitialActivityHeightPx(
                    initialHeightPx,
                    CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE,
                )
                .setInitialActivityWidthPx(initialWidthPx)
                .setActivitySideSheetBreakpointDp(600)
                .setActivitySideSheetPosition(CustomTabsIntent.ACTIVITY_SIDE_SHEET_POSITION_END)
                .setActivitySideSheetDecorationType(
                    CustomTabsIntent.ACTIVITY_SIDE_SHEET_DECORATION_TYPE_DIVIDER
                )
                .setActivitySideSheetRoundedCornersPosition(
                    CustomTabsIntent.ACTIVITY_SIDE_SHEET_ROUNDED_CORNERS_POSITION_TOP
                )
                .setActivitySideSheetMaximizationEnabled(true)
                .setBackgroundInteractionEnabled(true)
                .apply {
                    if (isEphemeralBrowsingSupported) {
                        setEphemeralBrowsingEnabled(true)
                    }
                }
                .build()

        if (currentSession == null) {
            cachedPackageName?.let { customTabsIntent.intent.setPackage(it) }
        }
        context.getPerAppLanguageTag()?.let { languageTag ->
            customTabsIntent.intent.putExtra(
                Browser.EXTRA_HEADERS,
                Bundle(1).apply { putString("Accept-Language", languageTag) },
            )
        }

        return try {
            customTabsIntent.launchUrl(context, uri)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun launchNativeApi30(context: Context, uri: Uri): Boolean {
        val nativeAppIntent =
            Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
                applyAdjacentIfMultiWindow(context)
            }

        return try {
            context.startActivity(nativeAppIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun launchNative(context: Context, uri: Uri): Boolean {
        val pm = context.packageManager

        // Get all apps that resolve a generic URL.
        val browserActivityIntent =
            Intent(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                data = Uri.fromParts("https", "", null)
            }
        val genericResolvedList =
            pm.queryIntentActivities(browserActivityIntent)
                .map { it.activityInfo.packageName }
                .toSet()

        // Get all apps that resolve the specific URL.
        val specializedActivityIntent =
            Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        val specializedResolvedList =
            pm.queryIntentActivities(specializedActivityIntent)
                .map { it.activityInfo.packageName }
                .toMutableSet()

        // Keep only the URLs that resolve the specific, but not the generic URLs.
        specializedResolvedList.removeAll(genericResolvedList)

        // If the list is empty, no native app handlers were found.
        if (specializedResolvedList.isEmpty()) {
            return false
        }

        // We found native handlers. Launch the Intent.
        specializedActivityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        specializedActivityIntent.applyAdjacentIfMultiWindow(context)
        return try {
            context.startActivity(specializedActivityIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun Intent.applyAdjacentIfMultiWindow(
        context: Context,
        includeNewTask: Boolean = false,
    ) {
        if (context.getActivity()?.isInMultiWindowMode == true) {
            addFlags(
                if (includeNewTask) {
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
                } else {
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
                }
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun PackageManager.queryIntentActivities(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            queryIntentActivities(intent, 0)
        }
    }

    companion object {
        private const val CUSTOM_TABS_SESSION_ID = 1
        private const val MAX_PENDING_PREFETCH_URIS = 8
    }
}
