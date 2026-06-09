package com.parseus.codecinfo.ui

import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.SimpleInfo
import java.util.UUID

sealed interface WearNavKey {
    data object Home : WearNavKey
    data class Details(
        val codecId: String? = null,
        val codecName: String? = null,
        val drmName: String? = null,
        val drmUuid: UUID? = null
    ) : WearNavKey {
        companion object {
            fun fromItem(item: SimpleInfo): Details {
                return when (item) {
                    is CodecSimpleInfo -> Details(
                        codecId = item.codecId,
                        codecName = item.codecName
                    )
                    is DrmSimpleInfo -> Details(
                        drmName = item.drmName,
                        drmUuid = item.drmUuid
                    )
                }
            }
        }
    }
    data object About : WearNavKey
    data object Changelog : WearNavKey
    data object Licenses : WearNavKey
    data object Share : WearNavKey
    data object DeviceIssues : WearNavKey
    data object DeviceInfo : WearNavKey
    data object Settings : WearNavKey
    data class Search(val initialQuery: String? = null) : WearNavKey
}
