package com.parseus.codecinfo.ui

import androidx.collection.ObjectList
import androidx.collection.objectListOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.adapters.MoreAction
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

@Composable
fun WearMoreScreen(
    actions: ObjectList<MoreAction>,
    onActionClick: (MoreAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    SwipeToDismissBox(onDismissed = onDismiss) { isBackground ->
        if (!isBackground) {
            ScreenScaffold(
                scrollState = columnState
            ) { paddingValues ->
                TransformingLazyColumn(
                    state = columnState,
                    contentPadding = paddingValues,
                    modifier = modifier.fillMaxSize()
                ) {
                    item(key = "header") {
                        ListHeader(
                            modifier = Modifier.transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text(
                                text = stringResource(R.string.more_options),
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }

                    items(
                        count = actions.size,
                        key = { actions[it].id }
                    ) { index ->
                        val action = actions[index]
                        MoreActionButton(
                            action = action,
                            onClick = { onActionClick(action) },
                            transformationSpec = transformationSpec
                        )
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearMoreScreenPreview() {
    CodecInfoTheme {
        WearMoreScreen(
            actions = objectListOf(
                MoreAction(1, R.string.action_search, R.drawable.ic_search),
                MoreAction(2, R.string.action_share, R.drawable.ic_share),
                MoreAction(3, R.string.action_warning, R.drawable.ic_warning)
            ),
            onActionClick = {},
            onDismiss = {}
        )
    }
}
