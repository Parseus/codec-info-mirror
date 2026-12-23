package com.parseus.codecinfo.utils

import android.util.Log
import android.view.Window
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import com.parseus.codecinfo.BuildConfig

@Composable
fun rememberMetricsStateHolder(): PerformanceMetricsState.Holder {
    val view = LocalView.current
    return remember(view) { PerformanceMetricsState.getHolderForHierarchy(view) }
}

@Composable
fun TrackScreenState(screenName: String) {
    if (!BuildConfig.DEBUG) return

    val metricsStateHolder = rememberMetricsStateHolder()
    DisposableEffect(metricsStateHolder, screenName) {
        metricsStateHolder.state?.putState("Screen", screenName)
        onDispose {
            metricsStateHolder.state?.removeState("Screen")
        }
    }
}

@Composable
fun TrackScrollState(scrollableState: ScrollableState, key: String) {
    if (!BuildConfig.DEBUG) return

    val metricsStateHolder = rememberMetricsStateHolder()
    LaunchedEffect(metricsStateHolder, scrollableState, key) {
        snapshotFlow { scrollableState.isScrollInProgress }
            .collect { isScrolling ->
                if (isScrolling) {
                    metricsStateHolder.state?.putState("Scrolling", key)
                } else {
                    metricsStateHolder.state?.removeState("Scrolling")
                }
            }
    }
}

fun createJankStats(window: Window): JankStats? {
    if (!BuildConfig.DEBUG) return null

    return JankStats.createAndTrack(window) { frameData ->
        if (frameData.isJank) {
            Log.v("JankStats", frameData.toString())
        }
    }
}
