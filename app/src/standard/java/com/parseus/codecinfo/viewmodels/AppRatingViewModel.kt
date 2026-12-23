@file:Suppress("unused", "RedundantSuspendModifier")

package com.parseus.codecinfo.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.parseus.codecinfo.data.SettingsRepository
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

enum class RateAppStep {
    Ask
}

class AppRatingViewModel(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val showBottomSheet = MutableStateFlow(false)
    val currentStep = MutableStateFlow(RateAppStep.Ask)
    var debugForceOpenEnable: Boolean = false

    suspend fun monitor() {}

    suspend fun shouldShow(): Boolean = false

    fun showRateAppBottomSheet() {}

    fun onPositiveAction() {}

    fun onNegativeAction() {}

    fun onLaterAction() {}

    fun onDismiss() {}

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                AppRatingViewModel(application.settingsRepository, createSavedStateHandle())
            }
        }
    }
}
