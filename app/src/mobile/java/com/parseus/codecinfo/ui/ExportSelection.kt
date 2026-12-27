package com.parseus.codecinfo.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.SimpleInfo

internal val LocalExportSelection = staticCompositionLocalOf<ExportSelection?> { null }

@Stable
internal class ExportSelection(private val onExport: (List<SimpleInfo>) -> Unit) {
    var source by mutableStateOf(emptyList<SimpleInfo>(), referentialEqualityPolicy())
        private set
    private var anchor = -1
    var items by mutableStateOf(emptySet<SimpleInfo>())
        private set

    fun clear() {
        source = emptyList()
        anchor = -1
        items = emptySet()
    }

    fun clearIfSource(list: List<SimpleInfo>) {
        if (source === list) clear()
    }

    fun select(list: List<SimpleInfo>, item: SimpleInfo, ctrl: Boolean, shift: Boolean) {
        if (source !== list) {
            clear()
            source = list
        }
        val index = list.indexOf(item)
        if (index < 0) return
        if (shift && anchor >= 0) {
            val range = list.subList(minOf(anchor, index), maxOf(anchor, index) + 1)
            items = if (ctrl) items + range else range.toSet()
        } else {
            anchor = index
            items = if (!ctrl) setOf(item) else if (item in items) items - item else items + item
        }
    }

    fun export() {
        if (items.isNotEmpty()) onExport(source.filter { it in items })
    }
}

internal fun Modifier.selectForExport(
    selection: ExportSelection?,
    list: List<SimpleInfo>,
    item: SimpleInfo,
): Modifier =
    if (selection == null) this
    else pointerInput(selection, list, item) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            val keys = currentEvent.keyboardModifiers
            if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed ||
                (!keys.isCtrlPressed && !keys.isShiftPressed)
            ) return@awaitEachGesture
            down.consume()
            val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
            up.consume()
            selection.select(list, item, keys.isCtrlPressed, keys.isShiftPressed)
        }
    }

@Composable
internal fun ExportSelectionActions(selection: ExportSelection?, list: List<SimpleInfo>) {
    if (selection == null) return
    DisposableEffect(selection, list) {
        onDispose { selection.clearIfSource(list) }
    }
    if (selection.items.isNotEmpty() && selection.source === list) {
        Row {
            TextButton(onClick = selection::export) {
                Text(stringResource(R.string.action_share) + " (" + selection.items.size + ")")
            }
            TextButton(onClick = selection::clear) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    }
}
