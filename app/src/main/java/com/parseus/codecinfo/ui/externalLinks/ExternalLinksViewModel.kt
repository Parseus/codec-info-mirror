package com.parseus.codecinfo.ui.externalLinks

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class ExternalLinksViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    val launchExternalLink: StateFlow<Uri?>
        field = MutableStateFlow(null)
    val prefetchExternalLink: StateFlow<Uri?>
        field = MutableStateFlow(null)
    val urlOpened = savedStateHandle.getStateFlow<Uri?>("url_opened", null)

    fun setLaunchedExternalLink(uri: Uri?) {
        launchExternalLink.update { uri }
    }

    fun setPrefetchedExternalLink(uri: Uri?) {
        prefetchExternalLink.update { uri }
    }

    fun setUrlOpened(uri: Uri?) {
        savedStateHandle["url_opened"] = uri
    }
}