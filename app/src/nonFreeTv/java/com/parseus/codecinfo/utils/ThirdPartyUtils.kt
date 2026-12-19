package com.parseus.codecinfo.utils

import androidx.activity.ComponentActivity
import com.google.android.play.core.review.ReviewManagerFactory
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import kotlinx.coroutines.tasks.await

fun initializeAppRating(activity: ComponentActivity, viewModel: AppRatingViewModel) {
    initializeAppRating(activity, viewModel) { hostActivity ->
        val manager = ReviewManagerFactory.create(hostActivity)
        try {
            val request = manager.requestReviewFlow().await()
            manager.launchReviewFlow(hostActivity, request).await()
            hostActivity.settingsRepository.setAgreeShowBottomSheet(false)
        } catch (_: Exception) {}
    }
}
