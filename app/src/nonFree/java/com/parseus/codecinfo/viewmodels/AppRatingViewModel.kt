package com.parseus.codecinfo.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.parseus.codecinfo.data.SettingsRepository
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class RateAppStep {
    Ask,
    Rate,
}

class AppRatingViewModel(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val showBottomSheet = savedStateHandle.getStateFlow("show_sheet", false)

    val currentStep = savedStateHandle.getStateFlow("step", RateAppStep.Ask)

    var debugForceOpenEnable: Boolean = false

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
        val isOverRemindInterval =
            now - settingsRepository.remindInterval.first() >=
                REMIND_INTERVAL_THRESHOLD * 24 * 60 * 60 * 1000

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

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                AppRatingViewModel(application.settingsRepository, createSavedStateHandle())
            }
        }
    }
}
