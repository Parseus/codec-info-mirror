@file:Suppress("unused", "RedundantSuspendModifier")

package com.parseus.codecinfo.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.parseus.codecinfo.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

enum class RateAppStep { Ask }

sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()
    data class Downloading(val progress: Int) : AppUpdateStatus()
}

class ThirdPartyViewModel(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val showBottomSheet = MutableStateFlow(false)
    val currentStep = MutableStateFlow(RateAppStep.Ask)
    var debugForceOpenEnable: Boolean = false
    val inAppUpdateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)

    fun updateProgress(progress: Int) {}
    suspend fun monitor() {}
    suspend fun shouldShow(): Boolean = false
    fun showRateAppBottomSheet() {}
    fun onPositiveAction() {}
    fun onNegativeAction() {}
    fun onLaterAction() {}
    fun onDismiss() {}
}