package com.parseus.codecinfo.data

import androidx.collection.ObjectList
import androidx.compose.runtime.Immutable

@Immutable data class ChangelogEntry(val version: String, val changes: ObjectList<String>)
