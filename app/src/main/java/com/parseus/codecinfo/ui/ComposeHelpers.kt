package com.parseus.codecinfo.ui

import androidx.annotation.ArrayRes
import androidx.collection.ObjectList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo

@Composable
fun rememberZippedOptions(
    @ArrayRes titlesResId: Int,
    @ArrayRes valuesResId: Int
): List<Pair<String, String>> {
    val resources = LocalResources.current
    return remember(resources, titlesResId, valuesResId) {
        resources.getStringArray(titlesResId).zip(resources.getStringArray(valuesResId))
    }
}

@Composable
fun rememberCodecRowContentDescription(
    codec: CodecSimpleInfo,
    showHwIcon: Boolean
): String {
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current

    return remember(codec, showHwIcon, configuration) {
        val category = resources.getString(if (codec.isAudio) R.string.category_audio else R.string.category_video)
        val type = resources.getString(if (codec.isEncoder) R.string.encoder else R.string.decoder)

        resources.getString(
            when {
                showHwIcon && codec.isHardwareAccelereated && codec.hasKnownProblem -> R.string.codec_row_hw_accelerated_with_issue_content_description
                showHwIcon && codec.isHardwareAccelereated -> R.string.codec_row_hw_accelerated_content_description
                codec.hasKnownProblem -> R.string.codec_row_with_issue_content_description
                else -> R.string.codec_row_content_description
            },
            category, type, codec.codecName, codec.codecId
        )
    }
}

@Composable
fun rememberLinkStyles(linkColor: Color): TextLinkStyles = remember(linkColor) {
    TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline
        )
    )
}

@Composable
fun rememberBulletedUrl(url: String, linkStyles: TextLinkStyles): AnnotatedString = remember(url, linkStyles) {
    buildAnnotatedString {
        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
            append("\u2022 ")
        }
        withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
            append(url)
        }
    }
}

@Composable
fun rememberBulletedUrls(urls: ObjectList<String>, linkStyles: TextLinkStyles): AnnotatedString =
    remember(urls, linkStyles) {
        buildAnnotatedString {
            urls.forEachIndexed { index, url ->
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append("\u2022 ")
                }
                withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
                    append(url)
                }
                if (index < urls.size - 1) append("\n")
            }
        }
    }
