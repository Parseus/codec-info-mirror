package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.Text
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
    if (expanded) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            text = {
                Column {
                    ListItem(
                        selected = false,
                        onClick = onCopyName,
                        headlineContent = {
                            Text(stringResource(if (isDrm) R.string.context_menu_copy_drm_name else R.string.context_menu_copy_codec_name))
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_copy),
                                contentDescription = null
                            )
                        }
                    )

                    ListItem(
                        selected = false,
                        onClick = onCopyDetails,
                        headlineContent = {
                            Text(stringResource(if (isDrm) R.string.context_menu_copy_drm_details else R.string.context_menu_copy_codec_details))
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_copy_all),
                                contentDescription = null
                            )
                        }
                    )

                    ListItem(
                        selected = false,
                        onClick = onShare,
                        headlineContent = {
                            Text(stringResource(R.string.action_share))
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = null
                            )
                        }
                    )
                }
            },
            confirmButton = {}
        )
    }
}