package com.parseus.codecinfo.utils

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
import androidx.annotation.RequiresApi
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsCallback
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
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
            fun from(value: Int) = entries.first { it.value == value }
        }
    }

    private var customTabsClient: CustomTabsClient? = null
    private var customTabsConnection: CustomTabsServiceConnection? = null
    private var customTabsSession: CustomTabsSession? = null
    private var customTabsBindJob: Job? = null
    @Volatile
    private var cachedPackageName: String? = null
    @Volatile
    private var hasResolvedPackageName = false

    private val session: CustomTabsSession?
        get() {
            if (customTabsClient == null) {
                customTabsSession = null
            } else if (customTabsSession == null) {
                customTabsSession = customTabsClient!!.newSession(CustomTabsCallback())
            }
            return customTabsSession
        }

    init {
        lifecycle.addObserver(this)
    }

    @Suppress("DEPRECATION")
    private fun getPackageNameToUse(context: Context): String? {
        val pm = context.packageManager

        val activityIntent = Intent(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            data = Uri.fromParts("https", "", null)
        }

        val supportedPackages = mutableListOf<String>()
        pm.queryIntentActivities(activityIntent).sortedByDescending { it.preferredOrder }.forEach { info ->
            val serviceIntent = Intent().apply {
                action = CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION
                `package` = info.activityInfo.packageName
            }

            val services = if (Build.VERSION.SDK_INT >= 33) {
                pm.resolveService(serviceIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                pm.resolveService(serviceIntent, 0)
            }
            if (services != null) {
                supportedPackages.add(info.activityInfo.packageName)
            }
        }

        return supportedPackages.firstOrNull()
    }

    override fun onStop(owner: LifecycleOwner) {
        customTabsBindJob?.cancel()
        customTabsBindJob = null
        customTabsConnection?.let {
            appContext.unbindService(it)
            customTabsClient = null
            customTabsConnection = null
            customTabsSession = null
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (customTabsClient != null || customTabsConnection != null || customTabsBindJob?.isActive == true) return

        customTabsBindJob = owner.lifecycleScope.launch {
            val packageName = if (hasResolvedPackageName) {
                cachedPackageName
            } else {
                withContext(Dispatchers.IO) {
                    getPackageNameToUse(appContext)
                }.also {
                    cachedPackageName = it
                    hasResolvedPackageName = true
                }
            } ?: return@launch

            if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch

            val connection = object : CustomTabsServiceConnection() {
                override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
                    customTabsClient = client.also { it.warmup(0L) }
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
        owner.lifecycle.removeObserver(this)
    }

    fun prefetchUrl(uri: Uri) {
        session?.mayLaunchUrl(uri, null, null)
    }

    fun launchInBrowser(
        context: Context,
        uri: Uri,
        snackbarHostState: SnackbarHostState,
        @ColorInt toolbarColorLight: Int,
        @ColorInt toolbarColorDark: Int,
        onLaunchFallbackWebBrowserDialog: (Uri) -> Unit
    ) {
        val nativeAppLaunched = if (Build.VERSION.SDK_INT >= 30) {
            launchNativeApi30(context, uri)
        } else {
            launchNative(context, uri)
        }

        if (!nativeAppLaunched) {
            val settings = appContext.settingsRepository.getSettingsSync()
            var openInMethod = OpenInMethod.from(settings.openExternalLinks.toInt())
            if (openInMethod == OpenInMethod.WebView && uri.toString().contains("developer.android.com")) {
                // Android documentation doesn't load in WebView for some reason, so load it externally.
                openInMethod = OpenInMethod.ExternalBrowser
            }
            when (openInMethod) {
                OpenInMethod.CustomTabs -> {
                    val customTabOpened = launchInCustomTabs(context, uri,
                        toolbarColorLight, toolbarColorDark)
                    if (!customTabOpened) {
                        showErrorSnackbar(context, snackbarHostState)
                    }
                }
                OpenInMethod.ExternalBrowser -> {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        intent.addFlags(externalAppIntentFlags)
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

    private fun launchInCustomTabs(
        context: Context,
        uri: Uri,
        @ColorInt toolbarColorLight: Int,
        @ColorInt toolbarColorDark: Int
    ): Boolean {
        val lightColorSchemeParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColorLight).build()
        val darkColorSchemeParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColorDark).build()

        val customTabsIntent = CustomTabsIntent.Builder(session)
            .setShowTitle(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_ON)
            .setToolbarCornerRadiusDp(16)   // max value allowed by the API
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_SYSTEM)
            .setDefaultColorSchemeParams(lightColorSchemeParams)
            .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_DARK, darkColorSchemeParams)
            .setStartAnimations(context, R.anim.slide_in_right, R.anim.stay_still)
            .setExitAnimations(context, R.anim.stay_still, R.anim.slide_out_right)
            .apply {
                val isLargeScreen = context.resources.configuration.smallestScreenWidthDp >= 600
                if (isLargeScreen) {
                    setInitialActivityWidthPx((context.resources.displayMetrics.widthPixels * 0.4).toInt())
                    setActivitySideSheetPosition(CustomTabsIntent.ACTIVITY_SIDE_SHEET_POSITION_END)
                    setActivitySideSheetDecorationType(CustomTabsIntent.ACTIVITY_SIDE_SHEET_DECORATION_TYPE_DIVIDER)
                } else {
                    setInitialActivityHeightPx((context.resources.displayMetrics.heightPixels * 0.7).toInt(),
                        CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
                }
            }.build()
        customTabsIntent.intent.putExtra(Browser.EXTRA_HEADERS, Bundle().apply {
            putString("Permissions-Policy", HARDENED_FEATURE_POLICY)
            putString("X-Content-Type-Options", "nosniff")
        })
        return try {
            customTabsIntent.launchUrl(context, uri)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    @RequiresApi(30)
    private fun launchNativeApi30(context: Context, uri: Uri): Boolean {
        val nativeAppIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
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
        val browserActivityIntent = Intent(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            data = Uri.fromParts("https", "", null)
        }
        val genericResolvedList = pm.queryIntentActivities(browserActivityIntent)
            .map { it.activityInfo.packageName }.toSet()

        // Get all apps that resolve the specific URL.
        val specializedActivityIntent = Intent(Intent.ACTION_VIEW, uri)
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val specializedResolvedList = pm.queryIntentActivities(specializedActivityIntent)
            .map { it.activityInfo.packageName }.toMutableSet()

        // Keep only the URLs that resolve the specific, but not the generic URLs.
        specializedResolvedList.removeAll(genericResolvedList)

        // If the list is empty, no native app handlers were found.
        if (specializedResolvedList.isEmpty()) {
            return false
        }

        // We found native handlers. Launch the Intent.
        specializedActivityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(specializedActivityIntent)

        return true
    }

    @Suppress("DEPRECATION")
    private fun PackageManager.queryIntentActivities(intent: Intent) : List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= 33) {
            queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            queryIntentActivities(intent, 0)
        }
    }

}