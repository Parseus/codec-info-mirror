package com.parseus.codecinfo.data

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class CodecSimpleInfo(override val id: Long,
                           val codecId: String,
                           val codecName: String,
                           val isAudio: Boolean,
                           val isEncoder: Boolean,
                           val isHardwareAccelereated: Boolean,
                           val hasKnownProblem: Boolean = false): SimpleInfo, Parcelable {

    override val displayName: String
        get() = codecName

    override fun toString(): String {
        return "$codecId ($codecName)"
    }

}