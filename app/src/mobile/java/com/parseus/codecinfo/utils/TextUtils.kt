package com.parseus.codecinfo.utils

import androidx.collection.mutableLongFloatMapOf
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

object TextSizeCache {
    private val cache = mutableLongFloatMapOf()

    private fun generateKey(text: String, width: Int, fontScale: Float): Long {
        var result = text.hashCode().toLong()
        result = 31 * result + width
        result = 31 * result + fontScale.toRawBits().toLong()
        return result
    }

    fun get(text: String, width: Int, fontScale: Float): Float? {
        val key = generateKey(text, width, fontScale)
        return if (cache.containsKey(key)) cache[key] else null
    }
    fun put(text: String, width: Int, fontScale: Float, size: Float) {
        cache[generateKey(text, width, fontScale)] = size
    }
    fun clear() = cache.clear()
}

@Composable
fun AutoResizeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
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
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth
        val fontScale = density.fontScale

        val fontSize = remember(text.text, width, style, fontScale, minFontSize) {
            val rawText = text.text

            val cachedSizePx = TextSizeCache.get(rawText, width, fontScale)
            if (cachedSizePx != null) return@remember with(density) { cachedSizePx.toSp() }

            val defaultLayout = textMeasurer.measure(
                text = text,
                style = style,
                maxLines = maxLines,
                softWrap = false,
                constraints = Constraints()
            )

            val resolvedFontSize = if (style.fontSize.isUnspecified) {
                16.sp
            } else {
                style.fontSize
            }

            val intrinsicWidth = defaultLayout.size.width

            if (intrinsicWidth <= width) {
                val sizePx = with(density) { resolvedFontSize.toPx() }
                TextSizeCache.put(rawText, width, fontScale, sizePx)
                resolvedFontSize
            } else {
                // Calculate the ratio and scale down analytically in a single step
                val ratio = width.toFloat() / intrinsicWidth.toFloat()

                // 0.98f safety buffer accounts for non-linear kerning/hinting variations
                val scaledSize = (style.fontSize.value * ratio * 0.98f).sp
                val finalSize = maxOf(scaledSize.value, minFontSize.value).sp

                TextSizeCache.put(rawText, width, fontScale, with(density) { finalSize.toPx() })
                finalSize
            }
        }

        Text(
            text = text,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            style = style,
            fontSize = fontSize
        )
    }
}