package com.parseus.codecinfo.utils

import android.app.Activity
import android.app.LocaleManager
import android.app.UiModeManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Typeface
import android.icu.text.DecimalFormatSymbols
import android.media.MediaCodecInfo
import android.os.BatteryManager
import android.os.Build
import android.speech.RecognizerIntent
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import androidx.collection.mutableObjectListOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireView
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.tracing.trace
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

val externalAppIntentFlags: Int
    get() {
        val flags = Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        return flags or Intent.FLAG_ACTIVITY_NEW_DOCUMENT
    }

const val AMAZON_FEATURE_FIRE_TV = "amazon.hardware.fire_tv"
private const val GOOGLE_ANDROID_TV_INSTALLED = "com.google.android.tv.installed"

val WHITESPACE_REGEX = Regex("\\s+")

@Volatile private var isTvResult: Boolean? = null
@Volatile private var isWearResult: Boolean? = null
@Volatile private var voiceSearchAvailableResult: Boolean? = null

@Suppress("DEPRECATION")
fun Context.isTv(): Boolean {
    isTvResult?.let {
        return it
    }

    // https://developer.android.com/training/tv/start/hardware.html#runtime-check
    val isTv =
        getSystemService<UiModeManager>()?.currentModeType ==
            Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(AMAZON_FEATURE_FIRE_TV) ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION) ||
            packageManager.hasSystemFeature(GOOGLE_ANDROID_TV_INSTALLED) ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            (getSystemService<BatteryManager>()
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) == 0 &&
                !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN) &&
                packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST) &&
                packageManager.hasSystemFeature(PackageManager.FEATURE_ETHERNET))

    isTvResult = isTv
    return isTv
}

fun Context.isWear(): Boolean {
    isWearResult?.let {
        return it
    }

    val isWear = packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

    isWearResult = isWear
    return isWear
}

fun Context.getBooleanString(value: Boolean): String =
    getString(if (value) R.string.value_yes else R.string.value_no)

// Keep Latin digits while using the app language's decimal separator.
val Context.decimalSeparator: String
    get() {
        val symbols = DecimalFormatSymbols.getInstance(resources.configuration.locales[0])
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            symbols.decimalSeparatorString
        } else {
            symbols.decimalSeparator.toString()
        }
    }

fun Any?.toParameterString(separator: String): String =
    when (this) {
        is Double,
        is Float -> toString().replace(".", separator)
        is DoubleArray -> joinToString().replace(".", separator)
        is FloatArray -> joinToString().replace(".", separator)
        else -> toString()
    }

fun Int.toKiloHertz(): Float {
    return this / 1000f
}

fun Int.toBytesPerSecond(context: Context): String {
    // Numbers are passed as strings to keep Latin digits regardless of the locale.
    return when {
        this == Int.MAX_VALUE -> context.getString(R.string.unit_gbps, "2")
        this >= 1000000000 -> context.getString(R.string.unit_gbps, (this / 1000000000).toString())
        this >= 1000000 -> context.getString(R.string.unit_mbps, (this / 1000000).toString())
        this >= 1000 -> context.getString(R.string.unit_kbps, (this / 1000).toString())
        else -> context.getString(R.string.unit_bps, toString())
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

fun Context.getActivity(): Activity? =
    this as? Activity ?: (this as? ContextWrapper)?.baseContext?.getActivity()

fun getHighlightedText(fullText: String, query: String, highlightColor: Color): AnnotatedString =
    trace("getHighlightedText") {
        if (query.isBlank()) {
            return AnnotatedString(fullText)
        }

        val words = query.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            return AnnotatedString(fullText)
        }

        val matches = mutableObjectListOf<IntRange>()

        for (word in words) {
            var start = fullText.indexOf(word, ignoreCase = true)
            while (start != -1) {
                matches.add(start until (start + word.length))
                start = fullText.indexOf(word, start + 1, ignoreCase = true)
            }
        }

        if (matches.isEmpty()) {
            return AnnotatedString(fullText)
        }

        val matchesList = matches.asMutableList()
        matchesList.sortBy { it.first }

        val highlightStyle = SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)
        return buildAnnotatedString {
            append(fullText)
            var current = matchesList[0]
            for (i in 1 until matchesList.size) {
                val next = matchesList[i]
                if (next.first <= current.last + 1) {
                    current = current.first..maxOf(current.last, next.last)
                } else {
                    val end = minOf(current.last + 1, fullText.length)
                    if (current.first < end) {
                        addStyle(highlightStyle, current.first, end)
                    }
                    current = next
                }
            }
            val end = minOf(current.last + 1, fullText.length)
            if (current.first < end) {
                addStyle(highlightStyle, current.first, end)
            }
        }
    }

