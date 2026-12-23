package com.parseus.codecinfo.data

import android.os.Parcelable
import androidx.compose.runtime.Immutable

@Immutable
sealed interface SimpleInfo : Parcelable {
    val id: Long
    val displayName: String
}
