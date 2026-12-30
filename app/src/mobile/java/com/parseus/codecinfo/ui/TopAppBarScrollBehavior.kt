package com.parseus.codecinfo.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * [TopAppBarDefaults.exitUntilCollapsedScrollBehavior] that doesn't collapse the app bar if none of
 * [scrollableStates] can scroll.
 */
@Composable
fun exitUntilCollapsedIfScrollableBehavior(
    vararg scrollableStates: ScrollableState
): TopAppBarScrollBehavior {
    val topAppBarState = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = topAppBarState,
        canScroll =
            remember(topAppBarState, *scrollableStates) {
                {
                    // Always let a collapsed app bar expand back, as the content may start to fit
                    // only after collapsing it.
                    scrollableStates.any { it.canScrollForward || it.canScrollBackward } ||
                        topAppBarState.heightOffset < 0f
                }
            },
    )
}
