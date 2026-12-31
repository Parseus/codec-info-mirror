package com.parseus.codecinfo.viewmodels

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.AppNavKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    val snackbarHostState = SnackbarHostState()

    // A channel keeps the request until the UI starts collecting, e.g. on a cold start.
    private val _exportEvents = Channel<ExportRequest>(Channel.BUFFERED)
    val exportEvents: Flow<ExportRequest> = _exportEvents.receiveAsFlow()

    var pendingSafRequest: ExportRequest?
        get() = savedStateHandle["pending_saf_request"]
        set(value) {
            savedStateHandle["pending_saf_request"] = value
        }

    var pendingSafWearFilePath: String?
        get() = savedStateHandle["pending_saf_wear_file"]
        set(value) {
            savedStateHandle["pending_saf_wear_file"] = value
        }

    var currentDetailItem by mutableStateOf<SimpleInfo?>(savedStateHandle["current_detail"])
        private set

    var currentInfoType by
        mutableStateOf(savedStateHandle.get<InfoType>("current_info_type") ?: InfoType.Audio)
        private set

    val backstack =
        mutableStateListOf<AppNavKey>().apply {
            val saved: List<AppNavKey>? = savedStateHandle["backstack"]
            if (saved != null) addAll(saved) else add(AppNavKey.List)
        }

    var hasPerformedUpdateAndRatingChecks by
        mutableStateOf(savedStateHandle.get<Boolean>("checks_performed") ?: false)
        private set

    var isRequestedFullscreen by
        mutableStateOf(savedStateHandle.get<Boolean>("requested_fullscreen") ?: false)
        private set

    var isSettingsLoaded by mutableStateOf(false)

    fun updateRequestedFullscreen(requested: Boolean) {
        isRequestedFullscreen = requested
        savedStateHandle["requested_fullscreen"] = requested
    }

    fun requestExport(request: ExportRequest) {
        _exportEvents.trySend(request).let {}
    }

    fun updateCurrentDetailItem(item: SimpleInfo?) {
        currentDetailItem = item
        savedStateHandle["current_detail"] = item
    }

    fun updateCurrentInfoType(infoType: InfoType) {
        currentInfoType = infoType
        savedStateHandle["current_info_type"] = infoType
    }

    fun setPerformedUpdateAndRatingChecks() {
        hasPerformedUpdateAndRatingChecks = true
        savedStateHandle["checks_performed"] = true
    }

    private fun AppNavKey.isExtraPaneDestination(): Boolean =
        this is AppNavKey.DeviceInfo || this is AppNavKey.DeviceIssues

    fun pushBackstack(
        destination: AppNavKey,
        isWideScreen: Boolean = false,
        isThreePane: Boolean = false,
    ) {
        if (backstack.lastOrNull() == destination) return

        val lastEntry = backstack.lastOrNull()
        when {
            isThreePane &&
                destination.isExtraPaneDestination() &&
                lastEntry?.isExtraPaneDestination() == true -> {
                backstack[backstack.lastIndex] = destination
            }

            isWideScreen && destination is AppNavKey.Details -> {
                if (lastEntry is AppNavKey.Details) {
                    backstack[backstack.lastIndex] = destination
                } else if (isThreePane && lastEntry?.isExtraPaneDestination() == true) {
                    val existingDetailIndex = backstack.indexOfLast { it is AppNavKey.Details }
                    if (existingDetailIndex != -1) {
                        backstack[existingDetailIndex] = destination
                    } else {
                        backstack.add(backstack.lastIndex, destination)
                    }
                } else {
                    backstack.add(destination)
                }
            }

            else -> {
                backstack.add(destination)
            }
        }
        savedStateHandle["backstack"] = ArrayList(backstack)
    }

    fun pushSingleInstance(destination: AppNavKey) {
        if (backstack.lastOrNull() == destination) return
        if (destination != AppNavKey.List) {
            val existingIndex = backstack.indexOf(destination)
            if (existingIndex > 0) {
                backstack.removeAt(existingIndex)
            }
        }
        backstack.add(destination)
        savedStateHandle["backstack"] = ArrayList(backstack)
    }

    fun popBackstack(): AppNavKey? {
        if (backstack.size > 1) {
            val popped = backstack.removeAt(backstack.lastIndex)
            savedStateHandle["backstack"] = ArrayList(backstack)
            return popped
        }
        return null
    }

    fun popToRoot() {
        if (backstack.size <= 1) return
        while (backstack.size > 1) {
            backstack.removeAt(backstack.lastIndex)
        }
        savedStateHandle["backstack"] = ArrayList(backstack)
    }
}
