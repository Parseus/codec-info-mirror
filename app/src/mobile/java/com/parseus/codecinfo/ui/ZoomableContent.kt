@file:Suppress("MatchingDeclarationName")

package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
import android.os.Build
import android.view.MotionEvent
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import kotlin.math.pow

@Stable
internal class ZoomState(initialZoom: Float = 1f) {
    var zoom by mutableFloatStateOf(initialZoom)
        private set

    fun zoomIn() {
        zoom = (zoom * ZOOM_STEP).coerceAtMost(MAX_ZOOM)
    }

    fun zoomOut() {
        zoom = (zoom / ZOOM_STEP).coerceAtLeast(MIN_ZOOM)
    }

    fun reset() {
        zoom = 1f
    }

    fun applyPinch(factor: Float) {
        if (factor > 0f && factor != 1f) {
            zoom = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        }
    }

    fun applyScroll(deltaY: Float) {
        if (deltaY != 0f) {
            zoom = (zoom * ZOOM_STEP.pow(-deltaY)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val isCtrlOnly = event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
        if (event.type != KeyEventType.KeyDown || !isCtrlOnly) {
            return false
        }

        when (event.key) {
            Key.Plus,
            Key.Equals,
            Key.NumPadAdd -> zoomIn()
            Key.Minus,
            Key.NumPadSubtract -> zoomOut()
            Key.Zero,
            Key.NumPad0 -> reset()
            else -> return false
        }
        return true
    }

    companion object {
        private const val MIN_ZOOM = 0.5f
        private const val MAX_ZOOM = 3f
        private const val ZOOM_STEP = 1.1f

        val Saver: Saver<ZoomState, Float> = Saver(save = { it.zoom }, restore = { ZoomState(it) })
    }
}

@SuppressLint("ComposeCompositionLocalUsage")
internal val LocalZoomState = staticCompositionLocalOf<ZoomState?> { null }

@Composable
internal fun rememberZoomState(): ZoomState =
    rememberSaveable(saver = ZoomState.Saver) { ZoomState() }

@Composable
internal fun ZoomableContent(
    zoomState: ZoomState? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val resolvedState = zoomState ?: LocalZoomState.current ?: rememberZoomState()
    val density = LocalDensity.current
    val modifier =
        Modifier.onPreviewKeyEvent(resolvedState::handleKeyEvent)
            .focusable()
            .motionEventSpy { event ->
                if (Build.VERSION.SDK_INT >= 34 && event.actionMasked == MotionEvent.ACTION_MOVE) {
                    val axis = MotionEvent.AXIS_GESTURE_PINCH_SCALE_FACTOR
                    var factor = event.getAxisValue(axis)
                    for (sample in 0 until event.historySize) {
                        val value = event.getHistoricalAxisValue(axis, sample)
                        if (value > 0f) factor *= value
                    }
                    resolvedState.applyPinch(factor)
                }
            }
            .pointerInput(resolvedState) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (
                            event.type != PointerEventType.Scroll ||
                                !event.keyboardModifiers.isCtrlPressed
                        ) {
                            continue
                        }
                        val delta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                        if (delta != 0f) {
                            resolvedState.applyScroll(delta)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
    val zoom = resolvedState.zoom
    val zoomedDensity =
        remember(density, zoom) {
            if (zoom == 1f) density else ScaledFontDensity(density, zoom)
        }
    CompositionLocalProvider(LocalDensity provides zoomedDensity) {
        content(modifier)
    }
}

private data class ScaledFontDensity(
    private val base: Density,
    private val zoom: Float,
) : Density {
    override val density: Float
        get() = base.density

    override val fontScale: Float
        get() = base.fontScale * zoom

    override fun TextUnit.toDp(): Dp = with(base) { this@toDp.toDp() } * zoom

    override fun Dp.toSp(): TextUnit = with(base) { (this@toSp / zoom).toSp() }
}
