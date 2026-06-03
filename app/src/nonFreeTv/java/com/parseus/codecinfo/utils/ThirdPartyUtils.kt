package com.parseus.codecinfo.utils

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.play.core.review.ReviewManagerFactory
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

const val RATE_SHOW_APP = true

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

fun isGooglePlayServicesAvailable(context: Context): Boolean {
    val availability = GoogleApiAvailabilityLight.getInstance()
    val resultCode = availability.isGooglePlayServicesAvailable(context)
    return resultCode == ConnectionResult.SUCCESS
}