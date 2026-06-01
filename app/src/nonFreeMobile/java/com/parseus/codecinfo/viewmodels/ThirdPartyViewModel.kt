package com.parseus.codecinfo.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parseus.codecinfo.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class RateAppStep { Ask, Rate }

sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()
    data class Downloading(val progress: Int) : AppUpdateStatus()
    data object Downloaded : AppUpdateStatus()
    data object Failed : AppUpdateStatus()
    data object Canceled : AppUpdateStatus()
}

class ThirdPartyViewModel(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val showBottomSheet = savedStateHandle.getStateFlow("show_sheet", false)

    val currentStep = savedStateHandle.getStateFlow("step", RateAppStep.Ask)

    var debugForceOpenEnable: Boolean = false

    private val _inAppUpdateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    val inAppUpdateStatus = _inAppUpdateStatus.asStateFlow()

    fun updateAppUpdateStatus(status: AppUpdateStatus) {
        _inAppUpdateStatus.value = status
    }

    suspend fun monitor() {
        settingsRepository.isLoaded.first { it }
        if (settingsRepository.installDays.first() == 0L) {
            settingsRepository.setInstallDays(System.currentTimeMillis())
        }
        val currentLaunches = settingsRepository.cptLaunchTimes.first()
        settingsRepository.setCptLaunchTimes(currentLaunches + 1)

    }

    suspend fun shouldShow(): Boolean {
        if (debugForceOpenEnable) return true

        settingsRepository.isLoaded.first { it }
        if (!settingsRepository.isAgreeShowBottomSheet.first()) return false

        val now = System.currentTimeMillis()
        val installDate = settingsRepository.installDays.first()
        val isOverInstallDays = now - installDate >= INSTALL_DAYS_THRESHOLD * 24 * 60 * 60 * 1000
        val isOverLaunchTimes = settingsRepository.cptLaunchTimes.first() >= LAUNCH_TIMES_THRESHOLD
        val isOverRemindInterval = now - settingsRepository.remindInterval.first() >= REMIND_INTERVAL_THRESHOLD * 24 * 60 * 60 * 1000

        return isOverInstallDays && isOverLaunchTimes && isOverRemindInterval
    }

    fun showRateAppBottomSheet() {
        savedStateHandle["step"] = RateAppStep.Ask
        savedStateHandle["show_sheet"] = true
    }

    fun onPositiveAction() {
        if (currentStep.value == RateAppStep.Ask) {
            savedStateHandle["step"] = RateAppStep.Rate
        } else {
            savedStateHandle["show_sheet"] = false
            viewModelScope.launch {
                settingsRepository.setAgreeShowBottomSheet(false)
            }
        }
    }

    fun onNegativeAction() {
        savedStateHandle["show_sheet"] = false
        viewModelScope.launch {
            settingsRepository.setAgreeShowBottomSheet(false)
        }
    }

    fun onLaterAction() {
        savedStateHandle["show_sheet"] = false
        viewModelScope.launch {
            settingsRepository.setRemindInterval(System.currentTimeMillis())
        }
    }

    fun onDismiss() {
        savedStateHandle["show_sheet"] = false
    }

    companion object {
        private const val INSTALL_DAYS_THRESHOLD = 3
        private const val LAUNCH_TIMES_THRESHOLD = 5
        private const val REMIND_INTERVAL_THRESHOLD = 2
    }

}