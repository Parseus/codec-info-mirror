package com.parseus.codecinfo.ui

import android.os.Build
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.focusable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.motionEventSpy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlin.math.pow

@Composable
internal fun ZoomableContent(content: @Composable (Modifier) -> Unit) {
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val modifier =
        Modifier.onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed ||
                    event.isAltPressed || event.isMetaPressed
                ) return@onPreviewKeyEvent false

                zoom =
                    when (event.key) {
                        Key.Plus, Key.Equals, Key.NumPadAdd -> (zoom * 1.1f).coerceAtMost(3f)
                        Key.Minus, Key.NumPadSubtract -> (zoom / 1.1f).coerceAtLeast(0.5f)
                        Key.Zero, Key.NumPad0 -> 1f
                        else -> return@onPreviewKeyEvent false
                    }
                true
            }
            .focusable()
            .motionEventSpy { event ->
                if (Build.VERSION.SDK_INT >= 34 && event.actionMasked == MotionEvent.ACTION_MOVE) {
                    val axis = MotionEvent.AXIS_GESTURE_PINCH_SCALE_FACTOR
                    var factor = event.getAxisValue(axis)
                    for (sample in 0 until event.historySize) {
                        val value = event.getHistoricalAxisValue(axis, sample)
                        if (value > 0f) factor *= value
                    }
                    if (factor > 0f && factor != 1f) zoom = (zoom * factor).coerceIn(0.5f, 3f)
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Scroll ||
                            !event.keyboardModifiers.isCtrlPressed
                        ) continue
                        val delta = event.changes.first().scrollDelta.y
                        if (delta != 0f) {
                            zoom = (zoom * 1.1f.pow(-delta)).coerceIn(0.5f, 3f)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * zoom)
    ) {
        content(modifier)
    }
}
