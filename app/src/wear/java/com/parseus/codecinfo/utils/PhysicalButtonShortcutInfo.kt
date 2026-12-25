package com.parseus.codecinfo.utils

import android.content.Context
import android.view.KeyEvent
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.wear.input.WearableButtons
import com.parseus.codecinfo.R

@Immutable
data class PhysicalButtonShortcutInfo(
    val keyCode: Int,
    @param:StringRes val actionResId: Int,
    @param:StringRes val locationResId: Int,
    val locationZone: Int = WearableButtons.LOCATION_UNKNOWN,
)

fun resolvePhysicalButtonInfo(
    context: Context,
    keyCode: Int = KeyEvent.KEYCODE_STEM_1,
    @StringRes actionResId: Int = R.string.action_search,
): PhysicalButtonShortcutInfo? {
    val buttonInfo =
        try {
            WearableButtons.getButtonInfo(context, keyCode)
        } catch (_: IllegalStateException) {
            null
        } ?: return null

    val locationZone = buttonInfo.locationZone
    val locationResId = locationZoneToStringRes(locationZone)
    return PhysicalButtonShortcutInfo(
        keyCode = buttonInfo.keycode,
        actionResId = actionResId,
        locationResId = locationResId,
        locationZone = locationZone,
    )
}

@Composable
fun rememberPhysicalButtonShortcut(
    keyCode: Int = KeyEvent.KEYCODE_STEM_1,
    @StringRes actionResId: Int = R.string.action_search,
): PhysicalButtonShortcutInfo? {
    if (LocalInspectionMode.current) return null
    val context = LocalContext.current
    var shortcutInfo by
        remember(context, keyCode, actionResId) {
            mutableStateOf(resolvePhysicalButtonInfo(context, keyCode, actionResId))
        }

    // Refresh on resume to reflect 0°/180° wrist-orientation changes.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        shortcutInfo = resolvePhysicalButtonInfo(context, keyCode, actionResId)
    }

    return shortcutInfo
}

@StringRes
private fun locationZoneToStringRes(locationZone: Int): Int =
    when {
        locationZone == WearableButtons.LOCATION_UNKNOWN -> R.string.wear_button_location_side
        locationZone >= WearableButtons.LOCATION_TOP_RIGHT -> rectLocationToStringRes(locationZone)
        else -> roundLocationToStringRes(locationZone)
    }

@StringRes
private fun roundLocationToStringRes(locationZone: Int): Int =
    when (locationZone) {
        WearableButtons.LOCATION_EAST -> R.string.wear_button_location_center_right
        WearableButtons.LOCATION_ENE,
        WearableButtons.LOCATION_NE,
        WearableButtons.LOCATION_NNE -> R.string.wear_button_location_top_right
        WearableButtons.LOCATION_NORTH -> R.string.wear_button_location_top
        WearableButtons.LOCATION_NNW,
        WearableButtons.LOCATION_NW,
        WearableButtons.LOCATION_WNW -> R.string.wear_button_location_top_left
        WearableButtons.LOCATION_WEST -> R.string.wear_button_location_center_left
        WearableButtons.LOCATION_WSW,
        WearableButtons.LOCATION_SW,
        WearableButtons.LOCATION_SSW -> R.string.wear_button_location_bottom_left
        WearableButtons.LOCATION_SOUTH -> R.string.wear_button_location_bottom
        WearableButtons.LOCATION_SSE,
        WearableButtons.LOCATION_SE,
        WearableButtons.LOCATION_ESE -> R.string.wear_button_location_bottom_right
        else -> R.string.wear_button_location_side
    }

@StringRes
private fun rectLocationToStringRes(locationZone: Int): Int =
    when (locationZone) {
        WearableButtons.LOCATION_TOP_RIGHT -> R.string.wear_button_location_top_right
        WearableButtons.LOCATION_TOP_CENTER -> R.string.wear_button_location_top
        WearableButtons.LOCATION_TOP_LEFT -> R.string.wear_button_location_top_left
        WearableButtons.LOCATION_LEFT_TOP -> R.string.wear_button_location_left_top
        WearableButtons.LOCATION_LEFT_CENTER -> R.string.wear_button_location_center_left
        WearableButtons.LOCATION_LEFT_BOTTOM -> R.string.wear_button_location_left_bottom
        WearableButtons.LOCATION_BOTTOM_LEFT -> R.string.wear_button_location_bottom_left
        WearableButtons.LOCATION_BOTTOM_CENTER -> R.string.wear_button_location_bottom
        WearableButtons.LOCATION_BOTTOM_RIGHT -> R.string.wear_button_location_bottom_right
        WearableButtons.LOCATION_RIGHT_BOTTOM -> R.string.wear_button_location_right_bottom
        WearableButtons.LOCATION_RIGHT_CENTER -> R.string.wear_button_location_center_right
        WearableButtons.LOCATION_RIGHT_TOP -> R.string.wear_button_location_right_top
        else -> R.string.wear_button_location_side
    }
