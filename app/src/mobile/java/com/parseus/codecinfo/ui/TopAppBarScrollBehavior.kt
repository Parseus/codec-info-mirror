package com.parseus.codecinfo.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * [TopAppBarDefaults.exitUntilCollapsedScrollBehavior] that doesn't collapse the app bar if the
 * content of [scrollableState] already fits on the screen.
 */
@Composable
fun exitUntilCollapsedIfScrollableBehavior(
    scrollableState: ScrollableState
): TopAppBarScrollBehavior {
    val topAppBarState = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = topAppBarState,
        canScroll =
            remember(topAppBarState, scrollableState) {
                {
                    // Always let a collapsed app bar expand back, as the content may start to fit
                    // only after collapsing it.
                    scrollableState.canScrollForward ||
                        scrollableState.canScrollBackward ||
                        topAppBarState.heightOffset < 0f
                }
            },
    )
}
