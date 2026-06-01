@file:Suppress("unused", "RedundantSuspendModifier")

package com.parseus.codecinfo.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.parseus.codecinfo.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

enum class RateAppStep { Ask }

class ThirdPartyViewModel(
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val showBottomSheet = MutableStateFlow(false)
    val currentStep = MutableStateFlow(RateAppStep.Ask)
    var debugForceOpenEnable: Boolean = false
    val inAppUpdateProgress = MutableStateFlow(-1)

    fun updateProgress(progress: Int) {}
    suspend fun monitor() {}
    suspend fun shouldShow(): Boolean = false
    fun showRateAppBottomSheet() {}
    fun onPositiveAction() {}
    fun onNegativeAction() {}
    fun onLaterAction() {}
    fun onDismiss() {}
}