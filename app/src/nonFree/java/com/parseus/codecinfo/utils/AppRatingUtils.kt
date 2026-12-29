package com.parseus.codecinfo.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import kotlinx.coroutines.launch

const val SHOW_RATE_APP = true

fun initializeAppRating(
    activity: ComponentActivity,
    viewModel: AppRatingViewModel,
    launchPlayStoreReview: suspend (ComponentActivity) -> Unit,
) {
    activity.lifecycleScope.launch {
        viewModel.monitor()
        if (viewModel.shouldShow()) {
            val installSource = activity.getInstallSourceFromPackageManager() ?: return@launch
            if (installSource == InstallSource.PlayStore) {
                launchPlayStoreReview(activity)
            } else {
                viewModel.showRateAppBottomSheet()
            }
        }
    }
}

fun launchStoreIntent(context: Context): Boolean {
    val installSource = context.getInstallSourceFromPackageManager() ?: return false
    val marketIntent =
        Intent(Intent.ACTION_VIEW, installSource.getMarketUri(context.packageName)).apply {
            addFlags(externalAppIntentFlags)
        }
    try {
        context.startActivity(marketIntent)
        return true
    } catch (_: ActivityNotFoundException) {}

    val webIntent =
        Intent(Intent.ACTION_VIEW, installSource.getWebUri(context.packageName)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(externalAppIntentFlags)
        }
    if (context.hasRealActivityHandler(webIntent)) {
        try {
            context.startActivity(webIntent)
            return true
        } catch (_: ActivityNotFoundException) {}
    }

    return false
}