fun CharSequence.toAnnotatedString(
    linkStyles: TextLinkStyles? = null,
    onLinkClicked: ((String) -> Unit)? = null,
): AnnotatedString {
    val spanned = this as? Spanned
    return buildAnnotatedString {
        append(this@toAnnotatedString.toString())
        spanned?.getSpans(0, length, Any::class.java)?.forEach { span ->
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            when (span) {
                is StyleSpan ->
                    when (span.style) {
                        Typeface.BOLD ->
                            addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                        Typeface.ITALIC ->
                            addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                        Typeface.BOLD_ITALIC ->
                            addStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                ),
                                start,
                                end,
                            )
                    }

                is UnderlineSpan ->
                    addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                is ForegroundColorSpan ->
                    addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)
                is URLSpan ->
                    addLink(
                        url =
                            LinkAnnotation.Url(
                                url = span.url,
                                styles =
                                    linkStyles
                                        ?: TextLinkStyles(
                                            style =
                                                SpanStyle(
                                                    color = Color.Blue,
                                                    textDecoration = TextDecoration.Underline,
                                                )
                                        ),
                                linkInteractionListener =
                                    onLinkClicked?.let {
                                        LinkInteractionListener { it(span.url) }
                                    },
                            ),
                        start = start,
                        end = end,
                    )
            }
        }
    }
}

fun Context.getInstallSourceFromPackageManager(): InstallSource? {
    val installSourcePackage =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION") packageManager.getInstallerPackageName(packageName)
        }
    return InstallSource.fromInstallSource(installSourcePackage)
}

fun Context.getAppVersionString() =
    try {
        val packageInfo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                packageManager.getPackageInfo(packageName, 0)
            }
        packageInfo.versionName
    } catch (_: Exception) {
        null
    }

fun getCachedVoiceSearchAvailable(): Boolean? = voiceSearchAvailableResult

fun Context.isVoiceSearchAvailable(): Boolean {
    voiceSearchAvailableResult?.let {
        return it
    }
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    return hasRealActivityHandler(intent).also {
        voiceSearchAvailableResult = it
    }
}

fun Context.getPerAppLanguageTag(): String? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val locales = getSystemService<LocaleManager>()?.applicationLocales
    val tag = locales?.takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()
    // Map UN M.49 international English to en-GB for external apps/headers that don't recognize
    // 001.
    return if (tag.equals("en-001", ignoreCase = true)) "en-GB" else tag
}

fun Context.copyPlainTextToClipboard(label: String, text: String) {
    val clipboard = getSystemService<ClipboardManager>()
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)
}

