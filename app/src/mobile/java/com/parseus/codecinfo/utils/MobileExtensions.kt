package com.parseus.codecinfo.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.core.net.toUri
import com.parseus.codecinfo.R

fun Context.isInTwoPaneMode(): Boolean {
    return resources.getBoolean(R.bool.twoPaneMode)
}

suspend fun Context.copyToClipboard(label: String, text: String, snackbarHostState: SnackbarHostState) {
    val clipboard = getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)

    if (Build.VERSION.SDK_INT < 33) {
        snackbarHostState.showSnackbar(
            message = getString(R.string.copied_to_clipboard)
        )
    }
}

suspend fun Context.sendFeedbackEmail(snackbarHostState: SnackbarHostState) {
    val feedbackEmail = getString(R.string.feedback_email)
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri()
        putExtra(Intent.EXTRA_EMAIL, arrayOf(feedbackEmail))
        putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject))
    }
    if (intent.resolveActivity(packageManager) != null) {
        startActivity(Intent.createChooser(intent, getString(R.string.choose_email)))
    } else {
        try {
            copyToClipboard("email", feedbackEmail, snackbarHostState)

            snackbarHostState.showSnackbar(
                message = getString(R.string.no_email_apps_clipboard),
                duration = SnackbarDuration.Long
            )
        } catch (_: Exception) {
            snackbarHostState.showSnackbar(
                message = getString(R.string.no_email_apps),
                duration = SnackbarDuration.Long
            )
        }
    }
}