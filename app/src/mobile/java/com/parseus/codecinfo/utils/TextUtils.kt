package com.parseus.codecinfo.utils

import androidx.collection.mutableLongFloatMapOf
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

object TextSizeCache {
    private val cache = mutableLongFloatMapOf()

    private fun generateKey(text: Any, width: Int, fontScale: Float, style: TextStyle, maxLines: Int): Long {
        var result = text.hashCode().toLong()
        result = 31 * result + width
        result = 31 * result + fontScale.toRawBits().toLong()
        result = 31 * result + style.hashCode()
        result = 31 * result + maxLines
        return result
    }

    fun get(text: Any, width: Int, fontScale: Float, style: TextStyle, maxLines: Int): Float? {
        val key = generateKey(text, width, fontScale, style, maxLines)
        return if (cache.containsKey(key)) cache[key] else null
    }

    fun put(text: Any, width: Int, fontScale: Float, style: TextStyle, maxLines: Int, size: Float) {
        cache[generateKey(text, width, fontScale, style, maxLines)] = size
    }

    fun clear() = cache.clear()
}

@Composable
fun AutoResizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = 1,
    minFontSize: TextUnit = if (style.fontSize.isUnspecified) {
        10.sp
    } else {
        maxOf(style.fontSize.value / 2, 10f).sp
    },
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textMeasurer: TextMeasurer = rememberTextMeasurer()
) {
    AutoResizeTextInternal(
        text = text,
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = style,
        maxLines = maxLines,
        minFontSize = minFontSize,
        overflow = overflow,
        textMeasurer = textMeasurer
    )
}

@Composable
fun AutoResizeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = 1,
    minFontSize: TextUnit = if (style.fontSize.isUnspecified) {
        10.sp
    } else {
        maxOf(style.fontSize.value / 2, 10f).sp
    },
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textMeasurer: TextMeasurer = rememberTextMeasurer()
) {
    AutoResizeTextInternal(
        text = text,
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = style,
        maxLines = maxLines,
        minFontSize = minFontSize,
        overflow = overflow,
        textMeasurer = textMeasurer
    )
}

@Composable
private fun AutoResizeTextInternal(
    text: Any, // String or AnnotatedString
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = 1,
    minFontSize: TextUnit = 10.sp,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textMeasurer: TextMeasurer = rememberTextMeasurer()
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth
        val fontScale = density.fontScale

        val fontSize = calculateFontSize(
            text = text,
            maxWidth = width,
            style = style,
            fontScale = fontScale,
            minFontSize = minFontSize,
            density = density,
            textMeasurer = textMeasurer,
            maxLines = maxLines
        )

        val commonModifier = Modifier.fillMaxWidth()

        when (text) {
            is String -> Text(
                text = text,
                modifier = commonModifier,
                color = color,
                fontWeight = fontWeight,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = overflow,
                style = style,
                fontSize = fontSize
            )
            is AnnotatedString -> Text(
                text = text,
                modifier = commonModifier,
                color = color,
                fontWeight = fontWeight,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = overflow,
                style = style,
                fontSize = fontSize
            )
        }
    }
}

@Composable
private fun calculateFontSize(
    text: Any,
    maxWidth: Int,
    style: TextStyle,
    fontScale: Float,
    minFontSize: TextUnit,
    density: Density,
    textMeasurer: TextMeasurer,
    maxLines: Int
): TextUnit {
    if (maxWidth <= 0 || maxWidth == Int.MAX_VALUE) return style.fontSize

    return remember(text, maxWidth, style, fontScale, minFontSize, maxLines, density, textMeasurer) {
        val cachedSizePx = TextSizeCache.get(text, maxWidth, fontScale, style, maxLines)
        if (cachedSizePx != null) return@remember with(density) { cachedSizePx.toSp() }

        val defaultLayout = when (text) {
            is String -> textMeasurer.measure(
                text = text,
                style = style,
                maxLines = maxLines,
                softWrap = false,
                constraints = Constraints()
            )
            is AnnotatedString -> textMeasurer.measure(
                text = text,
                style = style,
                maxLines = maxLines,
                softWrap = false,
                constraints = Constraints()
            )
            else -> return@remember style.fontSize
        }

        val resolvedFontSize = if (style.fontSize.isUnspecified) 16.sp else style.fontSize
        val intrinsicWidth = defaultLayout.size.width

        if (intrinsicWidth <= maxWidth) {
            val sizePx = with(density) { resolvedFontSize.toPx() }
            TextSizeCache.put(text, maxWidth, fontScale, style, maxLines, sizePx)
            resolvedFontSize
        } else {
            val ratio = maxWidth.toFloat() / intrinsicWidth.toFloat()
            val scaledSize = (resolvedFontSize.value * ratio * 0.95f).sp // Slightly more aggressive reduction
            val finalSize = maxOf(scaledSize.value, minFontSize.value).sp

            val finalSizePx = with(density) { finalSize.toPx() }
            TextSizeCache.put(text, maxWidth, fontScale, style, maxLines, finalSizePx)
            finalSize
        }
    }
}