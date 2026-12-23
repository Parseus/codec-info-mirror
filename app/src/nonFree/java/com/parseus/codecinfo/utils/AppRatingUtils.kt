package com.parseus.codecinfo.utils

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
            val installSource = activity.getInstallSourceFromPackageManager()
            if (installSource == InstallSource.PlayStore) {
                launchPlayStoreReview(activity)
            } else {
                viewModel.showRateAppBottomSheet()
            }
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
