package com.parseus.codecinfo.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo

@SuppressLint("ComposeCompositionLocalUsage")
internal val LocalExportSelection = staticCompositionLocalOf<ExportSelection?> { null }

private val SimpleInfo.selectionKey: String
    get() =
        when (this) {
            is CodecSimpleInfo -> "$codecId:$codecName"
            is DrmSimpleInfo -> drmUuid.toString()
        }

@Composable
internal fun rememberExportSelection(
    searchExpanded: Boolean,
    onExport: (List<SimpleInfo>) -> Unit,
): ExportSelection {
    val currentExport by rememberUpdatedState(onExport)
    val create = { ExportSelection(searchExpanded) { currentExport(it) } }
    return rememberSaveable(saver = ExportSelection.saver(create), init = create)
}

@Stable
internal class ExportSelection(
    searchExpanded: Boolean = false,
    private val onExport: (List<SimpleInfo>) -> Unit,
) {
    var searching by mutableStateOf(searchExpanded)
        private set

    var source by mutableStateOf(emptyList<SimpleInfo>(), referentialEqualityPolicy())
        private set

    private var scope = ""
    private var anchor = ""
    private var selectedKeys by mutableStateOf(emptySet<String>())
    val items by derivedStateOf {
        if (selectedKeys.isEmpty()) emptySet()
        else source.filterTo(linkedSetOf()) { it.selectionKey in selectedKeys }
    }

    fun clear() {
        anchor = ""
        selectedKeys = emptySet()
    }

    fun setSearchExpanded(expanded: Boolean) {
        if (expanded != searching) {
            clear()
            searching = expanded
        }
    }

    fun bind(key: String, list: List<SimpleInfo>) {
        if (scope == key && source === list) return
        if (scope != key) clear()
        scope = key
        source = list
        if (selectedKeys.isNotEmpty() || anchor.isNotEmpty()) {
            val available = list.mapTo(hashSetOf()) { it.selectionKey }
            selectedKeys = selectedKeys.intersect(available)
            if (anchor !in available) anchor = ""
        }
    }

    fun select(list: List<SimpleInfo>, item: SimpleInfo, ctrl: Boolean, shift: Boolean) {
        if (source !== list) return
        val index = list.indexOf(item)
        if (index < 0) return
        val start = if (shift) list.indexOfFirst { it.selectionKey == anchor } else -1
        if (start >= 0) {
            val range = list.subList(minOf(start, index), maxOf(start, index) + 1)
            val keys = range.mapTo(linkedSetOf()) { it.selectionKey }
            selectedKeys = if (ctrl) selectedKeys + keys else keys
        } else {
            anchor = item.selectionKey
            selectedKeys =
                when {
                    !ctrl -> setOf(anchor)
                    anchor in selectedKeys -> selectedKeys - anchor
                    else -> selectedKeys + anchor
                }
        }
    }

    fun selectAll() {
        anchor = source.firstOrNull()?.selectionKey.orEmpty()
        selectedKeys = source.mapTo(linkedSetOf()) { it.selectionKey }
    }

    fun export() {
        if (items.isNotEmpty()) onExport(items.toList())
    }

    companion object {
        fun saver(create: () -> ExportSelection) =
            listSaver<ExportSelection, String>(
                save = { listOf(it.scope, it.anchor) + it.selectedKeys },
                restore = { saved ->
                    create().apply {
                        scope = saved[0]
                        anchor = saved[1]
                        selectedKeys = saved.drop(2).toSet()
                    }
                },
            )
    }
}

internal fun Modifier.selectAllForExport(selection: ExportSelection?): Modifier =
    if (selection == null) this
    else
        onPreviewKeyEvent { event ->
            if (
                event.type == KeyEventType.KeyDown &&
                    event.key == Key.A &&
                    event.isCtrlPressed &&
                    !event.isAltPressed &&
                    !event.isMetaPressed &&
                    !event.isShiftPressed &&
                    selection.source.isNotEmpty()
            ) {
                selection.selectAll()
                true
            } else false
        }

internal fun Modifier.selectForExport(
    selection: ExportSelection?,
    list: List<SimpleInfo>,
    item: SimpleInfo,
): Modifier =
    if (selection == null) this
    else
        pointerInput(selection, list, item) {
            awaitEachGesture {
                val down = awaitFirstDown(pass = PointerEventPass.Initial)
                val keys = currentEvent.keyboardModifiers
                val isAllowedPointer =
                    when (down.type) {
                        PointerType.Mouse -> currentEvent.buttons.isPrimaryPressed
                        PointerType.Touch,
                        PointerType.Stylus -> true
                        else -> false
                    }
                if (!isAllowedPointer || (!keys.isCtrlPressed && !keys.isShiftPressed)) {
                    return@awaitEachGesture
                }
                down.consume()
                val up =
                    waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                up.consume()
                selection.select(list, item, keys.isCtrlPressed, keys.isShiftPressed)
            }
        }

@Composable
internal fun ExportSelectionActions(selection: ExportSelection?, list: List<SimpleInfo>) {
    if (selection == null) return
    if (selection.items.isNotEmpty() && selection.source === list) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = selection::export,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(stringResource(R.string.action_share_selected_count, selection.items.size))
            }
            TextButton(onClick = selection::clear) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    }
}
