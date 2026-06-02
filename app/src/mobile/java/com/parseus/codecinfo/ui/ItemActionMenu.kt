package com.parseus.codecinfo.ui

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    onShare: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(if (isDrm) R.string.context_menu_copy_drm_name else R.string.context_menu_copy_codec_name)) },
            onClick = onCopyName,
            leadingIcon = { Icon(painterResource(R.drawable.ic_copy), null) }
        )
        DropdownMenuItem(
            text = { Text(stringResource(if (isDrm) R.string.context_menu_copy_drm_details else R.string.context_menu_copy_codec_details)) },
            onClick = onCopyDetails,
            leadingIcon = { Icon(painterResource(R.drawable.ic_copy_all), null) }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_share)) },
            onClick = onShare,
            leadingIcon = { Icon(painterResource(R.drawable.ic_share), null) }
        )
    }
}