package com.parseus.codecinfo.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()

    data class Downloading(val progress: Int) : AppUpdateStatus()

    data object Downloaded : AppUpdateStatus()

    data object Failed : AppUpdateStatus()

    data object Canceled : AppUpdateStatus()
}

class InAppUpdateViewModel : ViewModel() {

    private val _inAppUpdateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    val inAppUpdateStatus = _inAppUpdateStatus.asStateFlow()

    fun updateAppUpdateStatus(status: AppUpdateStatus) {
        _inAppUpdateStatus.value = status
    }
}
