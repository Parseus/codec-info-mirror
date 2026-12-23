package com.parseus.codecinfo.viewmodels

import android.app.Application
import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ChangelogEntry
import com.parseus.codecinfo.utils.getAppVersionString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import okio.buffer
import okio.source

class AboutViewModel(application: Application) : AndroidViewModel(application) {

    val changelogText = flow {
        val text =
            try {
                val html =
                    application.assets.open("changelog.html").source().buffer().use {
                        it.readUtf8()
                    }
                AnnotatedString.fromHtml(html)
            } catch (_: Exception) {
                AnnotatedString(application.getString(R.string.changelog_loading_error))
            }
        emit(text)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val changelogEntries = flow {
        emit(parseChangelog(application))
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyObjectList(),
        )

    val appIcon: StateFlow<ImageBitmap?> = flow {
        val icon =
            try {
                application.packageManager
                    .getApplicationIcon(application.packageName)
                    .toBitmap()
                    .asImageBitmap()
            } catch (_: Exception) {
                null
            }
        emit(icon)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val appVersion = flow {
        emit(application.getAppVersionString())
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private fun parseChangelog(context: Context): ObjectList<ChangelogEntry> {
        return try {
            val htmlText =
                context.assets.open("changelog.html").source().buffer().use { it.readUtf8() }
            val entries = mutableObjectListOf<ChangelogEntry>()
            val versionRegex = Regex("<h2>Version (.+?)</h2>")
            val listRegex = Regex("<ul>(.+?)</ul>", RegexOption.DOT_MATCHES_ALL)

            val versionMatches = versionRegex.findAll(htmlText).toList()
            val listMatches = listRegex.findAll(htmlText).toList()

            for (i in versionMatches.indices) {
                val version = versionMatches[i].groupValues[1]
                val listHtml = listMatches[i].groupValues[1]
                val changes = mutableObjectListOf<String>()
                listHtml
                    .split("<li>", "</li>")
                    .filter {
                        it.trim().isNotEmpty() && !it.contains("<ul>") && !it.contains("</ul>")
                    }
                    .forEach { changes.add(it.trim().replace("<br>", "\n").replace("<br/>", "\n")) }

                entries.add(ChangelogEntry(version, changes))
            }
            entries
        } catch (_: Exception) {
            emptyObjectList()
        }
    }
}
