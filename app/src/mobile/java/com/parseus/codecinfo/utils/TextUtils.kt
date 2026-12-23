package com.parseus.codecinfo.utils

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

/**
 * Shrinks the text proportionally to the overflow of its single-line width, so it takes a single
 * layout when the text fits and two when it doesn't, unlike [TextAutoSize.StepBased] performing a
 * binary search.
 */
private data class ProportionalTextAutoSize(
    private val maxFontSize: TextUnit,
    private val minFontSize: TextUnit,
) : TextAutoSize {

    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        // The layout is reused as the final one if the maximum size is returned. It mustn't be
        // skipped, as the last
        // layout would be reused even if it was performed with different constraints.
        val layout = performLayout(constraints, text, maxFontSize)
        val intrinsicWidth = layout.multiParagraph.maxIntrinsicWidth
        if (
            !constraints.hasBoundedWidth ||
                constraints.maxWidth == 0 ||
                intrinsicWidth <= constraints.maxWidth
        ) {
            return maxFontSize
        }

        val ratio = constraints.maxWidth / intrinsicWidth
        // Slightly more aggressive reduction
        return maxOf(maxFontSize.value * ratio * 0.95f, minFontSize.value).sp
    }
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
    minFontSize: TextUnit = defaultMinFontSize(style),
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        color = color,
        autoSize = proportionalAutoSize(style, minFontSize),
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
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
    minFontSize: TextUnit = defaultMinFontSize(style),
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        color = color,
        autoSize = proportionalAutoSize(style, minFontSize),
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
    )
}

private fun defaultMinFontSize(style: TextStyle): TextUnit =
    if (style.fontSize.isUnspecified) {
        10.sp
    } else {
        maxOf(style.fontSize.value / 2, 10f).sp
    }

private fun proportionalAutoSize(style: TextStyle, minFontSize: TextUnit): TextAutoSize =
    ProportionalTextAutoSize(
        maxFontSize = if (style.fontSize.isUnspecified) 16.sp else style.fontSize,
        minFontSize = minFontSize,
    )
