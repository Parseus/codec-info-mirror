package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearMoreScreen(
    actions: ObjectList<MoreAction>,
    onActionClick: (MoreAction) -> Unit,
    modifier: Modifier = Modifier,
    isAmbientMode: Boolean = false,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = columnState,
        modifier = modifier,
    ) { paddingValues ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = paddingValues,
            modifier = Modifier.fillMaxSize().testTag("MoreList"),
        ) {
            item(key = "header", contentType = "header") {
                ListHeader(
                    modifier =
                        Modifier.transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(
                                ListHeaderDefaults.minimumTopListContentPadding
                            ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(
                        text = stringResource(R.string.more_options),
                        modifier = Modifier.semantics { heading() },
                        color =
                            if (isAmbientMode) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.primary,
                    )
                }
            }

            items(
                count = actions.size,
                key = { actions[it].id },
                contentType = { "action" },
            ) { index ->
                val action = actions[index]
                MoreActionButton(
                    action = action,
                    onClick = { onActionClick(action) },
                    transformationSpec = transformationSpec,
                    isAmbientMode = isAmbientMode,
                )
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun WearMoreScreenPreview() {
    CodecInfoTheme {
        WearMoreScreen(
            actions =
                objectListOf(
                    MoreAction(1, R.string.action_search, R.drawable.ic_search),
                    MoreAction(2, R.string.action_share, R.drawable.ic_share),
                    MoreAction(3, R.string.action_warning, R.drawable.ic_warning),
                ),
            onActionClick = {},
        )
    }
}
