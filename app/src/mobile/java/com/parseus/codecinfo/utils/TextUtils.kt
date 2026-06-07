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
    minFontSize: TextUnit = maxOf(style.fontSize.value / 2, 10f).sp,
    textMeasurer: TextMeasurer = rememberTextMeasurer()
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth
        val fontScale = density.fontScale

        val fontSize = remember(text.text, width, style, fontScale) {
            val rawText = text.text

            val cachedSizePx = TextSizeCache.get(rawText, width, fontScale)
            if (cachedSizePx != null) return@remember with(density) { cachedSizePx.toSp() }

            val defaultLayout = textMeasurer.measure(
                text = text,
                style = style,
                maxLines = maxLines,
                softWrap = false,
                constraints = Constraints(maxWidth = width)
            )

            if (!defaultLayout.hasVisualOverflow) {
                style.fontSize
            } else {
                var low = minFontSize.value
                var high = style.fontSize.value
                var bestSize = low

                val range = style.fontSize.value - minFontSize.value
                // Choose steps based on range for a constant ~0.4sp precision
                // (safe average based on Material 3 typography font sizes).
                // Examples:
                // 2.sp range -> 2 steps (0.25sp precision)
                // 6.sp range -> 4 steps (0.37sp precision)
                // 30.sp range -> 6 steps (0.46sp precision)
                // Technically, 6 steps for bigger sizes like Display Large
                // are ~40% slower than a previous solution I had in mind (fixed 4 steps),
                // but it's a good trade-off between precision and performance.
                val steps = when {
                    range < 2f -> 2
                    range < 10f -> 4
                    else -> 6
                }

                // Binary search should be on average faster than a linear step.
                repeat(steps) {
                    val mid = (low + high) / 2
                    val layoutResult = textMeasurer.measure(
                        text = text,
                        style = style.copy(fontSize = mid.sp),
                        maxLines = maxLines,
                        softWrap = false,
                        constraints = Constraints(maxWidth = width)
                    )

                    if (!layoutResult.hasVisualOverflow) {
                        bestSize = mid
                        low = mid
                    } else {
                        high = mid
                    }
                }

                val finalSize = bestSize.sp
                TextSizeCache.put(rawText, width, fontScale, with(density) { finalSize.toPx() })
                finalSize
            }
        }

        Text(
            text = text,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Clip,
            style = style,
            fontSize = fontSize
        )
    }
}