package com.parseus.codecinfo.data

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import java.util.UUID
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class DrmSimpleInfo(
    override val id: Long,
    val drmName: String,
    val drmUuid: UUID,
) : SimpleInfo, Parcelable {

    override val displayName: String
        get() = drmName

    override fun toString(): String {
        return "$drmName (UUID: {$drmUuid})"
    }
}
