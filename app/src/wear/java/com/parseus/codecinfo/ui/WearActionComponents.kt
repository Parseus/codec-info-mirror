package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.theme.wearButtonBorder
import com.parseus.codecinfo.ui.theme.wearButtonColors

@Composable
fun TransformingLazyColumnItemScope.MoreActionButton(
    action: MoreAction,
    onClick: () -> Unit,
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
    enabled: Boolean = true,
) {
    val isEnabled = enabled && !isAmbientMode
    Button(
        label = { Text(stringResource(action.titleResId)) },
        icon =
            if (!isAmbientMode) {
                {
                    Icon(
                        painter = painterResource(action.iconResId),
                        contentDescription = null,
                    )
                }
            } else {
                null
            },
        onClick = onClick,
        enabled = isEnabled,
        colors = wearButtonColors(isAmbientMode),
        border = wearButtonBorder(isAmbientMode, enabled = isEnabled),
        modifier =
            modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
    )
}

@WearPreviewDevices
@Composable
private fun MoreActionButtonPreview() {
    CodecInfoTheme {
        TransformingLazyColumn(state = rememberTransformingLazyColumnState()) {
            item {
                MoreActionButton(
                    action = MoreAction(1, R.string.action_search, R.drawable.ic_search),
                    onClick = {},
                    transformationSpec = rememberTransformationSpec(),
                )
            }
        }
    }
}
