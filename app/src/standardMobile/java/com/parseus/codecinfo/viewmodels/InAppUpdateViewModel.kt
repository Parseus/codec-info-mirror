@file:Suppress("unused")

package com.parseus.codecinfo.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow

@Immutable
sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()

    data class Downloading(val progress: Int) : AppUpdateStatus()
}

class InAppUpdateViewModel : ViewModel() {
    val inAppUpdateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
}
