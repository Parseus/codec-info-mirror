package com.parseus.codecinfo.ui.externalLinks

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class ExternalLinksViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val _launchExternalLink =
        MutableSharedFlow<Uri>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val launchExternalLink: SharedFlow<Uri> = _launchExternalLink.asSharedFlow()

    private val _prefetchExternalLink =
        MutableSharedFlow<Uri>(
            extraBufferCapacity = 32,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val prefetchExternalLink: SharedFlow<Uri> = _prefetchExternalLink.asSharedFlow()

    val urlOpened = savedStateHandle.getStateFlow<Uri?>("url_opened", null)

    fun setLaunchedExternalLink(uri: Uri?) {
        if (uri != null) {
            _launchExternalLink.tryEmit(uri)
        }
    }

    fun setPrefetchedExternalLink(uri: Uri?) {
        if (uri != null) {
            _prefetchExternalLink.tryEmit(uri)
        }
    }

    fun setUrlOpened(uri: Uri?) {
        savedStateHandle["url_opened"] = uri
    }
}
