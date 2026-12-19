package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.RateAppStep

@Composable
fun RateDialog(onRateClick: () -> Unit) {
    val viewModel: AppRatingViewModel = viewModel(factory = AppRatingViewModel.Factory)
    val showBottomSheet by viewModel.showBottomSheet.collectAsStateWithLifecycle()
    val currentStep by viewModel.currentStep.collectAsStateWithLifecycle()

    if (showBottomSheet) {
        AlertDialog(
            onDismissRequest = { viewModel.onDismiss() },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { viewModel.onNegativeAction() }) {
                        Text(
                            text = stringResource(if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_no else R.string.rate_popup_no),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (currentStep == RateAppStep.Rate) {
                        TextButton(onClick = { viewModel.onLaterAction() }) {
                            Text(
                                text = stringResource(R.string.rate_popup_later),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Button(
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = {
                            if (currentStep == RateAppStep.Ask) {
                                viewModel.onPositiveAction()
                            } else {
                                onRateClick()
                                viewModel.onPositiveAction()
                            }
                        }
                    ) {
                        Text(stringResource(if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_ok else R.string.rate_popup_ok))
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_title else R.string.rate_popup_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_message else R.string.rate_popup_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}