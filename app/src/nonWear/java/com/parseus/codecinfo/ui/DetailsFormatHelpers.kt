package com.parseus.codecinfo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.parseus.codecinfo.ui.theme.withCodecInfoMono

private val HEX_OR_UUID_REGEX = Regex(
    """\b(?:0[xX][0-9a-fA-F]+|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\b"""
)

@Composable
fun rememberFormattedDetailsValue(
    value: String,
    baseStyle: TextStyle
): AnnotatedString? = remember(value, baseStyle) {
    if (!value.contains("0x", ignoreCase = true) && (value.length < 36 || '-' !in value)) {
        return@remember null
    }
    val firstMatch = HEX_OR_UUID_REGEX.find(value) ?: return@remember null
    val monoSpanStyle = baseStyle.withCodecInfoMono().toSpanStyle()
    buildAnnotatedString {
        append(value)
        var match: MatchResult? = firstMatch
        while (match != null) {
            addStyle(monoSpanStyle, match.range.first, match.range.last + 1)
            match = match.next()
        }
    }
}
