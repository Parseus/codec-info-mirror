package com.parseus.codecinfo.ui

import android.os.Parcelable
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.SimpleInfo
import java.util.UUID
import kotlinx.parcelize.Parcelize

sealed interface WearNavKey : Parcelable {
    @Parcelize data object Home : WearNavKey

    @Parcelize
    data class Details(
        val codecId: String? = null,
        val codecName: String? = null,
        val drmName: String? = null,
        val drmUuid: UUID? = null,
    ) : WearNavKey {
        companion object {
            fun fromItem(item: SimpleInfo): Details {
                return when (item) {
                    is CodecSimpleInfo ->
                        Details(
                            codecId = item.codecId,
                            codecName = item.codecName,
                        )
                    is DrmSimpleInfo ->
                        Details(
                            drmName = item.drmName,
                            drmUuid = item.drmUuid,
                        )
                }
            }
        }
    }

    @Parcelize data object About : WearNavKey

    @Parcelize data object Changelog : WearNavKey

    @Parcelize data object Licenses : WearNavKey

    @Parcelize data class Share(val scope: ExportScope? = null) : WearNavKey

    @Parcelize data object DeviceIssues : WearNavKey

    @Parcelize data object DeviceInfo : WearNavKey

    @Parcelize data object Settings : WearNavKey

    @Parcelize data class Search(val initialQuery: String? = null) : WearNavKey
}
