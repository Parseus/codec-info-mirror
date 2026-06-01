package com.parseus.codecinfo.data.codecinfo

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class CodecSimpleInfo(val id: Long,
                           val codecId: String,
                           val codecName: String,
                           val isAudio: Boolean,
                           val isEncoder: Boolean,
                           val isHardwareAccelereated: Boolean,
                           val hasKnownProblem: Boolean = false): Parcelable {

    override fun toString(): String {
        return "$codecId ($codecName)"
    }

}