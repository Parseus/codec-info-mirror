package com.parseus.codecinfo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import com.parseus.codecinfo.ui.theme.withCodecInfoMono

@Composable
fun rememberFormattedDetailsValue(
    value: String,
    baseStyle: TextStyle,
): AnnotatedString? =
    rememberFormattedDetailsValue(
        value = value,
        baseStyle = baseStyle,
        monoStyle = baseStyle.withCodecInfoMono(),
    )
