package com.parseus.codecinfo.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

@Immutable
data class MoreAction(
    val id: Int,
    @StringRes val titleResId: Int,
    @DrawableRes val iconResId: Int,
)
