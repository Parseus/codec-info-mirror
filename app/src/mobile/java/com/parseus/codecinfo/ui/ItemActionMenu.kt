package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.data.ProcessTextKey
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.contextmenu.modifier.filterTextContextMenuComponents
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.LocalIsPrecisePointer

@Composable
fun ItemActionMenu(
    expanded: Boolean,
    isDrm: Boolean,
    onDismissRequest: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    showShortcutHints: Boolean = false,
    onOpenInNewWindow: (() -> Unit)? = null,
) {
    val configuration = LocalConfiguration.current
    val hasPhysicalKeyboard =
        (configuration.keyboard == Configuration.KEYBOARD_QWERTY) &&
            (configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES)
    val showKeyboardShortcuts =
        showShortcutHints && (hasPhysicalKeyboard || LocalIsPrecisePointer.current)

    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2)) {
            DropdownMenuItem(
                onClick = onCopyName,
                text = {
                    Text(
                        stringResource(
                            if (isDrm) R.string.context_menu_copy_drm_name
                            else R.string.context_menu_copy_codec_name
                        )
                    )
                },
                shape = MenuDefaults.leadingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_copy), null) },
                trailingContent =
                    if (showKeyboardShortcuts) {
                        { Text(stringResource(R.string.keyboard_key_ctrl_c)) }
                    } else null,
            )
            DropdownMenuItem(
                onClick = onCopyDetails,
                text = {
                    Text(
                        stringResource(
                            if (isDrm) R.string.context_menu_copy_drm_details
                            else R.string.context_menu_copy_codec_details
                        )
                    )
                },
                shape = MenuDefaults.trailingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_copy_all), null) },
            )
        }

        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2)) {
            DropdownMenuItem(
                onClick = onShare,
                text = { Text(stringResource(R.string.action_share)) },
                shape =
                    if (onOpenInNewWindow != null) MenuDefaults.leadingItemShape
                    else MenuDefaults.standaloneItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_share), null) },
                trailingContent =
                    if (showKeyboardShortcuts) {
                        { Text(stringResource(R.string.keyboard_key_ctrl_s)) }
                    } else null,
            )
            if (onOpenInNewWindow != null) {
                DropdownMenuItem(
                    onClick = onOpenInNewWindow,
                    text = { Text(stringResource(R.string.context_menu_open_in_new_window)) },
                    shape = MenuDefaults.trailingItemShape,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_open_in_new), null) },
                    trailingContent =
                        if (showKeyboardShortcuts) {
                            { Text(stringResource(R.string.keyboard_key_ctrl_n)) }
                        } else null,
                )
            }
        }
    }
}

private enum class PropertyContextMenuKey {
    CopyValue,
    CopyFull,
}

fun Modifier.appendPropertyCopyContextMenu(
    copyValueLabel: String,
    copyFullLabel: String,
    onCopyValue: () -> Unit,
    onCopyFull: () -> Unit,
): Modifier = appendTextContextMenuComponents {
    separator()
    item(
        key = PropertyContextMenuKey.CopyValue,
        label = copyValueLabel,
        leadingIcon = R.drawable.ic_copy,
    ) {
        onCopyValue()
        close()
    }
    item(
        key = PropertyContextMenuKey.CopyFull,
        label = copyFullLabel,
        leadingIcon = R.drawable.ic_copy_all,
    ) {
        onCopyFull()
        close()
    }
}

fun Modifier.filterOwnProcessTextContextMenu(appName: String): Modifier =
    filterTextContextMenuComponents { component ->
        !(component.key is ProcessTextKey &&
            component is TextContextMenuItem &&
            component.label == appName)
    }
