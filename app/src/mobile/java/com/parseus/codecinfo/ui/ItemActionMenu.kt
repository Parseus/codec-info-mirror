package com.parseus.codecinfo.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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

@Composable
fun ItemActionMenu(
    expanded: Boolean,
    isDrm: Boolean,
    onDismissRequest: () -> Unit,
    onCopyName: () -> Unit,
    onCopyDetails: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInNewWindow: (() -> Unit)? = null,
) {
    val configuration = LocalConfiguration.current
    val hasPhysicalKeyboard =
        (configuration.keyboard == Configuration.KEYBOARD_QWERTY) &&
            (configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES)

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
                    if (hasPhysicalKeyboard) {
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
                    if (hasPhysicalKeyboard) {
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
                        if (hasPhysicalKeyboard) {
                            { Text(stringResource(R.string.keyboard_key_ctrl_n)) }
                        } else null,
                )
            }
        }
    }
}

@Composable
fun PropertyActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onCopyValue: () -> Unit,
    onCopyFull: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
            DropdownMenuItem(
                onClick = onCopyValue,
                text = { Text(stringResource(R.string.context_menu_copy_property_value)) },
                shape = MenuDefaults.leadingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_copy), null) },
            )
            DropdownMenuItem(
                onClick = onCopyFull,
                text = { Text(stringResource(R.string.context_menu_copy_property_full)) },
                shape = MenuDefaults.trailingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_copy_all), null) },
            )
        }
    }
}
