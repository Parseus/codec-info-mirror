package com.parseus.codecinfo.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.parseus.codecinfo.R

val CodecInfoSans = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_bold, FontWeight.Bold),
    Font(R.font.ibm_plex_sans_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.ibm_plex_sans_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

val CodecInfoMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal)
)

fun TextStyle.withCodecInfoSans(weight: FontWeight = fontWeight ?: FontWeight.Normal) =
    copy(fontFamily = CodecInfoSans, fontWeight = weight)

fun TextStyle.withCodecInfoMono() =
    copy(
        fontFamily = CodecInfoMono,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    )