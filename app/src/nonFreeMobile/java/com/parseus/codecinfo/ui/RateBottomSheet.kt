package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.RateAppStep

@Composable
fun RateBottomSheet(
    onRateClick: () -> Unit,
    viewModel: AppRatingViewModel = viewModel(factory = AppRatingViewModel.Factory),
) {
    val showBottomSheet by viewModel.showBottomSheet.collectAsStateWithLifecycle()
    val currentStep by viewModel.currentStep.collectAsStateWithLifecycle()

    if (showBottomSheet) {
        RateBottomSheetContent(
            currentStep = currentStep,
            onDismiss = viewModel::onDismiss,
            onPositiveAction = {
                if (currentStep == RateAppStep.Ask) {
                    viewModel.onPositiveAction()
                } else {
                    onRateClick()
                    viewModel.onPositiveAction()
                }
            },
            onNegativeAction = viewModel::onNegativeAction,
            onLaterAction = viewModel::onLaterAction,
        )
    }
}

@Composable
private fun RateBottomSheetContent(
    currentStep: RateAppStep,
    onDismiss: () -> Unit,
    onPositiveAction: () -> Unit,
    onNegativeAction: () -> Unit,
    onLaterAction: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Expanded,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalInteractiveScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
        ) {
            Text(
                text =
                    stringResource(
                        if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_title
                        else R.string.rate_popup_title
                    ),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text =
                    stringResource(
                        if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_message
                        else R.string.rate_popup_message
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(24.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onNegativeAction,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        stringResource(
                            if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_no
                            else R.string.rate_popup_no
                        )
                    )
                }
                if (currentStep == RateAppStep.Rate) {
                    TextButton(
                        onClick = onLaterAction,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(R.string.rate_popup_later))
                    }
                }
                Button(
                    onClick = onPositiveAction,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        stringResource(
                            if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_ok
                            else R.string.rate_popup_ok
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RateBottomSheetAskPreview() {
    CodecInfoTheme {
        Surface {
            RateBottomSheetContent(
                currentStep = RateAppStep.Ask,
                onDismiss = {},
                onPositiveAction = {},
                onNegativeAction = {},
                onLaterAction = {},
            )
        }
    }
}

@Preview(showBackground = true)
@PreviewFontScale
@Composable
private fun RateBottomSheetRatePreview() {
    CodecInfoTheme {
        Surface {
            RateBottomSheetContent(
                currentStep = RateAppStep.Rate,
                onDismiss = {},
                onPositiveAction = {},
                onNegativeAction = {},
                onLaterAction = {},
            )
        }
    }
}
