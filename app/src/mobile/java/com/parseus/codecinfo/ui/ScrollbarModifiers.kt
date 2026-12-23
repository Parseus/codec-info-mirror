package com.parseus.codecinfo.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.interactiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun Modifier.verticalInteractiveScrollbar(state: LazyListState): Modifier {
    val scrollIndicatorState = state.scrollIndicatorState ?: return this
    val coroutineScope = rememberCoroutineScope()
    val scrollToFraction: (Float) -> Unit = { positionFraction ->
        val maxScrollOffset = scrollIndicatorState.contentSize - scrollIndicatorState.viewportSize
        if (maxScrollOffset > 0) {
            val targetPx = positionFraction * maxScrollOffset
            val deltaPx = targetPx - scrollIndicatorState.scrollOffset
            coroutineScope.launch { state.scrollBy(deltaPx) }
        }
    }
    return this.interactiveScrollbar(
        state = scrollIndicatorState,
        orientation = Orientation.Vertical,
        onThumbDrag = scrollToFraction,
        onTrackPress = scrollToFraction,
    )
}

@Composable
fun Modifier.verticalInteractiveScrollbar(state: LazyStaggeredGridState): Modifier {
    val scrollIndicatorState = state.scrollIndicatorState ?: return this
    val coroutineScope = rememberCoroutineScope()
    val scrollToFraction: (Float) -> Unit = { positionFraction ->
        val maxScrollOffset = scrollIndicatorState.contentSize - scrollIndicatorState.viewportSize
        if (maxScrollOffset > 0) {
            val targetPx = positionFraction * maxScrollOffset
            val deltaPx = targetPx - scrollIndicatorState.scrollOffset
            coroutineScope.launch { state.scrollBy(deltaPx) }
        }
    }
    return this.interactiveScrollbar(
        state = scrollIndicatorState,
        orientation = Orientation.Vertical,
        onThumbDrag = scrollToFraction,
        onTrackPress = scrollToFraction,
    )
}

@Composable
fun Modifier.verticalInteractiveScrollbar(state: ScrollState): Modifier {
    val scrollIndicatorState = state.scrollIndicatorState ?: return this
    val coroutineScope = rememberCoroutineScope()
    val scrollToFraction: (Float) -> Unit = { positionFraction ->
        val maxScrollOffset = scrollIndicatorState.contentSize - scrollIndicatorState.viewportSize
        if (maxScrollOffset > 0) {
            val targetPx = (positionFraction * maxScrollOffset).roundToInt()
            coroutineScope.launch { state.scrollTo(targetPx) }
        }
    }
    return this.interactiveScrollbar(
        state = scrollIndicatorState,
        orientation = Orientation.Vertical,
        onThumbDrag = scrollToFraction,
        onTrackPress = scrollToFraction,
    )
}
