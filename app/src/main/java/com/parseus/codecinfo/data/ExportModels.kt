package com.parseus.codecinfo.data

import android.os.Parcelable
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.parseus.codecinfo.R
import java.util.UUID
import kotlinx.parcelize.Parcelize

@Immutable
enum class ExportFormat(
    val prefValue: String,
    val extension: String,
    val mimeType: String,
    @param:StringRes val labelResId: Int,
) {
    TXT(
        prefValue = "txt",
        extension = "txt",
        mimeType = "text/plain",
        labelResId = R.string.export_format_txt,
    ),
    JSON(
        prefValue = "json",
        extension = "json",
        mimeType = "application/json",
        labelResId = R.string.export_format_json,
    ),
    MARKDOWN(
        prefValue = "md",
        extension = "md",
        mimeType = "text/markdown",
        labelResId = R.string.export_format_markdown,
    );

    fun next(): ExportFormat {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromPrefValue(value: String?): ExportFormat {
            return entries.firstOrNull { it.prefValue == value } ?: TXT
        }
    }
}

@Immutable
@Parcelize
sealed interface ExportScope : Parcelable {
    @Parcelize data class CurrentList(val isDrm: Boolean) : ExportScope

    @Parcelize data object CodecAndDrmList : ExportScope

    @Parcelize data class Selection(val items: List<SimpleInfo>) : ExportScope

    @Parcelize data object AllInfo : ExportScope

    @Parcelize data class CodecDetails(val codecId: String, val codecName: String) : ExportScope

    @Parcelize data class DrmDetails(val drmName: String, val drmUuid: UUID) : ExportScope

    @Parcelize data object DeviceInfo : ExportScope

    companion object {
        fun fromItem(item: SimpleInfo): ExportScope =
            when (item) {
                is CodecSimpleInfo -> CodecDetails(item.codecId, item.codecName)
                is DrmSimpleInfo -> DrmDetails(item.drmName, item.drmUuid)
            }
    }
}

@Immutable
enum class ExportAction {
    Share,
    SaveToFile,
    Print,
    SendToPhone,
}

@Immutable
@Parcelize
data class ExportRequest(
    val scope: ExportScope,
    val format: ExportFormat,
    val action: ExportAction,
) : Parcelable

@Immutable
data class ExportPayload(
    val content: String,
    val title: String,
    val fileName: String,
    val format: ExportFormat,
)

@Immutable
data class ReceivedWearExport(
    val filePath: String,
    val fileName: String,
    val mimeType: String,
)
