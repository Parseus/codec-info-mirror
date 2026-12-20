package com.parseus.codecinfo.viewmodels

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.ui.AppNavKey
import kotlinx.coroutines.flow.MutableSharedFlow

class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    val snackbarHostState = SnackbarHostState()
    val shareEvents = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    var currentDetailItem by mutableStateOf<SimpleInfo?>(savedStateHandle["current_detail"])
        private set

    val backstack = mutableStateListOf<AppNavKey>().apply {
        val saved: List<AppNavKey>? = savedStateHandle["backstack"]
        if (saved != null) addAll(saved) else add(AppNavKey.List)
    }

    var hasPerformedUpdateAndRatingChecks by mutableStateOf(savedStateHandle.get<Boolean>("checks_performed") ?: false)
        private set

    var isSettingsLoaded by mutableStateOf(false)

    fun updateCurrentDetailItem(item: SimpleInfo?) {
        currentDetailItem = item
        savedStateHandle["current_detail"] = item
    }

    fun setPerformedUpdateAndRatingChecks() {
        hasPerformedUpdateAndRatingChecks = true
        savedStateHandle["checks_performed"] = true
    }

    fun pushBackstack(destination: AppNavKey, isWideScreen: Boolean = false) {
        if (backstack.lastOrNull() == destination) return

        val isCurrentDetail = backstack.lastOrNull() is AppNavKey.Details
        val isNewDetail = destination is AppNavKey.Details

        if (isWideScreen && isCurrentDetail && isNewDetail) {
            backstack[backstack.lastIndex] = destination
        } else {
            backstack.add(destination)
        }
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
}
