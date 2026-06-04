package com.parseus.codecinfo.viewmodels

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.parseus.codecinfo.ui.ABOUT_DESTINATION
import com.parseus.codecinfo.ui.LIST_DESTINATION
import com.parseus.codecinfo.ui.SETTINGS_DESTINATION
import kotlinx.coroutines.flow.MutableSharedFlow

class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    val snackbarHostState = SnackbarHostState()
    val shareEvents = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    var currentDetailItem by mutableStateOf<Any?>(savedStateHandle["current_detail"])
        private set

    val backstack = mutableStateListOf<Any>().apply {
        val saved: List<Any>? = savedStateHandle["backstack"]
        if (saved != null) addAll(saved) else add(LIST_DESTINATION)
    }

    var hasPerformedUpdateAndRatingChecks by mutableStateOf(savedStateHandle.get<Boolean>("checks_performed") ?: false)
        private set

    var isSettingsLoaded by mutableStateOf(false)

    fun updateCurrentDetailItem(item: Any?) {
        currentDetailItem = item
        savedStateHandle["current_detail"] = item
    }

    fun setPerformedUpdateAndRatingChecks() {
        hasPerformedUpdateAndRatingChecks = true
        savedStateHandle["checks_performed"] = true
    }

    fun pushBackstack(destination: Any, isWideScreen: Boolean = false) {
        if (backstack.lastOrNull() == destination) return

        val isCurrentDetail = backstack.lastOrNull() !in listOf(LIST_DESTINATION, SETTINGS_DESTINATION, ABOUT_DESTINATION)
        val isNewDetail = destination !in listOf(LIST_DESTINATION, SETTINGS_DESTINATION, ABOUT_DESTINATION)

        if (isWideScreen && isCurrentDetail && isNewDetail) {
            backstack[backstack.lastIndex] = destination
        } else {
            backstack.add(destination)
        }
        savedStateHandle["backstack"] = ArrayList(backstack)
    }

    fun popBackstack() {
        if (backstack.size > 1) {
            backstack.removeAt(backstack.lastIndex)
            savedStateHandle["backstack"] = ArrayList(backstack)
        }
    }
}
