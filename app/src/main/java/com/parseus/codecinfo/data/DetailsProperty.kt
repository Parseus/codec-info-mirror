package com.parseus.codecinfo.data

import androidx.compose.runtime.Immutable

@Immutable
data class DetailsProperty(
    val id: Long,
    val name: String,
    val value: String,
    val isMonospace: Boolean = false,
    val isSensitive: Boolean = false,
) {

    override fun toString(): String {
        return if (value.contains('\n')) {
            "$name:\n$value"
        } else {
            "$name: $value"
        }
    }
}
