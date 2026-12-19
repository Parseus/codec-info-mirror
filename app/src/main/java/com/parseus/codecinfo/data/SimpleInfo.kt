package com.parseus.codecinfo.data

import androidx.compose.runtime.Immutable

@Immutable
sealed interface SimpleInfo {
    val id: Long
    val displayName: String
}