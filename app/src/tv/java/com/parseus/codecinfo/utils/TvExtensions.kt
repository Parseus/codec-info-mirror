package com.parseus.codecinfo.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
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

fun Modifier.shimmerEffect(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    val shimmerColors = listOf(
        MaterialTheme.colorScheme.surfaceVariant,
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
        MaterialTheme.colorScheme.surfaceVariant,
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim, translateAnim),
        end = Offset(translateAnim + 500f, translateAnim + 500f)
    )

    this.background(brush)
}

// Applies 5% margin layout to protect primary elements from potential overscan issues.
// Reference: https://developer.android.com/design/ui/tv/guides/styles/layouts#overscan-margins
fun Modifier.overscanSafePadding(): Modifier = padding(horizontal = 58.dp, vertical = 28.dp)