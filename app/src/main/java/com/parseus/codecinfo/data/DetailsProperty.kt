package com.parseus.codecinfo.data

import androidx.compose.runtime.Immutable

@Immutable
data class DetailsProperty(val id: Long, val name: String, val value: String) {

    override fun toString(): String {
        return if (value.contains('\n')) {
            "$name:\n$value"
        } else {
            "$name: $value"
        }
    }

}