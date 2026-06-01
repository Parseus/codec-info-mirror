package com.parseus.codecinfo.ui.externalLinks

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class ExternalLinksViewModel : ViewModel() {
    val launchExternalLink = MutableLiveData<Uri?>()
    val prefetchExternalLink = MutableLiveData<Uri?>()
    var urlOpened by mutableStateOf<Uri?>(null)
}