package com.parseus.codecinfo.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.parseus.codecinfo.R

private fun variableSansFont(
    resId: Int,
    weight: FontWeight,
    style: FontStyle = FontStyle.Normal,
) =
    Font(
        resId = resId,
        weight = weight,
        style = style,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

val CodecInfoSans =
    FontFamily(
        variableSansFont(R.font.ibm_plex_sans_var_roman, FontWeight.Normal),
        variableSansFont(R.font.ibm_plex_sans_var_roman, FontWeight.Medium),
        variableSansFont(R.font.ibm_plex_sans_var_roman, FontWeight.SemiBold),
        variableSansFont(R.font.ibm_plex_sans_var_roman, FontWeight.Bold),
        variableSansFont(R.font.ibm_plex_sans_var_italic, FontWeight.Normal, FontStyle.Italic),
        variableSansFont(R.font.ibm_plex_sans_var_italic, FontWeight.Bold, FontStyle.Italic),
    )

val CodecInfoMono = FontFamily(Font(R.font.ibm_plex_mono_regular, FontWeight.Normal))

fun TextStyle.withCodecInfoSans(weight: FontWeight = fontWeight ?: FontWeight.Normal) =
    copy(fontFamily = CodecInfoSans, fontWeight = weight)

fun TextStyle.withCodecInfoMono() =
    copy(
        fontFamily = CodecInfoMono,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
    )
