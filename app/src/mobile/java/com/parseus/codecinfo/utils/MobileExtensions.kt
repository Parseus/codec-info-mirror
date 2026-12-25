package com.parseus.codecinfo.utils

import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import com.parseus.codecinfo.R

suspend fun Context.copyToClipboard(
    label: String,
    text: String,
    snackbarHostState: SnackbarHostState,
) {
    copyPlainTextToClipboard(label, text)

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        snackbarHostState.showSnackbar(message = getString(R.string.copied_to_clipboard))
    }
}

@Composable
@ReadOnlyComposable
fun Modifier.shimmerEffect(): Modifier =
    shimmerEffect(
        baseColor = MaterialTheme.colorScheme.surfaceVariant,
        highlightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
    )

suspend fun Context.sendFeedbackEmail(snackbarHostState: SnackbarHostState) {
    if (!tryStartFeedbackEmail()) {
        val feedbackEmail = getString(R.string.feedback_email)
        try {
            copyToClipboard("email", feedbackEmail, snackbarHostState)

            snackbarHostState.showSnackbar(
                message = getString(R.string.no_email_apps_clipboard),
                duration = SnackbarDuration.Long,
            )
        } catch (_: Exception) {
            snackbarHostState.showSnackbar(
                message = getString(R.string.no_email_apps),
                duration = SnackbarDuration.Long,
            )
        }
    }
}
