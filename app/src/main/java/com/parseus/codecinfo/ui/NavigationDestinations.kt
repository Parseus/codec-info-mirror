package com.parseus.codecinfo.ui

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.SimpleInfo
import kotlinx.parcelize.Parcelize

@Immutable
sealed interface AppNavKey : Parcelable {
    @Parcelize data object List : AppNavKey

    @Parcelize data class Details(val item: SimpleInfo) : AppNavKey

    @Parcelize data object Settings : AppNavKey

    @Parcelize data object About : AppNavKey

    @Parcelize data object Search : AppNavKey

    @Parcelize data object DeviceInfo : AppNavKey

    @Parcelize data object DeviceIssues : AppNavKey

    @Parcelize data class Share(val scope: ExportScope? = null) : AppNavKey

    @Parcelize data object KeyboardShortcuts : AppNavKey
}

enum class AboutSubScreen {
    Main,
    Licenses,
    Changelog,
}
