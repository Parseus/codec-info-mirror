package com.parseus.codecinfo.ui

import android.content.res.Resources
import androidx.annotation.ArrayRes
import androidx.collection.ObjectList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo

private val HEX_OR_UUID_REGEX =
    Regex(
        """\b(?:0[xX][0-9a-fA-F]+|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\b"""
    )

@Composable
fun rememberZippedOptions(
    @ArrayRes titlesResId: Int,
    @ArrayRes valuesResId: Int,
): List<Pair<String, String>> {
    val resources = LocalResources.current
    return remember(resources, titlesResId, valuesResId) {
        resources.getStringArray(titlesResId).zip(resources.getStringArray(valuesResId))
    }
}

fun buildCodecRowContentDescription(
    resources: Resources,
    codec: CodecSimpleInfo,
    showHwIcon: Boolean,
): String {
    val category =
        resources.getString(if (codec.isAudio) R.string.category_audio else R.string.category_video)
    val type = resources.getString(if (codec.isEncoder) R.string.encoder else R.string.decoder)

    return resources.getString(
        when {
            showHwIcon && codec.isHardwareAccelereated && codec.hasKnownProblem ->
                R.string.codec_row_hw_accelerated_with_issue_content_description
            showHwIcon && codec.isHardwareAccelereated ->
                R.string.codec_row_hw_accelerated_content_description
            codec.hasKnownProblem -> R.string.codec_row_with_issue_content_description
            else -> R.string.codec_row_content_description
        },
        category,
        type,
        codec.codecName,
        codec.codecId,
    )
}

@Composable
fun rememberLinkStyles(linkColor: Color): TextLinkStyles =
    remember(linkColor) {
        TextLinkStyles(
            style =
                SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                )
        )
    }

@Composable
fun rememberFormattedDetailsValue(
    value: String,
    baseStyle: TextStyle,
    monoStyle: TextStyle = baseStyle.copy(fontFamily = FontFamily.Monospace),
): AnnotatedString? =
    remember(value, baseStyle, monoStyle) {
        if (!value.contains("0x", ignoreCase = true) && (value.length < 36 || '-' !in value)) {
            return@remember null
        }
        val firstMatch = HEX_OR_UUID_REGEX.find(value) ?: return@remember null
        val monoSpanStyle = monoStyle.toSpanStyle()
        buildAnnotatedString {
            append(value)
            var match: MatchResult? = firstMatch
            while (match != null) {
                addStyle(monoSpanStyle, match.range.first, match.range.last + 1)
                match = match.next()
            }
        }
    }

@Composable
fun rememberBulletedUrl(
    url: String,
    linkStyles: TextLinkStyles,
    onLinkClicked: ((String) -> Unit)? = null,
): AnnotatedString =
    remember(url, linkStyles, onLinkClicked) {
        buildAnnotatedString {
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                append("\u2022\u00A0")
            }
            val link =
                LinkAnnotation.Url(
                    url = url,
                    styles = linkStyles,
                    linkInteractionListener = onLinkClicked?.let { handler -> { handler(url) } },
                )
            withLink(link) {
                append(url)
            }
        }
    }

@Composable
fun rememberBulletedUrls(
    urls: ObjectList<String>,
    linkStyles: TextLinkStyles,
    onLinkClicked: ((String) -> Unit)? = null,
): AnnotatedString =
    remember(urls, linkStyles, onLinkClicked) {
        buildAnnotatedString {
            urls.forEachIndexed { index, url ->
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append("\u2022\u00A0")
                }
                val link =
                    LinkAnnotation.Url(
                        url = url,
                        styles = linkStyles,
                        linkInteractionListener =
                            onLinkClicked?.let { handler -> { handler(url) } },
                    )
                withLink(link) {
                    append(url)
                }
                if (index < urls.size - 1) append("\n")
            }
        }
    }
