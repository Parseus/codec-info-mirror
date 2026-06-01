package com.parseus.codecinfo.data.drm

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.*

@Parcelize
data class DrmSimpleInfo(val id: Long, val drmName: String, val drmUuid: UUID): Parcelable {

    override fun toString(): String {
        return "$drmName (UUID: {$drmUuid})"
    }

}