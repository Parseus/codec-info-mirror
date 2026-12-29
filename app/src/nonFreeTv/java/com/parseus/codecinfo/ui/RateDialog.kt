package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.viewmodels.AppRatingViewModel
import com.parseus.codecinfo.viewmodels.RateAppStep

@Composable
fun RateDialog(
    onRateClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppRatingViewModel = viewModel(factory = AppRatingViewModel.Factory),
) {
    val showDialog by viewModel.showBottomSheet.collectAsStateWithLifecycle()
    val currentStep by viewModel.currentStep.collectAsStateWithLifecycle()

    if (showDialog) {
        Dialog(onDismissRequest = { viewModel.onDismiss() }) {
            Surface(
                modifier = modifier.widthIn(min = 320.dp, max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    SurfaceDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text =
                            stringResource(
                                if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_title
                                else R.string.rate_popup_title
                            ),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text =
                            stringResource(
                                if (currentStep == RateAppStep.Ask) R.string.rate_popup_ask_message
                                else R.string.rate_popup_message
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    ) {
                        OutlinedButton(onClick = { viewModel.onNegativeAction() }) {
                            Text(
                                text =
                                    stringResource(
                                        if (currentStep == RateAppStep.Ask)
                                            R.string.rate_popup_ask_no
                                        else R.string.rate_popup_no
                                    )
                            )
                        }
                        if (currentStep == RateAppStep.Rate) {
                            OutlinedButton(onClick = { viewModel.onLaterAction() }) {
                                Text(text = stringResource(R.string.rate_popup_later))
                            }
                        }
                        Button(
                            onClick = {
                                if (currentStep == RateAppStep.Ask) {
                                    viewModel.onPositiveAction()
                                } else {
                                    onRateClick()
                                    viewModel.onPositiveAction()
                                }
                            }
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        if (currentStep == RateAppStep.Ask)
                                            R.string.rate_popup_ask_ok
                                        else R.string.rate_popup_ok
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
