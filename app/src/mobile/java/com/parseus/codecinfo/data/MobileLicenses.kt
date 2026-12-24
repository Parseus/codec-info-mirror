package com.parseus.codecinfo.data

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf

val MOBILE_LIBRARIES: ObjectList<Library> =
    mutableObjectListOf<Library>().apply {
        addAll(VARIANT_LIBRARIES)
        add(IBM_PLEX_FONTS)
    }
