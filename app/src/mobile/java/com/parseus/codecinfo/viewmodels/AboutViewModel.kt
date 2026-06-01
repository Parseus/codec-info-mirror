package com.parseus.codecinfo.viewmodels

import android.app.Application
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import okio.buffer
import okio.source

class AboutViewModel(application: Application) : AndroidViewModel(application) {

    val changelogText = flow {
        val text = try {
            val html = application.assets.open("changelog.html").source().buffer().use { it.readUtf8() }
            AnnotatedString.fromHtml(html)
        } catch (_: Exception) {
            AnnotatedString("Error loading changelog")
        }
        emit(text)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Lazily, null)

    val appIcon = flow {
        val icon = try {
            application.packageManager.getApplicationIcon(application.packageName).toBitmap()
        } catch (_: Exception) {
            null
        }
        emit(icon)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Lazily, null)

}