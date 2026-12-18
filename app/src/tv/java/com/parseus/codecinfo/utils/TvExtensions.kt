package com.parseus.codecinfo.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.parseus.codecinfo.R

private const val TV_PACKAGE_STUB = "com.android.tv.frameworkpackagestubs"

fun Context.copyToClipboard(label: String, text: String, showToast: Boolean = true) {
    val clipboard = getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)

    if (showToast) {
        ToastCompat.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_LONG).show()
    }
}

private var isFireTvResult: Boolean? = null

fun Context.isFireTv(): Boolean {
    isFireTvResult?.let { return it }

    val isFireTv = packageManager.hasSystemFeature(AMAZON_FEATURE_FIRE_TV)
    isFireTvResult = isFireTv
    return isFireTv
}

fun Context.openUrlWithFallback(url: Uri, onFallback: (Uri) -> Unit) {
    val intent = Intent(Intent.ACTION_VIEW, url)
    intent.addFlags(externalAppIntentFlags)

    val activityResolve = intent.resolveActivity(packageManager)
    if (activityResolve != null && activityResolve.packageName != TV_PACKAGE_STUB) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            onFallback(url)
        }
    } else {
        onFallback(url)
    }
}

// Applies 5% margin layout to protect primary elements from potential overscan issues.
// Reference: https://developer.android.com/design/ui/tv/guides/styles/layouts#overscan-margins
fun Modifier.overscanSafePadding(): Modifier = padding(horizontal = 58.dp, vertical = 28.dp)

fun Modifier.shimmerEffect(): Modifier = composed {
    shimmerEffect(
        baseColor = MaterialTheme.colorScheme.surfaceVariant,
        highlightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    )
}
