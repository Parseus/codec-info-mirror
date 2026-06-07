package com.parseus.codecinfo.utils

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Typeface
import android.media.MediaCodecInfo
import android.os.BatteryManager
import android.os.Build
import android.speech.RecognizerIntent
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import androidx.core.content.getSystemService
import androidx.collection.mutableObjectListOf
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.tracing.trace
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import java.util.Locale

val externalAppIntentFlags: Int
    get() {
        val flags = Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        return flags or Intent.FLAG_ACTIVITY_NEW_DOCUMENT
    }

const val AMAZON_FEATURE_FIRE_TV = "amazon.hardware.fire_tv"
private const val GOOGLE_ANDROID_TV_INSTALLED = "com.google.android.tv.installed"

val WHITESPACE_REGEX = Regex("\\s+")

private var isTvResult: Boolean? = null
private var isWearResult: Boolean? = null

@Suppress("DEPRECATION")
fun Context.isTv(): Boolean {
    isTvResult?.let { return it }

    // https://developer.android.com/training/tv/start/hardware.html#runtime-check
    var isTv = getSystemService<UiModeManager>()!!.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            || packageManager.hasSystemFeature(AMAZON_FEATURE_FIRE_TV)
            || packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
            || packageManager.hasSystemFeature(GOOGLE_ANDROID_TV_INSTALLED)

    // https://stackoverflow.com/a/58932366
    if (Build.VERSION.SDK_INT >= 24) {
        val isBatteryAbsent = getSystemService<BatteryManager>()!!
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) == 0
        isTv = isTv or (isBatteryAbsent
                && !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
                && packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
                && packageManager.hasSystemFeature(PackageManager.FEATURE_ETHERNET))
    }

    isTv = isTv or packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    isTvResult = isTv
    return isTv
}

fun Context.isWear(): Boolean {
    isWearResult?.let { return it }

    val isWear = packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

    isWearResult = isWear
    return isWear
}

fun Int.toKiloHertz(): Float {
    return this / 1000f
}

fun Int.toBytesPerSecond(): String {
    return when {
        this == Int.MAX_VALUE -> "2 Gbps"
        this >= 1000000000 -> (this / 1000000000).toString() + " Gbps"
        this >= 1000000 -> (this / 1000000).toString() + " Mbps"
        this >= 1000 -> (this / 1000).toString() + " Kbps"
        else -> "$this bps"
    }
}

fun Int.toHexHstring(): String {
    return "0x${this.toString(16).uppercase(Locale.getDefault())}"
}

fun ByteArray.toHexString(): String = this.toHexString(HexFormat.Default)

fun String.containsAny(vararg keywords: String): Boolean {
    return keywords.any { this.contains(it, ignoreCase = true) }
}

fun MediaCodecInfo.isAudioCodec(): Boolean {
    return supportedTypes.any { it.contains("audio", true) }
}

fun CodecSimpleInfo.matches(queryWords: List<String>): Boolean {
    return queryWords.all { word ->
        codecId.contains(word, true) || codecName.contains(word, true)
    }
}

fun DrmSimpleInfo.matches(queryWords: List<String>): Boolean {
    return queryWords.all { word ->
        drmName.contains(word, true) || drmUuid.toString().contains(word, true)
    }
}

fun Context.getActivity(): Activity? = this as? Activity
    ?: (this as? ContextWrapper)?.baseContext?.getActivity()

fun getHighlightedText(fullText: String, query: String, highlightColor: Int): CharSequence = trace("getHighlightedText") {
    if (query.isBlank()) {
        return fullText
    }

    val words = query.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
    if (words.isEmpty()) {
        return fullText
    }

    val spannable = SpannableStringBuilder(fullText)
    val matches = mutableObjectListOf<IntRange>()

    for (word in words) {
        var start = fullText.indexOf(word, ignoreCase = true)
        while (start != -1) {
            matches.add(start until (start + word.length))
            start = fullText.indexOf(word, start + 1, ignoreCase = true)
        }
    }

    // Sort and merge overlapping matches
    if (matches.isNotEmpty()) {
        val matchesList = matches.asMutableList()
        matchesList.sortBy { it.first }
        val mergedMatches = mutableObjectListOf<IntRange>()
        var current = matchesList[0]
        for (i in 1 until matchesList.size) {
            val next = matchesList[i]
            if (next.first <= current.last + 1) {
                current = current.first..maxOf(current.last, next.last)
            } else {
                mergedMatches.add(current)
                current = next
            }
        }
        mergedMatches.add(current)

        val mergedMatchesList = mergedMatches.asMutableList()
        for (range in mergedMatchesList) {
            val end = minOf(range.last + 1, fullText.length)
            if (range.first < end) {
                spannable.setSpan(ForegroundColorSpan(highlightColor), range.first, end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                spannable.setSpan(StyleSpan(Typeface.BOLD), range.first, end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    return spannable
}

fun CharSequence.toAnnotatedString(
    linkStyles: TextLinkStyles? = null,
    onLinkClicked: ((String) -> Unit)? = null
): AnnotatedString {
    val spanned = this as? Spanned
    return buildAnnotatedString {
        append(this@toAnnotatedString.toString())
        spanned?.getSpans(0, length, Any::class.java)?.forEach { span ->
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            when (span) {
                is StyleSpan -> when (span.style) {
                    Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                    Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                    Typeface.BOLD_ITALIC -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), start, end)
                }

                is UnderlineSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                is ForegroundColorSpan -> addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)
                is URLSpan -> addLink(
                    url = LinkAnnotation.Url(
                        url = span.url,
                        styles = linkStyles ?: TextLinkStyles(style = SpanStyle(color = Color.Blue, textDecoration = TextDecoration.Underline)),
                        linkInteractionListener = onLinkClicked?.let {
                            LinkInteractionListener { it(span.url) }
                        }
                    ),
                    start = start,
                    end = end
                )
            }
        }
    }
}

fun Context.getInstallSourceFromPackageManager(): InstallSource? {
    val installSourcePackage = if (Build.VERSION.SDK_INT >= 30) {
        packageManager.getInstallSourceInfo(packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        packageManager.getInstallerPackageName(packageName)
    }
    return InstallSource.fromInstallSource(installSourcePackage)
}

fun Context.getAppVersionString() = try {
    val packageInfo = if (Build.VERSION.SDK_INT >= 33) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
    } else {
        packageManager.getPackageInfo(packageName, 0)
    }
    packageInfo.versionName
} catch (_: Exception) { null }

fun Context.isVoiceSearchAvailable(): Boolean {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    return packageManager.queryIntentActivities(intent, 0).isNotEmpty()
}

fun Modifier.shimmerEffect(): Modifier = composed {
    val isBatterySaverActive = rememberBatterySaverActive()

    if (isBatterySaverActive) {
        return@composed background(MaterialTheme.colorScheme.surfaceVariant)
    }

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimState = transition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    val colorStart = MaterialTheme.colorScheme.surfaceVariant
    val colorEnd = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    val shimmerColors = remember(colorStart, colorEnd) {
        listOf(colorStart, colorEnd, colorStart)
    }

    drawWithContent {
        val translateAnim = translateAnimState.value
        val brush = Brush.linearGradient(
            colors = shimmerColors,
            start = Offset(translateAnim, translateAnim),
            end = Offset(translateAnim + 500f, translateAnim + 500f)
        )
        drawContent()
        drawRect(brush)
    }
}
