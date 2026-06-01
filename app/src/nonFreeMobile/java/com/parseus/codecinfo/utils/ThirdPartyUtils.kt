package com.parseus.codecinfo.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.ActivityResult
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.viewmodels.AppUpdateStatus
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

const val SHOW_RATE_APP = true

private const val MAX_FLEXIBLE_UPDATE_PRIORITY = 3
private const val MIN_IMMEDIATE_UPDATE_PRIORITY = 4

private var appUpdateManager: AppUpdateManager? = null
private var updateListener: InstallStateUpdatedListener? = null
private var inAppUpdateResultLauncher: ActivityResultLauncher<IntentSenderRequest>? = null

enum class UpdateType {
    Flexible, Immediate, Unknown
}
private var appUpdateType = UpdateType.Unknown

fun createInAppUpdateResultLauncher(activity: ComponentActivity, snackbarHostState: SnackbarHostState) {
    inAppUpdateResultLauncher = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        handleAppUpdateOnActivityResult(activity, it.resultCode, snackbarHostState, activity.lifecycleScope)
    }
}

fun initializeAppRating(activity: ComponentActivity, viewModel: ThirdPartyViewModel) {
    activity.lifecycleScope.launch {
        viewModel.monitor()
        if (viewModel.shouldShow()) {
            val installSource = activity.getInstallSourceFromPackageManager()
            if (installSource == InstallSource.PlayStore) {
                val manager = ReviewManagerFactory.create(activity)
                try {
                    val request = manager.requestReviewFlow().await()
                    manager.launchReviewFlow(activity, request).await()
                    activity.settingsRepository.setAgreeShowBottomSheet(false)
                } catch (_: Exception) {}
            } else {
                viewModel.showRateAppBottomSheet()
            }
        }
    }
}

fun checkForUpdate(
    activity: Activity,
    viewModel: ThirdPartyViewModel,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope
) {
    if (activity.getInstallSourceFromPackageManager() != InstallSource.PlayStore) return

    appUpdateManager = AppUpdateManagerFactory.create(activity)
    scope.launch {
        try {
            val info = appUpdateManager?.appUpdateInfo?.await() ?: return@launch
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                if (info.updatePriority() >= MIN_IMMEDIATE_UPDATE_PRIORITY
                    && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    appUpdateType = UpdateType.Immediate
                    inAppUpdateResultLauncher?.let {
                        appUpdateManager?.startUpdateFlowForResult(info, it,
                            AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE))
                    }
                } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    && info.updatePriority() <= MAX_FLEXIBLE_UPDATE_PRIORITY) {
                    appUpdateType = UpdateType.Flexible
                    updateListener = InstallStateUpdatedListener { state ->
                        when {
                            state.installStatus() == InstallStatus.DOWNLOADING -> {
                                val bytesDownloaded = state.bytesDownloaded()
                                val totalBytesToDownload = state.totalBytesToDownload().takeIf { it > 0 } ?: bytesDownloaded
                                val currentProgress = (bytesDownloaded * 100 / totalBytesToDownload).toInt()
                                viewModel.updateAppUpdateStatus(AppUpdateStatus.Downloading(currentProgress))
                            }
                            state.installStatus() == InstallStatus.FAILED -> {
                                viewModel.updateAppUpdateStatus(AppUpdateStatus.Failed)
                            }
                            state.installStatus() == InstallStatus.CANCELED -> {
                                viewModel.updateAppUpdateStatus(AppUpdateStatus.Canceled)
                            }
                            state.installStatus() == InstallStatus.DOWNLOADED -> {
                                viewModel.updateAppUpdateStatus(AppUpdateStatus.Downloaded)
                                showSnackbarForDownloadedUpdate(activity, snackbarHostState, scope)
                            }
                        }
                    }
                    updateListener?.let { appUpdateManager?.registerListener(it) }
                    inAppUpdateResultLauncher?.let {
                        appUpdateManager?.startUpdateFlowForResult(info, it,
                            AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE))
                    }
                }
            }
        } catch (_: Exception) {}
    }
}

fun handleAppUpdateOnActivityResult(
    activity: Activity,
    resultCode: Int,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope
) {
    if (resultCode == Activity.RESULT_CANCELED) {
        updateListener?.let { appUpdateManager?.unregisterListener(it) }
    } else if (resultCode == ActivityResult.RESULT_IN_APP_UPDATE_FAILED) {
        scope.launch {
            snackbarHostState.showSnackbar(
                message = activity.getString(R.string.update_failed),
                duration = SnackbarDuration.Long
            )
        }
    }
}

fun handleAppUpdateOnResume(
    activity: Activity,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope
) {
    if (appUpdateType == UpdateType.Flexible) {
        handleFlexibleUpdateOnResume(activity, snackbarHostState, scope)
    } else if (appUpdateType == UpdateType.Immediate) {
        handleImmediateUpdateOnResume(activity)
    }
}

private fun handleFlexibleUpdateOnResume(
    activity: Activity,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope
) {
    appUpdateManager?.appUpdateInfo?.addOnSuccessListener { info ->
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            updateListener?.let { appUpdateManager?.unregisterListener(it) }
            showSnackbarForDownloadedUpdate(activity, snackbarHostState, scope)
        }
    }
}

private fun handleImmediateUpdateOnResume(activity: Activity) {
    appUpdateManager?.appUpdateInfo?.addOnSuccessListener { info ->
        if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
            appUpdateManager?.startUpdateFlow(info, activity, AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE))
        }
    }
}

private fun showSnackbarForDownloadedUpdate(
    activity: Activity,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope
) {
    scope.launch {
        val result = snackbarHostState.showSnackbar(
            message = activity.getString(R.string.update_flexible_complete),
            actionLabel = activity.getString(R.string.update_flexible_restart),
            duration = SnackbarDuration.Indefinite
        )
        if (result == SnackbarResult.ActionPerformed) {
            appUpdateManager?.completeUpdate()
        }
    }
}

fun launchStoreIntent(context: Context) {
    context.run {
        val installSource = getInstallSourceFromPackageManager()
        installSource?.let { source ->
            val marketIntent = Intent(Intent.ACTION_VIEW, source.getMarketUri(packageName))
            marketIntent.addFlags(externalAppIntentFlags)
            try {
                startActivity(marketIntent)
            } catch (_: Exception) {
                val webIntent = Intent(Intent.ACTION_VIEW, source.getWebUri(packageName))
                startActivity(webIntent)
            }
        }
    }
}

fun cleanInAppUpdateReferences() {
    updateListener?.let { appUpdateManager?.unregisterListener(it) }
    appUpdateManager = null
    updateListener = null
    inAppUpdateResultLauncher = null
}

fun isGooglePlayServicesAvailable(context: Context): Boolean {
    val availability = GoogleApiAvailabilityLight.getInstance()
    val resultCode = availability.isGooglePlayServicesAvailable(context)
    return resultCode == ConnectionResult.SUCCESS
}