fun Context.tryStartFeedbackEmail(): Boolean {
    val feedbackEmail = getString(R.string.feedback_email)
    val intent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(feedbackEmail))
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject))
        }
    if (hasRealActivityHandler(intent)) {
        return try {
            startActivity(Intent.createChooser(intent, getString(R.string.choose_email)))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
    return false
}

// Colors are passed by the platform-specific overloads, as each platform uses a different Material
// theme.
fun Modifier.shimmerEffect(baseColor: Color, highlightColor: Color): Modifier =
    this then ShimmerElement(baseColor, highlightColor)

private const val SHIMMER_START = -1000f
private const val SHIMMER_END = 1000f

private data class ShimmerElement(
    val baseColor: Color,
    val highlightColor: Color,
) : ModifierNodeElement<ShimmerNode>() {
    override fun create() = ShimmerNode(baseColor, highlightColor)

    override fun update(node: ShimmerNode) = node.update(baseColor, highlightColor)

    override fun InspectorInfo.inspectableProperties() {
        name = "shimmerEffect"
        properties["baseColor"] = baseColor
        properties["highlightColor"] = highlightColor
    }
}

// Shares a single Animatable and coroutine across all attached ShimmerNodes (skeleton screens can
// mount dozens).
private object ShimmerClock {
    private val translation = Animatable(SHIMMER_START)
    private val attachedNodes = mutableListOf<ShimmerNode>()
    private var hostNode: ShimmerNode? = null
    private var animationJob: Job? = null

    val value: Float
        get() = translation.value

    fun acquire(node: ShimmerNode, context: Context) {
        val appContext = context.applicationContext
        BatterySaverMonitor.acquire(appContext)
        attachedNodes.add(node)
        if (animationJob == null) {
            startAnimation(node, appContext)
        }
    }

    fun release(node: ShimmerNode, context: Context) {
        val appContext = context.applicationContext
        attachedNodes.remove(node)
        if (attachedNodes.isEmpty()) {
            animationJob?.cancel()
            animationJob = null
            hostNode = null
        } else if (node === hostNode) {
            animationJob?.cancel()
            startAnimation(attachedNodes[0], appContext)
        }
        BatterySaverMonitor.release(appContext)
    }

    private fun startAnimation(node: ShimmerNode, appContext: Context) {
        hostNode = node
        animationJob =
            node.coroutineScope.launch {
                snapshotFlow { BatterySaverMonitor.isActive(appContext) }
                    .collectLatest { isBatterySaverActive ->
                        if (!isBatterySaverActive) {
                            translation.snapTo(SHIMMER_START)
                            translation.animateTo(
                                targetValue = SHIMMER_END,
                                animationSpec =
                                    infiniteRepeatable(
                                        animation =
                                            tween(durationMillis = 1500, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart,
                                    ),
                            )
                        }
                    }
            }
    }
}

// A node instead of a composed modifier, as skeleton screens contain dozens of shimmers. All of
// them share a single
// battery saver receiver and animation clock, and the animation is read only in the draw phase.
private class ShimmerNode(
    private var baseColor: Color,
    highlightColor: Color,
) : Modifier.Node(), DrawModifierNode {

    private var shimmerBrush = createShimmerBrush(baseColor, highlightColor)
    private var releaseClock: (() -> Unit)? = null

    fun update(baseColor: Color, highlightColor: Color) {
        this.baseColor = baseColor
        shimmerBrush = createShimmerBrush(baseColor, highlightColor)
    }

    override fun onAttach() {
        val appContext = requireView().context.applicationContext
        ShimmerClock.acquire(this, appContext)
        releaseClock = { ShimmerClock.release(this, appContext) }
    }

    override fun onDetach() {
        releaseClock?.invoke()
        releaseClock = null
    }

    override fun ContentDrawScope.draw() {
        if (BatterySaverMonitor.isObservedActive) {
            drawRect(baseColor)
            drawContent()
            return
        }

        val translateAnim = ShimmerClock.value
        drawContent()
        // Translate the canvas instead of reallocating LinearGradient every frame.
        translate(left = translateAnim, top = translateAnim) {
            drawRect(
                brush = shimmerBrush,
                topLeft = Offset(-translateAnim, -translateAnim),
                size = size,
            )
        }
    }

    private fun createShimmerBrush(baseColor: Color, highlightColor: Color): Brush =
        Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset.Zero,
            end = Offset(500f, 500f),
        )
}
